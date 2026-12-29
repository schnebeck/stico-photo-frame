// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import de.schnebeck.photoframe.data.db.PhotoRepository
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.FrameSources
import de.schnebeck.photoframe.domain.model.Photo
import de.schnebeck.photoframe.domain.model.VideoMode
import de.schnebeck.photoframe.domain.notes.NoteBook
import de.schnebeck.photoframe.link.ClientRole
import de.schnebeck.photoframe.link.DavFolder
import de.schnebeck.photoframe.link.DisplayMode
import de.schnebeck.photoframe.link.FrameControl
import de.schnebeck.photoframe.link.FrameFolder
import de.schnebeck.photoframe.link.FrameState
import de.schnebeck.photoframe.link.LinkJson
import de.schnebeck.photoframe.link.LinkLayout
import de.schnebeck.photoframe.link.ReportGap
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** What the device can do and how the clients reach it. */
data class FrameFacts(
    val hasLightSensor: Boolean = false,
    val canSwitchOff: Boolean = false,
    /** Why the cloud does not report changes to the frame; null if it does. */
    val reportGap: ReportGap? = null,
    val restsUntil: Instant? = null,
    val display: DisplayMode? = null,
)

/** Tells every client the state of the frame, each one only what its role may know. */
class StatePublisher(
    settings: SettingsRepository,
    clients: ClientStore,
    photos: PhotoRepository,
    facts: Flow<FrameFacts>,
    notes: Flow<NoteBook>,
) {
    private val written = HashMap<String, String>()

    /** State documents by the ids of the clients. */
    val documents: Flow<Map<String, String>> = combine(
        settings.settings,
        settings.sources,
        clients.config,
        photos.photos,
        combine(facts, notes, ::Pair),
    ) { current, sources, config, list, (device, book) ->
        config.active.associate { client ->
            val state = stateFor(client, config, current, sources, list, device)
            val document = state.copy(notes = book.statesFor(client.id))
            client.id to LinkJson.encode(FrameState.serializer(), document)
        }
    }.distinctUntilChanged()

    /** Writes the documents that differ from those of the last time. */
    suspend fun publish(folder: DavFolder, documents: Map<String, String>) {
        for ((client, document) in documents) {
            if (written[client] != document) {
                folder.writeText("${LinkLayout.clientFolder(client)}/${LinkLayout.STATE_FILE}", document)
                written[client] = document
            }
        }
    }

    companion object {
        private const val MAX_FAVORITES = 1_000

        fun stateFor(
            client: ClientRecord,
            config: LinkConfig,
            settings: FrameSettings,
            sources: FrameSources,
            photos: List<Photo>,
            facts: FrameFacts,
        ): FrameState {
            val folders = foldersOf(config, sources, photos)
            val control = FrameControl(settings, folders, facts.hasLightSensor, facts.canSwitchOff)
            return FrameState(
                frame = config.frameName,
                client = client.name,
                role = client.role,
                control = control.takeIf { client.role == ClientRole.MANAGER },
                looksEveryMinutes = settings.syncIntervalMinutes.takeIf { facts.reportGap != null },
                reportGap = facts.reportGap,
                restsUntil = facts.restsUntil?.epochSecond,
                showsVideos = settings.slideshow.videos != VideoMode.OFF,
                favorites = favoritesOf(client, config, photos),
                repeatsNotes = true,
                display = facts.display,
            )
        }

        /** Only the hearts at photos the client has sent itself; the document has to stay small. */
        private fun favoritesOf(client: ClientRecord, config: LinkConfig, photos: List<Photo>): List<String> {
            val folder = config.photoFolder(client.id)
            return photos.filter { it.isFavorite && it.folder == folder }
                .sortedByDescending { it.takenAt }
                .take(MAX_FAVORITES)
                .map { it.id.substringAfterLast('/') }
        }

        private fun foldersOf(config: LinkConfig, sources: FrameSources, photos: List<Photo>): List<FrameFolder> {
            val counts = photos.groupingBy { it.folder }.eachCount()
            val own = sources.folders.map {
                FrameFolder(it, counts[it] ?: 0, withSubfolders = it in sources.deepFolders)
            }
            val fromClients = config.photoFolders
                .filterKeys { it in counts }
                .map { (path, name) -> FrameFolder(path, counts.getValue(path), name) }
            return own + fromClients + FrameFolder(LinkLayout.FAVORITES, photos.count { it.isFavorite })
        }
    }
}
