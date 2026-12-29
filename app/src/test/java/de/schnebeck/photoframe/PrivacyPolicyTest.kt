// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The privacy policy has to name every service the frame asks, in both languages. */
class PrivacyPolicyTest {
    private val policies = listOf("de.md", "en.md").associateWith { File("../core/docs/privacy/$it").readText() }

    /** Ends of the host names and how the table of the policy calls the service. */
    private val services = mapOf(
        "open-meteo.com" to "Open-Meteo",
        "nominatim.openstreetmap.org" to "Nominatim",
        "openholidaysapi.org" to "OpenHolidays",
        "zitat-service.de" to "zitat-service.de",
        "bing.com" to "Bing",
        "picsum.photos" to "Lorem Picsum",
        "tagesschau.de" to "tagesschau.de",
        "spiegel.de" to "spiegel.de",
        "wikipedia.org" to "Wikipedia",
    )

    /** Addresses the user opens on the phone; the frame sends nothing there. */
    private val links = setOf("github.com")

    /** Names of XML vocabularies begin with http and are no addresses. */
    private val hosts = listOf("src/main/java", "../core/src/main/java")
        .flatMap { File(it).walkTopDown().filter { file -> file.extension == "kt" } }
        .flatMap { file -> Regex("https://([a-z0-9.-]+)").findAll(file.readText()).map { it.groupValues[1] } }
        .toSet() - links

    private fun serviceOf(host: String): String? =
        services.entries.firstOrNull { (end, _) -> host == end || host.endsWith(".$end") }?.value

    @Test
    fun `every service in the code is in the table`() {
        assertTrue(hosts.size >= services.size, "Only found $hosts")
        for (host in hosts) {
            val service = serviceOf(host)
            assertTrue(service != null, "$host is missing in the privacy policy and in this test")
            for ((name, policy) in policies) {
                assertTrue("| [$service](" in policy, "$name does not name $service")
            }
        }
    }

    @Test
    fun `the table names no service the frame does not ask`() {
        val asked = hosts.mapNotNull(::serviceOf).toSet()
        val firstCell = Regex("""^\| \[([^\]]+)]""", RegexOption.MULTILINE)
        for ((name, policy) in policies) {
            assertEquals(asked, firstCell.findAll(policy).map { it.groupValues[1] }.toSet(), name)
        }
    }

    @Test
    fun `both languages have the same date and the same chapters`() {
        val (german, english) = policies.values.toList()
        assertEquals(dateIn(german).filter(Char::isDigit), dateIn(english).filter(Char::isDigit))
        assertEquals(chaptersIn(german), chaptersIn(english))
    }

    private fun dateIn(policy: String): String =
        policy.lines().first { it.startsWith("Stand:") || it.startsWith("Last updated:") }

    private fun chaptersIn(policy: String): Int = policy.lines().count { it.startsWith("## ") }
}
