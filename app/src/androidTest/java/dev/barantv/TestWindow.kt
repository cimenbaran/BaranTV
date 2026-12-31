package dev.barantv

import android.os.Build
import android.view.View
import androidx.compose.ui.platform.ViewRootForTest

internal fun ViewRootForTest.testWindow(): View {
    val root = view.rootView
    // Robolectric 4.14 does not deliver window activation to a separate Compose
    // dialog. Supply that window event only in the simulation. D-pad dispatch
    // and focus traversal are still handled by the real composables.
    if (Build.FINGERPRINT == "robolectric" && !root.hasWindowFocus()) {
        root.dispatchWindowFocusChanged(true)
    }
    return root
}
