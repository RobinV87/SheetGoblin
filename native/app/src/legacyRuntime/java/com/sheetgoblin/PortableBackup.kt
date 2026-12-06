package com.sheetgoblin
import android.content.Context
import android.net.Uri
object PortableBackup {
 val enabled = false
 fun export(context: Context, uri: Uri, json: String): Unit = error("Engine build required")
 fun read(context: Context, uri: Uri): String = error("Engine build required")
}
