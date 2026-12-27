// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.slideshow

import de.schnebeck.photoframe.domain.model.Photo

/**
 * Random order of a round. Each photo has a position between 0 and 1 that follows from [seed] and
 * the photo alone. Photos that arrive or disappear therefore leave the order of the others untouched,
 * so that a running slideshow does not repeat itself. A photo with several copies has one of them in
 * each part of the round.
 */
class PhotoOrder(private val seed: Int, private val copiesOf: (Photo) -> Int = { 1 }) {
    private class Entry(val photo: Photo, val copy: Int, val position: Double)

    /** A new round. The photos [before], shown at the end of the last one, stay out of its first part. */
    fun round(photos: List<Photo>, before: List<Photo> = emptyList()): List<Photo> {
        val order = sorted(photos).map { it.photo }
        val recent = before.map { it.id }.toSet()
        val start = order.indices.filter { order[it].id !in recent }.take(partOf(order.size)).toSet()
        val (first, rest) = order.withIndex().partition { it.index in start }
        return spread((first + rest).map { it.value }, before)
    }

    /** What is left of a running round in which the photos [shown] have had their turn. */
    fun rest(photos: List<Photo>, shown: List<Photo>): List<Photo> {
        val entries = sorted(photos)
        val counts = shown.groupingBy { it.id }.eachCount()
        val progress = if (entries.isEmpty()) 0.0 else shown.size.toDouble() / entries.size
        val left = entries.filter { entry ->
            val count = counts[entry.photo.id] ?: 0
            // A photo that has just become a favourite does not come again at once
            entry.copy >= count && (count == 0 || entry.position > progress)
        }
        return spread(left.map { it.photo }, shown)
    }

    private fun sorted(photos: List<Photo>): List<Entry> = photos
        .flatMap { photo ->
            // In a small collection, more copies would have to follow each other
            val copies = copiesOf(photo).coerceIn(1, maxOf(1, photos.size / 2))
            (0 until copies).map { copy -> Entry(photo, copy, (copy + share(photo, copy)) / copies) }
        }
        .sortedWith(compareBy<Entry> { it.position }.thenBy { it.photo.id })

    private fun share(photo: Photo, copy: Int): Double =
        mix(photo.id.hashCode() xor mix(seed + copy)).toUInt().toDouble() / HASH_RANGE

    /** Keeps copies of a photo apart from each other; [before] are the photos shown last. */
    private fun spread(photos: List<Photo>, before: List<Photo> = emptyList()): List<Photo> {
        val variety = photos.distinctBy { it.id }.size
        if (variety == photos.size && before.isEmpty()) {
            return photos
        }
        val distance = minOf(MIN_DISTANCE, variety / 2)
        val start = before.takeLast(distance)
        val order = start.toMutableList()
        val waiting = ArrayDeque(photos)
        while (waiting.isNotEmpty()) {
            val recent = order.takeLast(distance).map { it.id }
            val position = waiting.indexOfFirst { it.id !in recent }
            if (position >= 0) {
                order += waiting.removeAt(position)
            } else {
                val copy = waiting.removeAt(0)
                order.add(placeFor(copy, order, start.size), copy)
            }
        }
        return order.drop(start.size)
    }

    /** The last place from [start] on at which [photo] does not stand beside a copy of itself. */
    private fun placeFor(photo: Photo, order: List<Photo>, start: Int): Int {
        val isFree = { index: Int -> order.getOrNull(index)?.id != photo.id }
        return (order.size downTo start).firstOrNull { isFree(it - 1) && isFree(it) } ?: order.size
    }

    companion object {
        private const val HASH_FACTOR = 0x9E3779B1.toInt()
        private const val HASH_SHIFT = 15
        private const val HASH_RANGE = 4_294_967_296.0

        /** Photos between two copies of the same one, if there are enough others. */
        private const val MIN_DISTANCE = 4

        private const val PARTS_PER_ROUND = 3

        /** Size of the first or the last part of a round with [size] elements. */
        fun partOf(size: Int): Int = maxOf(1, size / PARTS_PER_ROUND)

        /** Seed of the round that follows the one with [seed]. */
        fun seedAfter(seed: Int): Int = mix(seed + 1)

        private fun mix(value: Int): Int {
            val spread = value * HASH_FACTOR
            return spread xor (spread ushr HASH_SHIFT)
        }
    }
}
