package com.ay.markyou

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/** What each sheet asks of the page blur (0..1); the strongest wins. Same approach as Brief You. */
private object PageBlurAsks {
    val asks = HashMap<Any, Float>()
    /** The radius last put on the window, so an unchanged blur is not set again. */
    var applied = -1f
}

/**
 * Blurs the app's page behind a dialog (Android 12 and up; elsewhere the dim alone). [amount] is 0..1.
 * It blurs the app window's own picture (a render effect on its root view), which is cheap and does not
 * depend on the device allowing window blur.
 */
@Composable
fun PageBlur(amount: Float) {
    if (android.os.Build.VERSION.SDK_INT < 31) return
    val context = LocalContext.current
    val owner = remember { Any() }
    val radius = with(LocalDensity.current) { 20.dp.toPx() }
    fun apply() {
        var c: android.content.Context? = context
        while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
        val root = (c as? android.app.Activity)?.window?.decorView ?: return
        val r = (PageBlurAsks.asks.values.maxOrNull() ?: 0f) * radius
        if (kotlin.math.abs(r - PageBlurAsks.applied) < 0.5f && (r >= 0.5f) == (PageBlurAsks.applied >= 0.5f)) return
        PageBlurAsks.applied = r
        root.setRenderEffect(
            if (r >= 0.5f) android.graphics.RenderEffect.createBlurEffect(r, r, android.graphics.Shader.TileMode.CLAMP) else null
        )
    }
    SideEffect {
        PageBlurAsks.asks[owner] = amount
        apply()
    }
    DisposableEffect(owner) {
        onDispose {
            PageBlurAsks.asks.remove(owner)
            apply()
        }
    }
}

