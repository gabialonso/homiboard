// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import android.app.Activity
import android.view.ViewStub
import android.widget.FrameLayout
import helium314.keyboard.keyboard.inflateWithInsets
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class LateViewInsetsTest {
    // Robolectric does not dispatch insets a second time, so only the request can be tested
    @Test fun viewAddedLateRequestsInsets() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        var requested = false
        val frame = object : FrameLayout(activity) {
            @Deprecated("Deprecated in Java")
            override fun requestFitSystemWindows() { requested = true }
        }
        val stub = ViewStub(activity, android.R.layout.simple_list_item_1)
        frame.addView(stub)
        activity.setContentView(frame)
        requested = false

        stub.inflateWithInsets()
        assertTrue(requested)
    }
}
