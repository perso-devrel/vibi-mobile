@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.vibi.shared.platform

import io.ktor.http.decodeURLPart
import kotlin.time.Clock

expect fun deleteLocalFile(path: String): Boolean

/** 재연결 과정에서 새로 가져왔으나 채택하지 않은 앱 전용 복사본만 지운다. */
expect fun discardPickedVideoCopy(uri: String)
expect fun fileExists(path: String): Boolean
expect fun generateId(): String
expect fun writeTextToFile(path: String, content: String)

/**
 * Persist [bytes] as a file in the app's cache/documents directory and return
 * its absolute path. [fileName] is used as-is (no directory component).
 */
expect fun saveBytesToCache(fileName: String, bytes: ByteArray): String

/**
 * Persist [bytes] in a NON-volatile app directory (Android filesDir / iOS Application Support)
 * and return its absolute path. Unlike [saveBytesToCache], the OS does not evict these under
 * storage pressure — used for separated stem audio so offline playback/editing survives
 * connection loss. [fileName] is used as-is (no directory component).
 */
expect fun saveBytesToPersistentFile(fileName: String, bytes: ByteArray): String

/** Read the raw bytes of a local file referenced by an absolute path or content URI. */
expect suspend fun readFileBytes(uriOrPath: String): ByteArray

fun currentTimeMillis(): Long = Clock.System.now().toEpochMilliseconds()

/** 저장된 파일 URI에서 사용자에게 표시할 파일명만 반환한다. */
fun sourceFileName(uri: String): String {
    val name = uri.substringAfterLast('/').ifBlank { return "원본 영상" }
    return if (uri.startsWith("file:") || uri.startsWith("content:")) {
        runCatching { name.decodeURLPart() }.getOrDefault(name)
    } else name
}
