@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.ay.markyou

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val INBOX = "Inbox"

@Composable
fun Home(store: Notes, folder: Folder, library: Library?, reload: suspend () -> Unit, onFolder: () -> Unit) {
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    var notebook by rememberSaveable { mutableStateOf<String?>(null) }
    var grid by rememberSaveable { mutableStateOf(false) }
    var byName by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    val pulse = remember { Animatable(1f) }

    fun tell(text: String) = scope.launch { snack.currentSnackbarData?.dismiss(); snack.showSnackbar(text) }

    fun save() {
        if (draft.isBlank() || saving) return
        saving = true
        val text = draft.trim() + "\n"
        scope.launch {
            val made = runCatching {
                withContext(Dispatchers.IO) { store.add(folder, INBOX, NoteText.quickName(LocalDateTime.now()), text) }
            }
            saving = false
            val id = made.getOrElse { tell("The note could not be saved"); return@launch }
            draft = ""
            reload()
            launch { pulse.snapTo(1.14f); pulse.animateTo(1f, spring(dampingRatio = 0.4f)) }
            if (snack.showSnackbar("Added to $INBOX", "Undo") == SnackbarResult.ActionPerformed) {
                runCatching { withContext(Dispatchers.IO) { store.delete(folder, id) } }.onFailure { tell("Could not undo") }
                draft = text.trimEnd()
                reload()
            }
        }
    }

    val all = library?.notes.orEmpty()
    val shown = all.filter { notebook == null || it.notebook == notebook }
        .let { list -> if (byName) list.sortedBy { it.title.lowercase() } else list.sortedByDescending { it.modified } }
    val today = LocalDate.now()
    val sections: List<Pair<String, List<Note>>> = if (byName) listOf("By name" to shown)
        else shown.groupBy { NoteText.section(Instant.ofEpochMilli(it.modified).atZone(ZoneId.systemDefault()).toLocalDate(), today) }.toList()

    Box(Modifier.fillMaxSize().imePadding()) {
        LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 140.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Round(Icons.Settings, "Change folder", CircleShape, 40.dp, onFolder)
                    Spacer(Modifier.weight(1f))
                    Round(Icons.Sync, "Sync", RoundedCornerShape(20.dp, 6.dp, 6.dp, 20.dp), 48.dp) { tell("The Sync page comes later") }
                    Spacer(Modifier.width(3.dp))
                    Round(if (grid) Icons.List else Icons.Grid, "View", RoundedCornerShape(6.dp), 48.dp) { grid = !grid }
                    Spacer(Modifier.width(3.dp))
                    Round(Icons.Sort, "Sort", RoundedCornerShape(6.dp, 20.dp, 20.dp, 6.dp), 48.dp) { byName = !byName }
                }
                Text("Mark You", fontFamily = SansWide, fontSize = 40.sp, modifier = Modifier.padding(start = 14.dp, top = 16.dp, bottom = 12.dp))
                QuickCard(all.count { it.notebook == INBOX }, draft, { draft = it }, ::save, pulse.value)
                Row(Modifier.padding(top = 16.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("All", notebook == null) { notebook = null }
                    library?.notebooks.orEmpty().forEach { n -> Chip(n, notebook == n) { notebook = n } }
                }
            }
            if (library != null && shown.isEmpty()) item {
                Text("No notes here yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
            }
            sections.filter { it.second.isNotEmpty() }.forEach { (label, notes) ->
                item(key = "label $label") {
                    Text(label.uppercase(Locale.ENGLISH), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.12.sp * 12, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 14.dp, top = 20.dp, bottom = 8.dp))
                }
                if (grid) items(notes.chunked(2), key = { it.first().id }) { pair ->
                    Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { Card(it, RoundedCornerShape(24.dp), Modifier.weight(1f).height(132.dp), 3) { tell("The editor comes next") } }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                } else itemsIndexed(notes, key = { _, n -> n.id }) { i, note ->
                    Card(note, joined(i, notes.size), Modifier.fillMaxWidth().padding(bottom = 3.dp), 2) { tell("The editor comes next") }
                }
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            SnackbarHost(snack)
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 6.dp) {
                Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = { tell("Search comes later") }) { Icon(Icons.Search, "Search") }
                    Surface(onClick = { tell("The editor comes next") }, shape = CircleShape, color = softContainer(), contentColor = onSoftContainer()) {
                        Row(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Plus, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("New note", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Round(icon: ImageVector, label: String, shape: androidx.compose.ui.graphics.Shape, width: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = shape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.width(width).height(40.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, label, Modifier.size(20.dp)) }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = if (selected) softContainer() else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) onSoftContainer() else MaterialTheme.colorScheme.onSurface) {
        Text(text, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
    }
}

private val dayFormat = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

@Composable
private fun Card(note: Note, shape: androidx.compose.ui.graphics.Shape, modifier: Modifier, lines: Int, onClick: () -> Unit) {
    val at = Instant.ofEpochMilli(note.modified).atZone(ZoneId.systemDefault())
    val whenText = at.format(if (at.toLocalDate() == LocalDate.now()) timeFormat else dayFormat)
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onClick, shape = shape, color = colors.surfaceContainerHigh, modifier = modifier) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Text(note.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (note.preview.isNotEmpty()) Text(note.preview, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                maxLines = lines, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
            Text(listOf(note.notebook, whenText).filter { it.isNotEmpty() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** Shown while nothing is pinned: type here and it is saved as a new note in the Inbox. */
@Composable
private fun QuickCard(inInbox: Int, draft: String, onDraft: (String) -> Unit, onSave: () -> Unit, pulse: Float) {
    val ink = onSoftContainer()
    val turns = rememberInfiniteTransition(label = "hero shapes")
    @Composable fun angle(seconds: Int, to: Float) =
        turns.animateFloat(0f, to, infiniteRepeatable(tween(seconds * 1000, easing = LinearEasing)), label = "turn $seconds")
    val a = angle(36, 360f)
    val b = angle(28, -360f)
    val c = angle(44, 360f)
    val faint = ink.copy(alpha = 0.08f)
    Surface(shape = RoundedCornerShape(32.dp), color = softContainer(), contentColor = ink, modifier = Modifier.fillMaxWidth()) {
        Box {
            Box(Modifier.align(Alignment.TopEnd).offset(56.dp, (-58).dp).size(170.dp).graphicsLayer { rotationZ = a.value }
                .clip(MaterialShapes.Cookie12Sided.toShape()).background(faint))
            Box(Modifier.align(Alignment.BottomStart).offset(20.dp, 30.dp).size(120.dp, 60.dp).graphicsLayer { rotationZ = b.value }
                .clip(CircleShape).background(faint))
            Box(Modifier.align(Alignment.BottomCenter).offset(50.dp, 34.dp).size(64.dp).graphicsLayer { rotationZ = c.value }
                .clip(RoundedCornerShape(14.dp)).background(faint))
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.graphicsLayer { scaleX = pulse; scaleY = pulse }) { CookieIcon(Icons.Pencil, ink.copy(alpha = 0.12f), ink) }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Nothing pinned", style = MaterialTheme.typography.labelMedium)
                        Text("Quick note", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Inbox · $inInbox notes", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(ink.copy(alpha = 0.16f)).padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).padding(vertical = 14.dp)) {
                        if (draft.isEmpty()) Text("Start typing…", style = MaterialTheme.typography.bodyLarge, color = ink.copy(alpha = 0.8f))
                        BasicTextField(draft, onDraft, textStyle = MaterialTheme.typography.bodyLarge.copy(color = ink),
                            cursorBrush = SolidColor(ink), maxLines = 6, modifier = Modifier.fillMaxWidth())
                    }
                    if (draft.isNotBlank()) IconButton(onClick = onSave) { Icon(Icons.Up, "Save note") }
                }
            }
        }
    }
}
