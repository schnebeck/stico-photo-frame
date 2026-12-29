// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.link

import android.util.Log
import de.schnebeck.photoframe.data.config.CredentialState
import de.schnebeck.photoframe.data.config.CredentialStore
import de.schnebeck.photoframe.data.db.PhotoRepository
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.data.sync.SyncCoordinator
import de.schnebeck.photoframe.link.ClientRole
import de.schnebeck.photoframe.link.DavFolder
import de.schnebeck.photoframe.link.LinkLayout
import java.io.IOException
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch

/** Meets the clients in the cloud while the frame is on display. */
class LinkService(
    private val credentials: CredentialStore,
    private val clients: ClientStore,
    private val access: ClientAccess,
    private val settings: SettingsRepository,
    private val sync: SyncCoordinator,
    private val photos: PhotoRepository,
    private val inbox: CommandInbox,
    private val state: StatePublisher,
    private val catalog: CatalogPublisher,
    private val alarm: PushAlarm,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val isVisible = MutableStateFlow(false)

    fun start() {
        scope.launch {
            combine(lastingVisibility(), credentials.state, clients.config) { visible, account, config ->
                config.frameId.takeIf {
                    visible && account is CredentialState.Present && config.clients.isNotEmpty()
                }
            }.distinctUntilChanged().collectLatest { frameId -> if (frameId != null) run(frameId) }
        }
    }

    fun onVisibleChanged(value: Boolean) {
        isVisible.value = value
    }

    /** The clients shall still learn why the frame has gone off. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun lastingVisibility(): Flow<Boolean> = isVisible.transformLatest { visible ->
        if (!visible) {
            delay(FAREWELL)
        }
        emit(visible)
    }

    private suspend fun run(frameId: String) {
        val account = credentials.current() ?: return
        val folder = access.folderOf(account, frameId)
        coroutineScope {
            launch { alarm.listen(account) { probe(folder) } }
            launch { watch(folder) }
            launch { publishing(state.documents.calmed()) { state.publish(folder, it) } }
            launch {
                publishing(combine(clients.config, photos.stored, ::Pair).calmed()) { (config, list) ->
                    if (config.active.any { it.role == ClientRole.MANAGER }) {
                        catalog.publish(folder, list, config, onPart = alarm::ring)
                    }
                }
            }
        }
    }

    /** A change outside the folders of the clients, so that the cloud has something to report. */
    private suspend fun probe(folder: DavFolder) {
        folder.writeText(LinkLayout.PROBE_FILE, "{}")
        folder.discard(LinkLayout.PROBE_FILE)
    }

    /** A sync changes the list of photos again and again. The phones learn about that at intervals. */
    private fun <T> Flow<T>.calmed(): Flow<T> = transform { value ->
        emit(value)
        if (sync.status.value.isRunning) {
            delay(INTERVAL_DURING_SYNC)
        }
    }

    /** Waits until the changes come to rest, and repeats after a failure. */
    private suspend fun <T> publishing(content: Flow<T>, publish: suspend (T) -> Unit) = content.collectLatest {
        delay(REST)
        while (!succeeds { publish(it) }) {
            delay(INTERVAL_AFTER_FAILURE)
        }
    }

    /** The cloud reports what is new. A frame that hears nothing looks as rarely as it looks for photos. */
    private suspend fun watch(folder: DavFolder) {
        val watcher = ClientWatcher()
        while (true) {
            val isReached = succeeds { look(folder, watcher) }
            val interval = when {
                !isReached -> INTERVAL_AFTER_FAILURE
                alarm.isReporting -> SAFETY_INTERVAL
                else -> settings.currentSettings().syncIntervalMinutes.minutes
            }
            alarm.await(interval)
        }
    }

    private suspend fun look(folder: DavFolder, watcher: ClientWatcher) {
        access.finishExclusions()
        val active = clients.current().active
        if (active.isEmpty()) {
            return
        }
        val changes = watcher.look(folder, active)
        if (changes.any { it.hasNewPhotos }) {
            // Large photos must not hold up the next look
            scope.launch { sync.run() }
        }
        val withCommands = changes.filter { it.hasNewCommands }
        val results = coroutineScope {
            withCommands.map { it.client }
                .map { client -> async { client to succeeds { inbox.empty(folder, client) } } }
                .awaitAll()
        }
        results.filter { (_, isHandled) -> !isHandled }.forEach { (client, _) -> watcher.forget(client) }
    }

    private suspend fun succeeds(action: suspend () -> Unit): Boolean = try {
        action()
        true
    } catch (e: IOException) {
        Log.i(TAG, "The clients cannot be reached: ${e.javaClass.simpleName}")
        false
    }

    private companion object {
        const val TAG = "LinkService"
        val INTERVAL_AFTER_FAILURE = 60.seconds
        val INTERVAL_DURING_SYNC = 15.seconds

        /** A report can get lost on its way. */
        val SAFETY_INTERVAL = 60.minutes
        val REST = 2.seconds
        val FAREWELL = 15.seconds
    }
}
