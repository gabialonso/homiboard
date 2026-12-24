// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.common

object Links {
    const val DICTIONARY_URL = "https://codeberg.org/Helium314/aosp-dictionaries"
    const val DICTIONARY_DOWNLOAD_SUFFIX = "/raw/branch/main/"
    const val DICTIONARY_NORMAL_SUFFIX = "dictionaries/"
    const val DICTIONARY_EMOJI_CLDR_SUFFIX = "emoji_cldr_signal_dictionaries/"
    const val GITHUB = "https://github.com/gabialonso/homiboard"
    const val LICENSE = "$GITHUB/blob/HEAD/LICENSE"
    // layouts have the same format as in HeliBoard
    private const val HELIBOARD = "https://github.com/HeliBorg/HeliBoard"
    const val LAYOUT_WIKI_URL = "$HELIBOARD/wiki/2.-Layouts"
    const val CUSTOM_LAYOUTS = "$HELIBOARD/discussions/categories/custom-layout"
}

val combiningRange = 0x300..0x35b
