// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.ui.slideshow

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import de.schnebeck.photoframe.domain.model.AppearanceSettings
import de.schnebeck.photoframe.domain.model.SlideshowSettings
import de.schnebeck.photoframe.domain.slideshow.AreaShift
import de.schnebeck.photoframe.domain.slideshow.KenBurnsMotion
import de.schnebeck.photoframe.domain.slideshow.PageLayout
import de.schnebeck.photoframe.ui.calendar.place
import de.schnebeck.photoframe.ui.controls.lifted
import de.schnebeck.photoframe.ui.controls.PhotoLift
import de.schnebeck.photoframe.ui.video.LocalSoundSwitch
import de.schnebeck.photoframe.ui.video.Playback
import de.schnebeck.photoframe.ui.video.SoundMark
import de.schnebeck.photoframe.ui.video.VideoView
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

val PairGap = 8.dp
private val BackdropShade = Color(0xFF6E6E6E)

/** The symbol is gone before the photo has made room for the controls. */
private const val MARK_SPEED = 2.5f

/** What a video does, or null while it has not begun, and the place of the symbol for its sound. */
@Immutable
class VideoStage(val playback: Playback?, val soundCorner: Alignment)

/**
 * One slide: border or blurred backdrop, and in front of it the photos, on the page of a calendar in the
 * window of its [layout]. The slow camera movement rests unless [isMoving]. The [lift] takes the photos
 * to their smaller place beside the controls by means of [shift]. Without photos, everything else is there.
 */
@Composable
fun SlideView(
    slide: LoadedSlide,
    slideshow: SlideshowSettings,
    appearance: AppearanceSettings,
    borderColor: Color,
    layout: PageLayout?,
    isMoving: Boolean,
    lift: PhotoLift,
    shift: AreaShift,
    video: VideoStage,
    hasPhotos: Boolean = true,
) {
    Box(Modifier.fillMaxSize().background(borderColor)) {
        slide.backdrop?.let { backdrop ->
            Image(
                bitmap = backdrop,
                contentDescription = null,
                modifier = if (layout == null) Modifier.fillMaxSize() else Modifier.place(layout.window),
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.tint(BackdropShade, BlendMode.Modulate),
            )
        }
        Spacer(Modifier.fillMaxSize().drawBehind { drawRect(lift.ground, alpha = lift.progress()) })
        val progress = remember(slide.slide.id) { Animatable(0f) }
        LaunchedEffect(slide.slide.id, slideshow.kenBurns, isMoving) {
            if (slideshow.kenBurns && isMoving) {
                val rest = ((1f - progress.value) * visibleMillis(slideshow)).roundToInt()
                progress.animateTo(1f, tween(rest, easing = LinearEasing))
            }
        }
        // A video has a movement of its own
        val motion = if (slideshow.kenBurns && slide.slide.video == null) slide.motion else KenBurnsMotion.NONE
        val space = if (layout == null) Modifier.fillMaxSize() else Modifier.place(layout.photo)
        Box(Modifier.fillMaxSize().alpha(if (hasPhotos) 1f else 0f).lifted(shift, lift.progress)) {
            Row(space, horizontalArrangement = Arrangement.spacedBy(PairGap)) {
                slide.pictures.forEach { picture ->
                    Picture(
                        picture = picture,
                        motion = motion,
                        progress = { progress.value },
                        calm = lift.progress,
                        isEnhanced = appearance.autoEnhance,
                        modifier = Modifier.weight(if (layout == null) 1f else picture.ratio).fillMaxHeight(),
                    )
                }
            }
            Video(slide, video.playback, space)
        }
        if (slide.slide.video?.hasSound == true) {
            val visibility = Modifier.graphicsLayer { alpha = (1f - lift.progress() * MARK_SPEED).coerceAtLeast(0f) }
            Box(space.then(visibility)) { Sound(slide, video) }
        }
    }
}

/** The moving picture lies exactly on the first one, which stays visible until it begins. */
@Composable
private fun Video(slide: LoadedSlide, playback: Playback?, space: Modifier) {
    val clip = slide.slide.video ?: return
    if (playback == null) {
        return
    }
    val sound = LocalSoundSwitch.current
    val id = slide.slide.id
    Box(space, contentAlignment = Alignment.Center) {
        VideoView(
            clip = clip,
            playback = playback,
            onEnded = { sound.onEnded(id) },
            onSilenced = { sound.onSwitch(id, false) },
            modifier = Modifier.aspectRatio(slide.ratio),
        )
    }
}

@Composable
private fun BoxScope.Sound(slide: LoadedSlide, video: VideoStage) {
    val sound = LocalSoundSwitch.current
    val isLoud = video.playback == Playback.LOUD
    SoundMark(isLoud, { sound.onSwitch(slide.slide.id, it) }, Modifier.align(video.soundCorner))
}

/** The camera movement goes back to the whole picture as [calm] approaches 1. */
@Composable
private fun Picture(
    picture: LoadedPicture,
    motion: KenBurnsMotion,
    progress: () -> Float,
    calm: () -> Float,
    isEnhanced: Boolean,
    modifier: Modifier,
) {
    val filter = remember(picture, isEnhanced) {
        picture.enhancement?.takeIf { isEnhanced }?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }
    }
    Box(modifier.clipToBounds()) {
        Image(
            bitmap = picture.image,
            contentDescription = picture.photo.caption,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                val position = progress()
                val strength = 1f - calm()
                val scale = lerp(1f, lerp(motion.startScale, motion.endScale, position), strength)
                scaleX = scale
                scaleY = scale
                translationX = lerp(motion.startOffsetX, motion.endOffsetX, position) * strength * size.width
                translationY = lerp(motion.startOffsetY, motion.endOffsetY, position) * strength * size.height
            },
            contentScale = ContentScale.Fit,
            colorFilter = filter,
        )
    }
}

/** The movement covers the display time and both transitions, so it never stands still. */
private fun visibleMillis(slideshow: SlideshowSettings): Int =
    slideshow.displaySeconds.seconds.inWholeMilliseconds.toInt() + 2 * slideshow.transitionMillis
