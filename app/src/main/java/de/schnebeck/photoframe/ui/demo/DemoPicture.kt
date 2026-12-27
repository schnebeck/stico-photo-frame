// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.demo

import androidx.annotation.StringRes
import de.schnebeck.photoframe.R
import java.time.LocalDate

/** Painted pictures that take the place of photos in the demo, in the order of their dates. */
enum class DemoPicture(
    /** Null for a picture without a description. */
    @StringRes val caption: Int?,
    val takenOn: LocalDate,
    val isPortrait: Boolean = false,
    val paint: SceneryPainter.() -> Unit,
) {
    SEA(R.string.demo_picture_sea, LocalDate.of(2023, 7, 14), paint = SceneryPainter::sea),
    LIGHTHOUSE(R.string.demo_picture_lighthouse, LocalDate.of(2023, 8, 2), true, SceneryPainter::lighthouse),
    MOUNTAINS(R.string.demo_picture_mountains, LocalDate.of(2024, 2, 18), paint = SceneryPainter::mountains),
    MEADOW(R.string.demo_picture_meadow, LocalDate.of(2024, 5, 9), paint = SceneryPainter::meadow),
    HAZE(R.string.demo_picture_haze, LocalDate.of(2024, 10, 27), paint = SceneryPainter::haze),
    VILLAGE(null, LocalDate.of(2024, 12, 24), paint = SceneryPainter::village),
    BALLOON(R.string.demo_picture_balloon, LocalDate.of(2025, 8, 30), true, SceneryPainter::balloon),
}

private fun SceneryPainter.sea() {
    sky(0xFF2F3E73.toInt(), 0xFFFFB067.toInt())
    cloud(0.2f, 0.22f, 0.05f, 0x55FFD9B8)
    cloud(0.78f, 0.15f, 0.04f, 0x44FFD9B8)
    disc(0.62f, 0.5f, 0.075f, 0xFFFFE9B0.toInt())
    water(0.58f, near = 0xFF1C2A52.toInt(), far = 0xFFD9835C.toInt(), lightAt = 0.62f, light = 0xFFFFE3A6.toInt())
    shape(0xFF1B1D33.toInt(), 0.22f to 0.7f, 0.36f to 0.7f, 0.335f to 0.745f, 0.245f to 0.745f)
    shape(0xFFF6E7D2.toInt(), 0.285f to 0.4f, 0.285f to 0.69f, 0.215f to 0.69f)
    shape(0xFFE5C7A5.toInt(), 0.292f to 0.45f, 0.292f to 0.69f, 0.35f to 0.69f)
}

private fun SceneryPainter.lighthouse() {
    sky(0xFF4B8FC4.toInt(), 0xFFD8ECF2.toInt())
    cloud(0.24f, 0.2f, 0.07f, 0xE6FFFFFF.toInt())
    cloud(0.82f, 0.32f, 0.05f, 0xCCFFFFFF.toInt())
    water(0.66f, near = 0xFF1F5E86.toInt(), far = 0xFF6FB1CC.toInt(), lightAt = 0.3f, light = 0xFFFFFFFF.toInt())
    hills(0.84f, 0.06f, seed = 4, top = 0xFF6E8B4E.toInt(), bottom = 0xFF3E5A34.toInt())
    val red = 0xFFC23B2E.toInt()
    shape(0xFFF7F3EA.toInt(), 0.56f to 0.36f, 0.66f to 0.36f, 0.69f to 0.86f, 0.53f to 0.86f)
    shape(red, 0.553f to 0.46f, 0.667f to 0.46f, 0.673f to 0.56f, 0.547f to 0.56f)
    shape(red, 0.541f to 0.67f, 0.679f to 0.67f, 0.685f to 0.77f, 0.535f to 0.77f)
    box(0.565f, 0.31f, 0.655f, 0.36f, 0xFFFFE28A.toInt())
    box(0.54f, 0.355f, 0.68f, 0.366f, 0xFF3A3A3A.toInt())
    shape(red, 0.55f to 0.31f, 0.61f to 0.26f, 0.67f to 0.31f)
}

private fun SceneryPainter.mountains() {
    sky(0xFF5E9BD1.toInt(), 0xFFF3E3D3.toInt())
    disc(0.24f, 0.24f, 0.05f, 0xFFFFF6DC.toInt())
    shape(0xFF7F93AE.toInt(), 0.02f to 0.8f, 0.3f to 0.3f, 0.56f to 0.8f)
    shape(0xFFF8FAFC.toInt(), 0.23f to 0.425f, 0.3f to 0.3f, 0.363f to 0.42f, 0.32f to 0.4f, 0.29f to 0.45f)
    shape(0xFF6A7F9C.toInt(), 0.36f to 0.85f, 0.68f to 0.2f, 1.02f to 0.85f)
    shape(0xFFFFFFFF.toInt(), 0.594f to 0.375f, 0.68f to 0.2f, 0.77f to 0.375f, 0.72f to 0.34f, 0.67f to 0.41f)
    hills(0.74f, 0.1f, seed = 3, top = 0xFF4F7355.toInt(), bottom = 0xFF2C4A3A.toInt())
    hills(0.88f, 0.07f, seed = 8, top = 0xFF2F5140.toInt(), bottom = 0xFF16291F.toInt())
}

private fun SceneryPainter.meadow() {
    sky(0xFF4FA3DC.toInt(), 0xFFE3F3FA.toInt())
    cloud(0.2f, 0.2f, 0.07f, 0xF2FFFFFF.toInt())
    cloud(0.62f, 0.13f, 0.05f, 0xD9FFFFFF.toInt())
    hills(0.6f, 0.1f, seed = 2, top = 0xFF9CC36B.toInt(), bottom = 0xFF5F9445.toInt())
    hills(0.74f, 0.08f, seed = 6, top = 0xFF7DB04E.toInt(), bottom = 0xFF35692C.toInt())
    box(0.755f, 0.52f, 0.775f, 0.76f, 0xFF5B3F2A.toInt())
    circle(0.765f, 0.4f, 0.13f, 0xFF3F7A35.toInt())
    circle(0.71f, 0.47f, 0.09f, 0xFF4B8A3E.toInt())
    circle(0.82f, 0.47f, 0.095f, 0xFF376D2F.toInt())
    val blossoms = listOf(0.08f to 0.86f, 0.17f to 0.93f, 0.29f to 0.88f, 0.41f to 0.95f, 0.53f to 0.89f, 0.9f to 0.92f)
    blossoms.forEach { (x, y) ->
        circle(x, y, 0.014f, 0xFFF4D03F.toInt())
        circle(x + 0.03f, y + 0.02f, 0.011f, 0xFFF7F7F2.toInt())
    }
}

/** Pale on purpose: shows what the automatic improvement does. */
private fun SceneryPainter.haze() {
    sky(0xFFA9AFB3.toInt(), 0xFFBDBBB5.toInt())
    disc(0.7f, 0.3f, 0.05f, 0xFFC9C6BD.toInt())
    hills(0.55f, 0.12f, seed = 9, top = 0xFFA3A8A8.toInt(), bottom = 0xFF9BA19F.toInt())
    hills(0.68f, 0.1f, seed = 11, top = 0xFF979C95.toInt(), bottom = 0xFF8C9288.toInt())
    hills(0.84f, 0.08f, seed = 13, top = 0xFF8A8A7A.toInt(), bottom = 0xFF7C7A6C.toInt())
}

private fun SceneryPainter.village() {
    sky(0xFF0E1A3A.toInt(), 0xFF3C4F7C.toInt())
    stars(seed = 7, color = 0xFFF4F1DE.toInt())
    disc(0.8f, 0.2f, 0.055f, 0xFFF7F0D0.toInt())
    hills(0.62f, 0.1f, seed = 5, top = 0xFF6F82A8.toInt(), bottom = 0xFF44547A.toInt())
    hills(0.82f, 0.05f, seed = 12, top = 0xFFE9EEF7.toInt(), bottom = 0xFFA9B7D3.toInt())
    for ((x, size) in listOf(0.14f to 0.9f, 0.3f to 1.15f, 0.47f to 0.85f, 0.63f to 1.05f)) {
        val (half, top) = 0.055f * size to 0.84f - 0.13f * size
        box(x - half, top, x + half, 0.86f, 0xFF4A3530.toInt())
        shape(0xFFF3F6FB.toInt(), x - half * 1.25f to top, x to top - 0.11f * size, x + half * 1.25f to top)
        box(x - half * 0.6f, top + 0.03f, x - half * 0.15f, top + 0.075f, 0xFFFFD36B.toInt())
        box(x + half * 0.15f, top + 0.03f, x + half * 0.6f, top + 0.075f, 0xFFFFD36B.toInt())
    }
}

private fun SceneryPainter.balloon() {
    sky(0xFF3D7FBF.toInt(), 0xFFFBE3C0.toInt())
    cloud(0.78f, 0.18f, 0.06f, 0xD9FFFFFF.toInt())
    cloud(0.2f, 0.56f, 0.05f, 0xB3FFFFFF.toInt())
    oval(0.46f, 0.32f, 0.27f, 0.29f, 0xFFD9482F.toInt())
    oval(0.46f, 0.32f, 0.17f, 0.29f, 0xFFF2B134.toInt())
    oval(0.46f, 0.32f, 0.06f, 0.29f, 0xFFD9482F.toInt())
    shape(0x99F7F3EA.toInt(), 0.37f to 0.49f, 0.375f to 0.49f, 0.43f to 0.57f, 0.425f to 0.57f)
    shape(0x99F7F3EA.toInt(), 0.55f to 0.49f, 0.545f to 0.49f, 0.49f to 0.57f, 0.495f to 0.57f)
    box(0.42f, 0.57f, 0.5f, 0.615f, 0xFF6B4527.toInt())
    hills(0.82f, 0.08f, seed = 14, top = 0xFF7FA653.toInt(), bottom = 0xFF4B7738.toInt())
    hills(0.92f, 0.05f, seed = 15, top = 0xFFD8B24A.toInt(), bottom = 0xFF9A7A2C.toInt())
}
