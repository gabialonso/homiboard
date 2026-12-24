// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin

import android.content.Context
import androidx.core.content.edit
import helium314.keyboard.latin.dictionary.DictionaryInfoUtils
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.latin.utils.upgradeToolbarPrefs

/** Also used after restoring a backup, which may be from an older version or from HeliBoard. */
fun checkVersionUpgrade(context: Context) {
    val prefs = context.prefs()
    val oldVersion = prefs.getInt(Settings.PREF_VERSION_CODE, 0)
    if (oldVersion == BuildConfig.VERSION_CODE) return
    prefs.edit {
        putInt(Settings.PREF_VERSION_CODE, BuildConfig.VERSION_CODE)
        // these can't be changed in the settings any more
        Settings.INTERNAL_PREFS.forEach { remove(it) }
    }
    if (oldVersion == 0) return
    // clear extracted dictionaries, in case updated version contains newer ones
    DictionaryInfoUtils.getCacheDirectories(context).forEach { dir ->
        dir.listFiles().orEmpty().filterNot { it.name.endsWith(DictionaryInfoUtils.USER_DICTIONARY_SUFFIX) }.forEach { it.delete() }
    }
    upgradeToolbarPrefs(prefs)
}
