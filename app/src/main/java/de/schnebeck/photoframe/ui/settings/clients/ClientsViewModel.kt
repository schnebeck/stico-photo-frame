// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.settings.clients

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.schnebeck.photoframe.R
import de.schnebeck.photoframe.data.db.PhotoRepository
import de.schnebeck.photoframe.data.link.ClientAccess
import de.schnebeck.photoframe.data.link.ClientRecord
import de.schnebeck.photoframe.data.link.ClientStore
import de.schnebeck.photoframe.data.link.LinkConfig
import de.schnebeck.photoframe.data.link.ShareRefusedException
import de.schnebeck.photoframe.data.net.toConnectionError
import de.schnebeck.photoframe.data.sync.WorkScheduler
import de.schnebeck.photoframe.link.ClientRole
import de.schnebeck.photoframe.link.ReportGap
import de.schnebeck.photoframe.ui.onboarding.textId
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Clients of the frame and the number of photos on the device in each folder. */
class ClientsState(val config: LinkConfig, private val photoCounts: Map<String, Int>) {
    fun photoCount(client: ClientRecord): Int = photoCounts[config.photoFolder(client.id)] ?: 0

    fun invitedBy(client: ClientRecord): List<ClientRecord> = config.active.filter { it.invitedBy == client.id }
}

sealed interface InviteStep {
    data object Form : InviteStep

    data object Creating : InviteStep

    data class Ready(val name: String, val code: String) : InviteStep

    data class Failed(@StringRes val reason: Int) : InviteStep
}

class ClientsViewModel(
    private val store: ClientStore,
    private val access: ClientAccess,
    private val scheduler: WorkScheduler,
    photos: PhotoRepository,
    /** Why the cloud does not report changes to the frame; null if it does or as long as that is unknown. */
    val reportGap: StateFlow<ReportGap?>,
) : ViewModel() {
    /** Null until the stored clients have been read. */
    val state: StateFlow<ClientsState?> = combine(store.config, photos.stored) { config, list ->
        ClientsState(config, list.groupingBy { it.folder }.eachCount())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val mutableInvite = MutableStateFlow<InviteStep?>(null)
    private var inviteJob: Job? = null

    /** Null while nobody is being invited. */
    val invite: StateFlow<InviteStep?> = mutableInvite.asStateFlow()

    fun onFrameNameChanged(name: String) {
        viewModelScope.launch { store.update { it.copy(frameName = name) } }
    }

    fun onStartInvite() {
        mutableInvite.value = InviteStep.Form
    }

    fun onCloseInvite() {
        inviteJob?.cancel()
        mutableInvite.value = null
    }

    fun onInvite(name: String, role: ClientRole, defaultFrameName: String) {
        mutableInvite.value = InviteStep.Creating
        inviteJob = viewModelScope.launch {
            store.update { it.copy(frameName = it.frameName.ifBlank { defaultFrameName }) }
            mutableInvite.value = try {
                InviteStep.Ready(name, access.invite(name, role).encode())
            } catch (_: ShareRefusedException) {
                InviteStep.Failed(R.string.invite_refused)
            } catch (e: IOException) {
                InviteStep.Failed(e.toConnectionError().textId())
            }
        }
    }

    /** Works without a connection as well: the frame then deletes the links as soon as it can. */
    fun onExclude(clients: List<ClientRecord>, dropsPhotos: Boolean) {
        viewModelScope.launch {
            try {
                access.exclude(clients.map { it.id }.toSet(), dropsPhotos)
            } catch (_: IOException) {
                // The list shows that the link still exists
            }
            scheduler.syncNow()
        }
    }
}
