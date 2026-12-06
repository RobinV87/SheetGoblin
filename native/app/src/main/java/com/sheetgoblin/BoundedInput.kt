package com.sheetgoblin
import java.io.InputStream
import java.io.ByteArrayOutputStream
internal fun readBounded(input: InputStream, limit: Int = 16 * 1024 * 1024): String {
 require(limit > 0)
 val out = ByteArrayOutputStream()
 val buffer = ByteArray(8192)
 while (true) {
  val n = input.read(buffer)
  if (n < 0) break
  require(n <= limit - out.size()) { "File too large" }
  out.write(buffer, 0, n)
 }
 return out.toByteArray().toString(Charsets.UTF_8)
}
