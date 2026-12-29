// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe

import android.content.Context
import android.util.Xml
import androidx.datastore.preferences.preferencesDataStore
import de.schnebeck.photoframe.data.config.AccountRepository
import de.schnebeck.photoframe.data.config.CredentialStore
import de.schnebeck.photoframe.data.db.PhotoDatabase
import de.schnebeck.photoframe.data.db.PhotoRepository
import de.schnebeck.photoframe.data.image.DisplaySize
import de.schnebeck.photoframe.data.image.ImageLoaders
import de.schnebeck.photoframe.data.image.ImageProcessor
import de.schnebeck.photoframe.data.image.PhotoFiles
import de.schnebeck.photoframe.data.image.VideoReader
import de.schnebeck.photoframe.data.info.BirthdaySource
import de.schnebeck.photoframe.data.info.FeedParser
import de.schnebeck.photoframe.data.info.HolidaySource
import de.schnebeck.photoframe.data.info.InfoRepository
import de.schnebeck.photoframe.data.info.NewsSource
import de.schnebeck.photoframe.data.info.PeopleFinder
import de.schnebeck.photoframe.data.info.PlaceFinder
import de.schnebeck.photoframe.data.info.PlaceResolver
import de.schnebeck.photoframe.data.info.RegionFinder
import de.schnebeck.photoframe.data.info.WeatherSource
import de.schnebeck.photoframe.data.link.CatalogPublisher
import de.schnebeck.photoframe.data.link.ClientAccess
import de.schnebeck.photoframe.data.link.ClientStore
import de.schnebeck.photoframe.data.link.CommandHandler
import de.schnebeck.photoframe.data.link.CommandInbox
import de.schnebeck.photoframe.data.link.FrameFacts
import de.schnebeck.photoframe.data.link.LinkService
import de.schnebeck.photoframe.data.link.MarksBackup
import de.schnebeck.photoframe.data.link.NoteCommands
import de.schnebeck.photoframe.data.link.PhotoBin
import de.schnebeck.photoframe.data.link.PhotoCommands
import de.schnebeck.photoframe.data.link.PushAlarm
import de.schnebeck.photoframe.data.link.PushConnection
import de.schnebeck.photoframe.data.link.QuietHours
import de.schnebeck.photoframe.data.link.RemoteDisplay
import de.schnebeck.photoframe.data.link.ShareApi
import de.schnebeck.photoframe.data.link.ShowCommands
import de.schnebeck.photoframe.data.link.StatePublisher
import de.schnebeck.photoframe.data.metadata.XmpCaptionParser
import de.schnebeck.photoframe.data.net.HttpClients
import de.schnebeck.photoframe.data.net.SourceFetcher
import de.schnebeck.photoframe.data.notes.NoteRepository
import de.schnebeck.photoframe.data.settings.PhotoMarkStore
import de.schnebeck.photoframe.data.settings.SettingsRepository
import de.schnebeck.photoframe.data.sync.ArchiveRoom
import de.schnebeck.photoframe.data.sync.PhotoImporter
import de.schnebeck.photoframe.data.sync.PhotoSyncer
import de.schnebeck.photoframe.data.sync.SyncCoordinator
import de.schnebeck.photoframe.data.sync.WorkScheduler
import de.schnebeck.photoframe.data.webdav.ConnectionTester
import de.schnebeck.photoframe.data.webdav.FolderFinder
import de.schnebeck.photoframe.data.webdav.OneTimeLogin
import de.schnebeck.photoframe.data.webdav.PropfindParser
import de.schnebeck.photoframe.data.webdav.WebDavClient
import de.schnebeck.photoframe.system.DeviceLocation
import de.schnebeck.photoframe.system.DeviceLock
import de.schnebeck.photoframe.system.FrameStarter
import de.schnebeck.photoframe.system.FrontKeeper
import de.schnebeck.photoframe.system.KioskController
import de.schnebeck.photoframe.system.LightSensor
import de.schnebeck.photoframe.system.MorningAlarm
import de.schnebeck.photoframe.system.NightRest
import de.schnebeck.photoframe.system.TextLanguage
import de.schnebeck.photoframe.ui.slideshow.SlideLoader
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

private val Context.settingsStore by preferencesDataStore(name = "settings")

private const val USER_AGENT = "PhotoFrame/" + BuildConfig.VERSION_NAME

/** Creates the shared objects on first use and hands them to view models and workers. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val http by lazy { HttpClients.create(USER_AGENT) }
    private val database by lazy { PhotoDatabase.open(appContext) }
    private val propfindParser = PropfindParser { Xml.newPullParser() }
    private val webDav by lazy { WebDavClient(http, propfindParser) }

    private val photoFiles by lazy { PhotoFiles(appContext) }
    private val importer by lazy {
        PhotoImporter(
            webDav = webDav,
            files = photoFiles,
            processor = ImageProcessor { DisplaySize.longEdge(appContext) },
            captionParser = XmpCaptionParser { Xml.newPullParser() },
            videos = VideoReader(),
        )
    }
    private val syncer by lazy {
        val room = ArchiveRoom(photoFiles, database.photos())
        PhotoSyncer(webDav, importer, database.photos(), database.folders(), photoFiles, room)
    }

    val texts = TextLanguage(appContext)
    val credentials by lazy { CredentialStore(appContext) }
    val settings by lazy { SettingsRepository(appContext.settingsStore) }
    val marks by lazy { PhotoMarkStore(appContext.settingsStore) }
    val clients by lazy { ClientStore(appContext.settingsStore) }
    val access by lazy { ClientAccess(http, propfindParser, ShareApi(http), clients, credentials::current) }
    val marksBackup by lazy { MarksBackup(marks, access) }
    val notes by lazy { NoteRepository(appContext.settingsStore, clients) }
    val remoteDisplay = RemoteDisplay()
    private val quietHours by lazy { QuietHours(remoteDisplay, settings) }
    private val commandHandler by lazy {
        CommandHandler(
            clients, access, settings, scheduler,
            ShowCommands(clients, photos, remoteDisplay, quietHours),
            PhotoCommands(photos, marks, PhotoBin(access, clients, photos), scheduler),
            NoteCommands(notes, remoteDisplay, quietHours),
        )
    }
    val pushAlarm by lazy { PushAlarm(PushConnection(http)) }
    private val facts: Flow<FrameFacts> by lazy {
        combine(pushAlarm.gap, night.until, remoteDisplay.mode) { gap, until, display ->
            FrameFacts(lightSensor.isAvailable, night.isPossible, gap, until, display)
        }
    }
    val link by lazy {
        LinkService(
            credentials, clients, access, settings, sync, photos,
            CommandInbox(commandHandler::handle),
            StatePublisher(settings, clients, photos, facts, notes.book),
            CatalogPublisher(photoFiles),
            pushAlarm,
        )
    }
    val connectionTester by lazy { ConnectionTester(webDav) }
    val folderFinder by lazy { FolderFinder(webDav, OneTimeLogin(http)) }
    val account by lazy {
        AccountRepository(credentials, settings, database, scheduler, info, photoFiles, marks, access, notes, texts)
    }
    private val fetcher by lazy { SourceFetcher(http) }
    val placeFinder by lazy { PlaceFinder(fetcher) }
    val deviceLocation by lazy { DeviceLocation(appContext) }
    private val placeResolver by lazy { PlaceResolver(placeFinder, settings, deviceLocation::lastKnown) }
    val info by lazy {
        InfoRepository(
            directory = File(appContext.noBackupFilesDir, "info"),
            fetcher = fetcher,
            credentials = credentials,
            settings = settings,
            weatherSource = WeatherSource(fetcher, placeResolver),
            birthdaySource = BirthdaySource(fetcher, webDav),
            holidaySource = HolidaySource(fetcher, placeResolver, RegionFinder(fetcher)),
            newsSource = NewsSource(fetcher, FeedParser { Xml.newPullParser() }, PeopleFinder(fetcher)),
            texts = texts,
        )
    }
    val lightSensor by lazy { LightSensor(appContext) }
    val deviceLock by lazy { DeviceLock(appContext) }
    val starter by lazy { FrameStarter(appContext, deviceLock) }
    private val morningAlarm by lazy { MorningAlarm(appContext) }
    val night by lazy { NightRest(appContext, settings, lightSensor, starter, morningAlarm) }
    val frontKeeper by lazy { FrontKeeper(settings, starter, night) }
    val kiosk by lazy { KioskController(appContext, frontKeeper, deviceLock, starter, morningAlarm) }
    val photos by lazy { PhotoRepository(database.photos(), photoFiles, marks) }
    val sync by lazy { SyncCoordinator(credentials, settings, syncer, clients, marks) }
    val imageLoader by lazy { ImageLoaders.create(appContext) }
    val slideLoader by lazy { SlideLoader(appContext, imageLoader) }
    val scheduler by lazy { WorkScheduler(appContext) }
}
