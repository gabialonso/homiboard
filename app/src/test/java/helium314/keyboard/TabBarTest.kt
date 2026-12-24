// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import helium314.keyboard.design.Tokens
import helium314.keyboard.latin.R
import helium314.keyboard.settings.SettingsTab
import helium314.keyboard.settings.TabBar
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TabBarTest {
    private val dragged = mutableListOf<Float>()
    private val selected = mutableListOf<Int>()

    @Test fun selectionFollowsTheFingerAndSettlesOnTheNearestTab() {
        val view = show()
        drag(view, from = 0.1f, to = 0.6f)
        assertTrue(dragged.size > 1, "no movement while dragging: $dragged")
        assertEquals(dragged.sorted(), dragged, "the selection must follow the finger")
        assertEquals(listOf(2), selected)
    }

    @Test fun selectionStaysInsideTheBar() {
        val view = show()
        drag(view, from = 0.5f, to = 2f)
        assertEquals(3f, dragged.last())
        assertEquals(listOf(3), selected)
    }

    @Test fun draggingFollowsTheFingerInRightToLeftLanguages() {
        val view = show(LayoutDirection.Rtl)
        drag(view, from = 0.5f, to = -1f) // to the left end, where the last tab is
        assertEquals(listOf(3), selected)
    }

    @Test fun tapStillSelects() {
        val view = show()
        drag(view, from = 0.4f, to = 0.4f)
        assertEquals(emptyList(), dragged)
        assertEquals(listOf(1), selected)
    }

    @Test fun barGrowsToFitLargeText() {
        val normal = show().height
        RuntimeEnvironment.setFontScale(2f)
        val large = show().height
        assertTrue(large > normal, "labels are cut: $large instead of more than $normal")
    }

    private fun show(direction: LayoutDirection = LayoutDirection.Ltr): View {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val tabs = List(4) { SettingsTab(R.string.version, R.drawable.ic_tab_more) {} }
        activity.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                TabBar(tabs, { 0f }, { 0 }, { selected.add(it) }, { dragged.add(it) }, rememberGraphicsLayer())
            }
        }
        ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
        // events sent to the window do not reach compose in Robolectric
        return (activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0) as ViewGroup).getChildAt(0)
    }

    /** [from] and [to] are fractions of the width of the screen, which the bar spans apart from its margins */
    private fun drag(view: View, from: Float, to: Float) {
        val down = SystemClock.uptimeMillis()
        val y = Tokens.SIZE_TAB_BAR_HEIGHT_DP * view.resources.displayMetrics.density / 2
        fun send(action: Int, x: Float, time: Long) {
            val event = MotionEvent.obtain(down, time, action, x * view.width, y, 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            view.dispatchTouchEvent(event)
            event.recycle()
            ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
        }
        send(MotionEvent.ACTION_DOWN, from, down)
        if (to != from)
            for (step in 1..10) send(MotionEvent.ACTION_MOVE, from + (to - from) * step / 10, down + step * 16)
        send(MotionEvent.ACTION_UP, to, down + 200)
    }
}
