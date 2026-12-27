// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.domain.info

/** The federal states of Germany with their codes of ISO 3166-2, in the order of these codes. */
enum class GermanState(val code: String) {
    BRANDENBURG("DE-BB"),
    BERLIN("DE-BE"),
    BADEN_WUERTTEMBERG("DE-BW"),
    BAYERN("DE-BY"),
    BREMEN("DE-HB"),
    HESSEN("DE-HE"),
    HAMBURG("DE-HH"),
    MECKLENBURG_VORPOMMERN("DE-MV"),
    NIEDERSACHSEN("DE-NI"),
    NORDRHEIN_WESTFALEN("DE-NW"),
    RHEINLAND_PFALZ("DE-RP"),
    SCHLESWIG_HOLSTEIN("DE-SH"),
    SAARLAND("DE-SL"),
    SACHSEN("DE-SN"),
    SACHSEN_ANHALT("DE-ST"),
    THUERINGEN("DE-TH");

    companion object {
        /** Null outside of Germany. */
        fun of(codes: Set<String>): GermanState? = entries.firstOrNull { it.code in codes }
    }
}
