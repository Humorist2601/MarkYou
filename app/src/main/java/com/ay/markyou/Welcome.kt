@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.ay.markyou

import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Choice { SYNCTHING, OPEN, CREATE }

/** A folder that has been picked and looked at, waiting for "Start". */
private data class Picked(val folder: Folder, val library: Library)

@Composable
fun Welcome(store: Notes, onDone: (Folder) -> Unit, onCancel: (() -> Unit)?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var choice by rememberSaveable { mutableStateOf(Choice.SYNCTHING) }
    var name by rememberSaveable { mutableStateOf("MarkYou") }
    var asking by rememberSaveable { mutableStateOf(false) }
    var picked by remember { mutableStateOf<Picked?>(null) }
    var empty by remember { mutableStateOf<Picked?>(null) }
    var watch by rememberSaveable { mutableStateOf(true) }
    var ignore by rememberSaveable { mutableStateOf(true) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree: Uri? ->
        if (tree == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    store.hold(tree)
                    var folder = Folder(tree, DocumentsContract.getTreeDocumentId(tree), choice == Choice.SYNCTHING)
                    if (choice == Choice.CREATE) folder = folder.copy(root = store.subfolder(folder, folder.root, NoteText.folderName(name)))
                    Picked(folder, store.load(folder))
                }
            }
            result.onSuccess { if (it.library.notes.isEmpty() && choice != Choice.CREATE) empty = it else picked = it }
                .onFailure { Toast.makeText(context, "That folder could not be opened", Toast.LENGTH_LONG).show() }
        }
    }
    // "Create a new folder" starts the picker in Documents; the new folder is made inside what is picked there.
    val documents = DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:Documents")

    if (onCancel != null) BackHandler(onBack = onCancel)

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val ready = picked
        Spacer(Modifier.height(48.dp))
        CookieIcon(if (ready == null) Icons.Note else Icons.Folder, size = 128.dp)
        Spacer(Modifier.height(24.dp))
        Text(if (ready == null) "Mark You" else "Folder ready", fontFamily = SansWide, fontSize = 36.sp)
        Text(
            if (ready == null) "Your notes, as plain Markdown files." else "Everything stays as .md files in this folder.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp, bottom = 32.dp),
        )
        if (ready == null) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row2(Icons.Sync, "Use my Syncthing folder", "Pick the folder Syncthing already syncs", 0, 3) { choice = Choice.SYNCTHING; picker.launch(null) }
                Row2(Icons.Folder, "Open existing notes", "A folder of .md files", 1, 3) { choice = Choice.OPEN; picker.launch(null) }
                Row2(Icons.NewFolder, "Create a new folder", "Start empty in Documents", 2, 3) { asking = true }
            }
        } else {
            Surface(shape = RoundedCornerShape(32.dp), color = softContainer(), contentColor = onSoftContainer(), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp)) {
                    Text("${ready.library.notes.size} notes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${ready.library.notebooks.size} notebooks · ${ready.library.attachments} attachments", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(16.dp))
            if (ready.folder.syncthing) {
                Toggle("Watch for changes", "Show edits from other devices", watch) { watch = it }
                Spacer(Modifier.height(3.dp))
                Toggle("Add .stignore rules", "Keep .trash out of Syncthing", ignore) { ignore = it }
            } else {
                Text("Syncthing options can be turned on later in Settings.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    scope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) { if (ready.folder.syncthing && ignore) store.addIgnoreRule(ready.folder) }
                        }.onFailure { Toast.makeText(context, "The .stignore file could not be written", Toast.LENGTH_LONG).show() }
                        store.remember(ready.folder)
                        onDone(ready.folder)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text("Start") }
            TextButton(onClick = { picked = null }) { Text("Choose another folder") }
        }
    }

    if (asking) {
        YouDialog(
            Icons.NewFolder, "New folder", "Cancel", "Next", { asking = false },
            { asking = false; choice = Choice.CREATE; picker.launch(documents) },
            canConfirm = NoteText.folderName(name).isNotEmpty(),
        ) {
            OutlinedTextField(name, { name = it }, singleLine = true, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth())
            Text("On the next screen, tap \"Use this folder\" on Documents.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    empty?.let { found ->
        YouDialog(Icons.Folder, "Empty folder", "Change", "Use folder", { empty = null; picker.launch(null) }, { empty = null; picked = found }) {
            Text("There are no .md files here yet. Use it anyway?", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Toggle(title: String, line: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked, onChange)
        }
    }
}
