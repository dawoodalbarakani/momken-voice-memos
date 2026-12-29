package com.momken.voicememos

import android.content.Context
import java.io.File

fun sanitizeFolderName(value: String): String = value.trim()
    .replace(Regex("[\\\\/:*?\"<>|]"), " ")
    .replace(Regex("\\s+"), " ")
    .take(48)
    .ifBlank { "New folder" }

fun folderAssignmentsAfterMove(
    assignments: Map<String, String>,
    oldPath: String,
    newPath: String
): Map<String, String> = assignments.toMutableMap().apply {
    remove(oldPath)?.let { put(newPath, it) }
}

fun folderAssignmentsAfterRename(
    assignments: Map<String, String>,
    oldFolderName: String,
    newFolderName: String
): Map<String, String> = assignments.mapValues { (_, folder) ->
    if (folder == oldFolderName) newFolderName else folder
}

fun folderAssignmentsAfterDelete(
    assignments: Map<String, String>,
    folderName: String
): Map<String, String> = assignments.filterValues { it != folderName }

class FolderRepository(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences("recording_folders", Context.MODE_PRIVATE)

    @Synchronized
    fun listFolders(): List<String> = preferences.getStringSet(KEY_FOLDERS, emptySet())
        .orEmpty().toList().sortedBy { it.lowercase() }

    @Synchronized
    fun createFolder(requestedName: String): String {
        val name = sanitizeFolderName(requestedName)
        val folders = preferences.getStringSet(KEY_FOLDERS, emptySet()).orEmpty().toMutableSet()
        require(folders.none { it.equals(name, ignoreCase = true) }) { "A folder with this name already exists" }
        folders.add(name)
        check(preferences.edit().putStringSet(KEY_FOLDERS, folders).commit())
        return name
    }

    @Synchronized
    fun renameFolder(oldName: String, requestedName: String): String {
        val newName = sanitizeFolderName(requestedName)
        val folders = preferences.getStringSet(KEY_FOLDERS, emptySet()).orEmpty().toMutableSet()
        require(oldName in folders) { "Folder does not exist" }
        require(folders.none { it != oldName && it.equals(newName, ignoreCase = true) }) {
            "A folder with this name already exists"
        }
        folders.remove(oldName)
        folders.add(newName)
        val assignments = preferences.all.mapNotNull { (key, value) ->
            if (key.startsWith(PATH_PREFIX) && value is String) key to value else null
        }.toMap()
        val renamedAssignments = folderAssignmentsAfterRename(assignments, oldName, newName)
        val editor = preferences.edit().putStringSet(KEY_FOLDERS, folders)
        renamedAssignments.forEach { (key, value) ->
            if (assignments[key] != value) editor.putString(key, value)
        }
        check(editor.commit())
        return newName
    }

    @Synchronized
    fun deleteFolder(name: String) {
        val folders = preferences.getStringSet(KEY_FOLDERS, emptySet()).orEmpty().toMutableSet()
        folders.remove(name)
        val editor = preferences.edit().putStringSet(KEY_FOLDERS, folders)
        preferences.all.keys.filter { key ->
            key.startsWith(PATH_PREFIX) && preferences.getString(key, null) == name
        }.forEach { key -> editor.remove(key) }
        check(editor.commit())
    }

    @Synchronized
    fun assign(file: File, folderName: String?) {
        if (folderName == null) {
            check(preferences.edit().remove(PATH_PREFIX + file.absolutePath).commit())
            return
        }
        require(folderName in listFolders()) { "Folder does not exist" }
        check(preferences.edit().putString(PATH_PREFIX + file.absolutePath, folderName).commit())
    }

    @Synchronized
    fun folderFor(file: File): String? =
        preferences.getString(PATH_PREFIX + file.absolutePath, null)

    @Synchronized
    fun moveAssignment(oldFile: File, newFile: File) {
        val key = PATH_PREFIX + oldFile.absolutePath
        val folder = preferences.getString(key, null) ?: return
        check(preferences.edit().remove(key).putString(PATH_PREFIX + newFile.absolutePath, folder).commit())
    }

    private companion object {
        const val KEY_FOLDERS = "folders"
        const val PATH_PREFIX = "folder.path."
    }
}
