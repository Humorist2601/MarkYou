package com.ay.markyou

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document

data class Entry(val id: String, val name: String, val isDir: Boolean, val modified: Long)

data class Note(val id: String, val title: String, val notebook: String, val modified: Long, val preview: String)

data class Library(val notes: List<Note>, val notebooks: List<String>, val attachments: Int)

/** The chosen folder: the tree the system granted, the folder in it that holds the notes, and whether Syncthing syncs it. */
data class Folder(val tree: Uri, val root: String, val syncthing: Boolean)

private const val ARCHIVE = "Archive"
private const val ATTACHMENTS = "attachments"

class Notes(private val context: Context) {
    private val prefs = context.getSharedPreferences("markyou", Context.MODE_PRIVATE)
    private val resolver get() = context.contentResolver

    fun saved(): Folder? {
        val tree = prefs.getString("tree", null)?.let(Uri::parse) ?: return null
        val held = resolver.persistedUriPermissions.any { it.uri == tree && it.isWritePermission }
        if (!held) return null
        return Folder(tree, prefs.getString("root", null) ?: DocumentsContract.getTreeDocumentId(tree), prefs.getBoolean("syncthing", false))
    }

    fun remember(folder: Folder) {
        prefs.edit().putString("tree", folder.tree.toString()).putString("root", folder.root)
            .putBoolean("syncthing", folder.syncthing).apply()
    }

    /** Keeps access to a folder picked in the system picker. */
    fun hold(tree: Uri) {
        resolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
    }

    private fun uri(f: Folder, id: String): Uri = DocumentsContract.buildDocumentUriUsingTree(f.tree, id)

    private fun children(f: Folder, id: String): List<Entry> {
        val list = DocumentsContract.buildChildDocumentsUriUsingTree(f.tree, id)
        val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE, Document.COLUMN_LAST_MODIFIED)
        val out = ArrayList<Entry>()
        resolver.query(list, columns, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                out += Entry(c.getString(0), c.getString(1) ?: continue, c.getString(2) == Document.MIME_TYPE_DIR, c.getLong(3))
            }
        }
        return out
    }

    fun read(f: Folder, id: String, limit: Int = Int.MAX_VALUE): String =
        resolver.openInputStream(uri(f, id))?.bufferedReader()?.use { reader ->
            if (limit == Int.MAX_VALUE) reader.readText() else {
                val buffer = CharArray(limit)
                var filled = 0
                while (filled < limit) {
                    val n = reader.read(buffer, filled, limit - filled)
                    if (n < 0) break
                    filled += n
                }
                String(buffer, 0, filled)
            }
        } ?: ""

    /** Every .md file. Hidden folders (.trash, .stfolder), the Archive and attachments are not notes. */
    fun load(f: Folder): Library {
        val notes = ArrayList<Note>()
        val notebooks = ArrayList<String>()
        var attachments = 0
        fun walk(id: String, notebook: String) {
            for (e in children(f, id)) {
                if (e.name.startsWith(".")) continue
                if (e.isDir) {
                    when {
                        e.name == ATTACHMENTS -> attachments += children(f, e.id).count { !it.isDir }
                        notebook.isEmpty() && e.name == ARCHIVE -> Unit
                        else -> {
                            if (notebook.isEmpty()) notebooks += e.name
                            walk(e.id, notebook.ifEmpty { e.name })
                        }
                    }
                } else if (e.name.endsWith(".md", ignoreCase = true)) {
                    val text = runCatching { read(f, e.id, 1200) }.getOrDefault("")
                    notes += Note(e.id, e.name.dropLast(3), notebook, e.modified, NoteText.preview(text))
                }
            }
        }
        walk(f.root, "")
        return Library(notes, notebooks.sortedBy { it.lowercase() }, attachments)
    }

    private fun create(f: Folder, parent: String, name: String, mime: String): String {
        val made = DocumentsContract.createDocument(resolver, uri(f, parent), mime, name)
            ?: error("Could not create $name")
        return DocumentsContract.getDocumentId(made)
    }

    /** The folder called [name] inside [parent], made if it is not there. */
    fun subfolder(f: Folder, parent: String, name: String): String =
        children(f, parent).firstOrNull { it.isDir && it.name.equals(name, ignoreCase = true) }?.id
            ?: create(f, parent, name, Document.MIME_TYPE_DIR)

    private fun write(f: Folder, id: String, text: String) {
        resolver.openOutputStream(uri(f, id), "wt")?.use { it.write(text.toByteArray()) } ?: error("Could not write the file")
    }

    /** Writes a new note in [notebook] and returns its document id. */
    fun add(f: Folder, notebook: String, base: String, text: String): String {
        val parent = subfolder(f, f.root, notebook)
        val name = NoteText.freeName(base, children(f, parent).map { it.name })
        val id = create(f, parent, name, "application/octet-stream")
        write(f, id, text)
        return id
    }

    fun delete(f: Folder, id: String) {
        DocumentsContract.deleteDocument(resolver, uri(f, id))
    }

    /** Keeps .trash out of Syncthing. Existing rules are left as they are. */
    fun addIgnoreRule(f: Folder) {
        val existing = children(f, f.root).firstOrNull { it.name == ".stignore" }
        val current = existing?.let { read(f, it.id) } ?: ""
        val next = NoteText.withIgnoreRule(current)
        if (next == current) return
        write(f, existing?.id ?: create(f, f.root, ".stignore", "application/octet-stream"), next)
    }
}
