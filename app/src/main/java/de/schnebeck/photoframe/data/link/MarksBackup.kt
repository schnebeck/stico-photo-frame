// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import android.util.Log
import de.schnebeck.photoframe.data.net.HttpStatusException
import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.settings.PhotoMarkStore
import de.schnebeck.photoframe.data.settings.PhotoMarks
import de.schnebeck.photoframe.link.DavFolder
import de.schnebeck.photoframe.link.LinkJson
import de.schnebeck.photoframe.link.LinkLayout
import java.io.IOException
import java.net.HttpURLConnection
import java.time.Instant
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable

/** Hearts and hidden photos of one frame, as they lie in the cloud. */
@Serializable
data class SavedMarks(
    val favorites: Set<String> = emptySet(),
    val hidden: Set<String> = emptySet(),
    /** In seconds since 1970; a new device takes the latest ones. */
    val savedAt: Long = 0,
)

/**
 * Keeps a copy of the hearts and hidden photos in the folder of the frame, and brings them to a device
 * that is set up with an account for the first time.
 */
class MarksBackup(private val marks: PhotoMarkStore, private val access: ClientAccess) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()

    /** Saves shortly after each change. What fails now is made up for before the next sync. */
    fun start() {
        scope.launch {
            marks.state.filter { it.isUnsaved }.conflate().collect {
                delay(REST)
                update()
            }
        }
    }

    /** Fetches and saves what is outstanding, and returns whether nothing is left to do. */
    suspend fun update(now: Instant = Instant.now()): Boolean = mutex.withLock {
        try {
            if (marks.state.first().isAwaited) {
                marks.adopt(latest())
            }
            save(now)
            true
        } catch (e: IOException) {
            Log.i(TAG, "The marks have to wait: ${e.javaClass.simpleName}")
            false
        }
    }

    /** The folder comes first: marks that are read after it cannot belong to an account before it. */
    private suspend fun save(now: Instant) {
        if (!marks.state.first().isUnsaved) {
            return
        }
        val folder = access.frameFolder()
        val current = marks.state.first()
        if (current.isUnsaved) {
            val document = SavedMarks(current.marks.favorites, current.marks.hidden, now.epochSecond)
            folder.writeText(LinkLayout.MARKS_FILE, LinkJson.encode(SavedMarks.serializer(), document))
            marks.onSaved(current.marks)
        }
    }

    /** The account may have had several frames, each with a folder of its own. */
    private suspend fun latest(): PhotoMarks {
        val home = access.accountFolder()
        val frames = ifPresent { home.list(LinkLayout.ROOT).items }.orEmpty()
        val saved = frames.filter { it.isFolder && LinkLayout.isId(it.name) }.mapNotNull { read(home, it.name) }
        return saved.maxByOrNull { it.savedAt }?.let { PhotoMarks(it.favorites, it.hidden) } ?: PhotoMarks()
    }

    private suspend fun read(home: DavFolder, frame: String): SavedMarks? = try {
        val path = "${LinkLayout.ROOT}/$frame/${LinkLayout.MARKS_FILE}"
        ifPresent { home.readText(path, LinkLayout.MAX_INDEX_BYTES) }
            ?.let { LinkJson.decode(SavedMarks.serializer(), it) }
    } catch (_: MalformedResponseException) {
        null
    }

    private suspend fun <T> ifPresent(ask: suspend () -> T): T? = try {
        ask()
    } catch (e: HttpStatusException) {
        if (e.code == HttpURLConnection.HTTP_NOT_FOUND) null else throw e
    }

    private companion object {
        const val TAG = "MarksBackup"

        /** Somebody who gives one heart often gives a second one. */
        val REST = 5.seconds
    }
}
