package com.ay.markyou

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    /** Goes up each time the app comes back to the front, so files changed elsewhere (Syncthing) are read again. */
    private var resumes by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { MarkYouTheme { Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) { App(resumes) } } }
    }

    override fun onResume() {
        super.onResume()
        resumes++
    }
}

@Composable
private fun App(resumes: Int) {
    val context = LocalContext.current
    val store = remember { Notes(context.applicationContext) }
    var folder by remember { mutableStateOf(store.saved()) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    var library by remember { mutableStateOf<Library?>(null) }

    suspend fun reload() {
        val current = folder ?: return
        runCatching { withContext(Dispatchers.IO) { store.load(current) } }
            .onSuccess { library = it }
            .onFailure { Toast.makeText(context, "The notes folder could not be read", Toast.LENGTH_LONG).show() }
    }
    LaunchedEffect(folder, resumes) { reload() }

    val current = folder
    if (current == null || choosing) {
        Welcome(store, onDone = { library = null; folder = it; choosing = false }, onCancel = if (current != null) ({ choosing = false }) else null)
    } else {
        Home(store, current, library, ::reload, onFolder = { choosing = true })
    }
}
