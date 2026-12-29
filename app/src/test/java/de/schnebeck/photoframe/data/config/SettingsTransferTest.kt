// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.data.config

import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.qrcode.QRCodeReader
import de.schnebeck.photoframe.domain.config.ConfigResult
import de.schnebeck.photoframe.domain.model.AppearanceSettings
import de.schnebeck.photoframe.domain.model.CalendarForm
import de.schnebeck.photoframe.domain.model.FrameCredentials
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.domain.model.FrameSources
import de.schnebeck.photoframe.domain.model.GeoPoint
import de.schnebeck.photoframe.domain.model.InterludeSettings
import de.schnebeck.photoframe.domain.model.LightSettings
import de.schnebeck.photoframe.domain.model.OverlaySettings
import de.schnebeck.photoframe.domain.model.PhotoDateMode
import de.schnebeck.photoframe.domain.model.SlideshowSettings
import de.schnebeck.photoframe.domain.model.StandbySettings
import de.schnebeck.photoframe.domain.model.WeatherPlace
import de.schnebeck.photoframe.ui.settings.QrCode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SettingsTransferTest {
    private val credentials = FrameCredentials("https://cloud.example.com", "frame", "aaaaa-bbbbb-ccccc-ddddd-eeeee")
    private val sources = FrameSources(
        folders = listOf("/All_Frames", "/Living Room"),
        deepFolders = setOf("/Living Room"),
        weatherPlace = WeatherPlace("K\u00f6ln", "Nordrhein-Westfalen", GeoPoint(50.94, 6.96)),
        quotesSource = "/All_Frames/quotes.txt",
    )
    private val settings = FrameSettings(
        slideshow = SlideshowSettings(displaySeconds = 60, favoriteWeight = 5, activeFolder = "/All_Frames"),
        interludes = InterludeSettings(overviewMinutes = 30, pageSeconds = 60, newsSeconds = 30),
        appearance = AppearanceSettings(calendarForm = CalendarForm.DAY_LINE),
        overlays = OverlaySettings(photoDate = PhotoDateMode.ALWAYS),
        standby = StandbySettings(scheduleEnabled = true, onMinute = 480),
        syncIntervalMinutes = 60,
    )

    private fun read(payload: String) = (QrConfigParser.parse(payload) as ConfigResult.Valid).config

    /** What a camera sees of the code. */
    private fun scan(text: String): String {
        val matrix = checkNotNull(QrCode.matrix(text))
        val edge = matrix.width * MODULE_PIXELS
        val pixels = IntArray(edge * edge) { index ->
            if (matrix[index % edge / MODULE_PIXELS, index / edge / MODULE_PIXELS]) 0 else 0xFFFFFF
        }
        val image = BinaryBitmap(GlobalHistogramBinarizer(RGBLuminanceSource(edge, edge, pixels)))
        return QRCodeReader().decode(image).text
    }

    @Test
    fun `another device takes over account, sources and settings`() {
        val config = read(scan(QrConfigWriter.write(credentials, sources, settings)))
        assertEquals(credentials, config.credentials)
        assertEquals(sources, config.sources)
        assertEquals(settings, config.settings)
    }

    @Test
    fun `defaults are left out`() {
        val payload = QrConfigWriter.write(credentials, sources, FrameSettings())
        assertFalse("settings" in payload)
        assertNull(read(payload).settings)
        assertTrue(QrConfigWriter.write(credentials, sources, settings).length < 700)
    }

    @Test
    fun `values outside the offered ranges are corrected`() {
        val code = """{"url":"https://a.example","user":"u","appPassword":"p","folders":["/x"],
            "settings":{"slideshow":{"displaySeconds":0,"transitionMillis":-5,"transition":"UNKNOWN"},
            "interludes":{"overviewMinutes":7,"weatherMinutes":-3,"pageSeconds":100000,"newsSeconds":1},
            "standby":{"onMinute":99999},"light":{"darkLux":50,"brightLux":10},"syncIntervalMinutes":1}}"""
        val taken = checkNotNull(read(code).settings)
        assertEquals(10, taken.slideshow.displaySeconds)
        assertEquals(SlideshowSettings.MIN_TRANSITION_MILLIS, taken.slideshow.transitionMillis)
        assertEquals(SlideshowSettings().transition, taken.slideshow.transition)
        val interludes = InterludeSettings(overviewMinutes = 5, weatherMinutes = 0, pageSeconds = 120, newsSeconds = 10)
        assertEquals(interludes, taken.interludes)
        assertEquals(1_439, taken.standby.onMinute)
        assertEquals(LightSettings(darkLux = 50, brightLux = 51), taken.light)
        assertEquals(15, taken.syncIntervalMinutes)
    }

    @Test
    fun `an impossible position is dropped`() {
        fun place(json: String) =
            read("""{"url":"https://a.example","user":"u","appPassword":"p","folders":["/x"],"place":$json}""")
                .sources.weatherPlace
        assertEquals(WeatherPlace("Town"), place("""{"name":"Town","point":{"latitude":123.0,"longitude":7.0}}"""))
        assertNull(place("""{"name":" "}"""))
        assertNotNull(place("""{"name":"","isDevicePosition":true}"""))
    }

    @Test
    fun `too much for one code is reported`() {
        assertNull(QrCode.matrix("x".repeat(3_000)))
    }

    private companion object {
        const val MODULE_PIXELS = 4
    }
}
