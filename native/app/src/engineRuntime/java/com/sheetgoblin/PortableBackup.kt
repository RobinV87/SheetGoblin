package com.sheetgoblin
import android.content.Context
import android.net.Uri
import com.goblinengine.BackupExporter
import com.goblinengine.BackupSource
import com.goblinengine.BackupLimits
import com.goblinengine.android.DocumentStorage
import java.io.File
import java.util.zip.ZipFile

object PortableBackup {
 val enabled = true
 private const val MAX = 16L * 1024 * 1024
 private val limits = BackupLimits(maxEntries = 1, maxFileBytes = MAX, maxTotalBytes = MAX)
 fun export(context: Context, uri: Uri, json: String) {
  val dir = java.nio.file.Files.createTempDirectory(context.cacheDir.toPath(), "sheet-backup-").toFile()
  try {
   val source = File(dir, "characters.json")
   source.writeText(json)
   val archive = File(dir, "backup.zip")
   BackupExporter.export("com.sheetgoblin", 1, listOf(BackupSource("data/characters.json", source.toPath())), archive.toPath(), limits)
   DocumentStorage(context).exportNew(archive, uri, MAX + 1024 * 1024)
  } finally { dir.deleteRecursively() }
 }
 fun read(context: Context, uri: Uri): String =
  DocumentStorage(context).stageImport(uri, "com.sheetgoblin", 1..1, limits, MAX + 1024 * 1024).use { staged ->
   require(staged.manifest.entries.map { it.path } == listOf("data/characters.json")) { "Unexpected backup contents" }
   ZipFile(staged.file).use { zip ->
    zip.getInputStream(zip.getEntry("data/characters.json")).use { readBounded(it) }
   }
  }
}
