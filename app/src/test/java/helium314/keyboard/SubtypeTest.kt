package helium314.keyboard

import helium314.keyboard.keyboard.KeyboardElement
import helium314.keyboard.keyboard.KeyboardLayoutSet
import helium314.keyboard.keyboard.internal.KeyboardParams
import helium314.keyboard.keyboard.internal.keyboard_parser.LocaleKeyboardInfos
import helium314.keyboard.latin.LatinIME
import helium314.keyboard.latin.RichInputMethodSubtype
import helium314.keyboard.latin.common.LocaleUtils.constructLocale
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.settings.SettingsSubtype.Companion.toSettingsSubtype
import helium314.keyboard.latin.utils.LanguageOnSpacebarUtils
import helium314.keyboard.latin.utils.LayoutType
import helium314.keyboard.latin.utils.POPUP_KEYS_LAYOUT
import helium314.keyboard.latin.utils.SubtypeSettings
import helium314.keyboard.latin.utils.SubtypeUtilsAdditional
import helium314.keyboard.latin.utils.getSecondaryLocales
import helium314.keyboard.latin.utils.prefs
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(shadows = [
    ShadowInputMethodManager2::class
])
class SubtypeTest {
    private val latinIME = Robolectric.setupService(LatinIME::class.java)
    private val params = KeyboardParams()

    init {
        ShadowLog.setupLogging()
        ShadowLog.stream = System.out
        params.mId = KeyboardLayoutSet.getFakeKeyboardId(KeyboardElement.ALPHABET)
        params.mPopupKeyOrder.add(POPUP_KEYS_LAYOUT)
        LocaleKeyboardInfos.addLocaleKeyTextsToParams(latinIME, params, LocaleKeyboardInfos.POPUP_KEYS_NORMAL)
    }

    @Test fun languageIsOnSpaceBarOnlyIfThereIsAChoice() {
        val subtype = RichInputMethodSubtype.get(SubtypeSettings.getResourceSubtypesForLocale("es".constructLocale()).first())
        LanguageOnSpacebarUtils.setEnabledSubtypes(listOf(subtype.rawSubtype))
        assertEquals(LanguageOnSpacebarUtils.FORMAT_TYPE_NONE, LanguageOnSpacebarUtils.getLanguageOnSpacebarFormatType(subtype))
        val other = SubtypeSettings.getResourceSubtypesForLocale("en-US".constructLocale()).first()
        LanguageOnSpacebarUtils.setEnabledSubtypes(listOf(subtype.rawSubtype, other))
        assertEquals(LanguageOnSpacebarUtils.FORMAT_TYPE_LANGUAGE_ONLY, LanguageOnSpacebarUtils.getLanguageOnSpacebarFormatType(subtype))
    }

    @Test fun enablingALanguageKeepsTheAutomaticOnes() {
        val ctx = latinIME
        ctx.prefs().edit().putString(Settings.PREF_ENABLED_SUBTYPES, "").apply()
        SubtypeSettings.reloadEnabledSubtypes(ctx)
        val automatic = SubtypeSettings.getEnabledSubtypes(true).toList()
        val british = SubtypeSettings.getResourceSubtypesForLocale("en-GB".constructLocale()).first()

        SubtypeSettings.setEnabled(ctx, british, true)

        assertEquals((automatic + british).toSet(), SubtypeSettings.getEnabledSubtypes().toSet())
    }

    @Test fun spanishAndEnglishAreUsedTogetherByDefault() {
        val secondary = { tag: String ->
            getSecondaryLocales(SubtypeSettings.getResourceSubtypesForLocale(tag.constructLocale()).first().extraValue).map { it.toLanguageTag() }
        }
        for (tag in listOf("es", "es-US", "es-419")) assertEquals(listOf("en-US"), secondary(tag))
        for (tag in listOf("en-US", "en-GB")) assertEquals(listOf("es"), secondary(tag))
    }

    @Test fun emptyAdditionalSubtypesResultsInEmptyList() {
        // avoid issues where empty string results in additional subtype for undefined locale
        val prefs = latinIME.prefs()
        prefs.edit().putString(Settings.PREF_ADDITIONAL_SUBTYPES, "").apply()
        assertTrue(SubtypeSettings.getAdditionalSubtypes().isEmpty())
        val from = SubtypeSettings.getResourceSubtypesForLocale("es".constructLocale()).first()

        // no change, and "changed" subtype actually is resource subtype -> still expect empty list
        SubtypeUtilsAdditional.changeAdditionalSubtype(from.toSettingsSubtype(), from.toSettingsSubtype(), latinIME)
        assertEquals(emptyList(), SubtypeSettings.getAdditionalSubtypes().map { it.toSettingsSubtype() })
    }

    @Test fun subtypeStaysEnabledOnEdits() {
        val prefs = latinIME.prefs()
        prefs.edit().putString(Settings.PREF_ADDITIONAL_SUBTYPES, "").apply() // clear it for convenience

        // edit enabled resource subtype
        val from = SubtypeSettings.getResourceSubtypesForLocale("es".constructLocale()).first()
        SubtypeSettings.addEnabledSubtype(prefs, from)
        val to = from.toSettingsSubtype().withLayout(LayoutType.SYMBOLS, "symbols_arabic")
        SubtypeUtilsAdditional.changeAdditionalSubtype(from.toSettingsSubtype(), to, latinIME)
        assertEquals(to, SubtypeSettings.getEnabledSubtypes(false).single().toSettingsSubtype())

        // change the new subtype to effectively be the same as original resource subtype
        val toNew = to.withoutLayout(LayoutType.SYMBOLS)
        assertEquals(from.toSettingsSubtype(), toNew)
        SubtypeUtilsAdditional.changeAdditionalSubtype(to, toNew, latinIME)
        assertEquals(emptyList(), SubtypeSettings.getAdditionalSubtypes().map { it.toSettingsSubtype() })
        assertEquals(from.toSettingsSubtype(), SubtypeSettings.getEnabledSubtypes(false).single().toSettingsSubtype())
    }
}
