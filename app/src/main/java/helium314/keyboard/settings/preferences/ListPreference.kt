package helium314.keyboard.settings.preferences

import helium314.keyboard.settings.ChoiceMenu
import helium314.keyboard.latin.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.runtime.remember
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import android.content.SharedPreferences
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.Setting

/** [items] are displayString to value */
@Composable
fun <T: Any> ListPreference(
    setting: Setting,
    items: List<Pair<String, T>>,
    default: T,
    onChanged: (T) -> Unit = { }
) {
    var expanded by remember { mutableStateOf(false) }
    val prefs = LocalContext.current.prefs()
    val selected = items.firstOrNull { it.second == getPrefOfType(prefs, setting.key, default) } ?: items.first()
    Preference(
        name = setting.title,
        onClick = { expanded = true },
        value = {
            // the menu is in here so it opens next to the value
            Box {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val color = MaterialTheme.colorScheme.onSurfaceVariant
                    Text(selected.first, style = MaterialTheme.typography.bodyMedium, color = color)
                    Icon(painterResource(R.drawable.ic_unfold), null, Modifier.padding(start = 4.dp), tint = color)
                }
                ChoiceMenu(expanded, { expanded = false }, items, selected, {
                    if (it == selected) return@ChoiceMenu
                    putPrefOfType(prefs, setting.key, it.second)
                    onChanged(it.second)
                }) { Text(it.first) }
            }
        }
    )
}

@Suppress("UNCHECKED_CAST")
fun <T: Any> getPrefOfType(prefs: SharedPreferences, key: String, default: T): T =
    when (default) {
        is String -> prefs.getString(key, default)
        is Int -> prefs.getInt(key, default)
        is Long -> prefs.getLong(key, default)
        is Float -> prefs.getFloat(key, default)
        is Boolean -> prefs.getBoolean(key, default)
        else -> throw IllegalArgumentException("unknown type ${default.javaClass}")
    } as T

private fun <T: Any> putPrefOfType(prefs: SharedPreferences, key: String, value: T) =
    prefs.edit {
        when (value) {
            is String -> putString(key, value)
            is Int -> putInt(key, value)
            is Long -> putLong(key, value)
            is Float -> putFloat(key, value)
            is Boolean -> putBoolean(key, value)
            else -> throw IllegalArgumentException("unknown type ${value.javaClass}")
        }
    }
