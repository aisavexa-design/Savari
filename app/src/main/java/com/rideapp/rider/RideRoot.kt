package com.rideapp.rider

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * App ka root. Pages ke beech liquid transition yahin hota hai.
 * page 0 = Start, page 1 = OTP
 */
@Composable
fun RideRoot() {
    val scope = rememberCoroutineScope()

    // cover: glow ring screen ko kitna cover kar chuki hai (0 -> 1)
    // fade:  cover ke baad overlay kitna hat chuka hai (0 -> 1)
    val cover = remember { Animatable(0f) }
    val fade = remember { Animatable(0f) }

    var page by rememberSaveable { mutableStateOf(0) }
    var phone by rememberSaveable { mutableStateOf("") }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var busy by remember { mutableStateOf(false) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }

        fun go(target: Int, from: Offset, newPhone: String?) {
            if (busy || target == page) return
            busy = true
            origin = from
            scope.launch {
                // 1. Liquid screen ko cover kare
                cover.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
                // 2. Poori screen covered hone ke baad page badle
                if (newPhone != null) phone = newPhone
                page = target
                // 3. Thoda ruk kar liquid hate, naya page reveal ho
                delay(250)
                fade.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
                cover.snapTo(0f)
                fade.snapTo(0f)
                busy = false
            }
        }

        if (page == 0) {
            StartScreen(
                onContinue = { p -> go(1, Offset(wPx * 0.5f, hPx * 0.46f), p) },
                onSkip = {},
                onSocial = {}
            )
        } else {
            OtpScreen(
                phone = phone,
                onBack = { go(0, Offset(wPx * 0.12f, hPx * 0.06f), null) },
                onVerified = {}
            )
        }

        LiquidOverlay(
            cover = cover,
            fade = fade,
            origin = origin,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(busy) {
                    // Transition ke dauran taps block karo
                    if (busy) detectTapGestures { }
                }
        )

        BackHandler(enabled = page == 1 && !busy) {
            go(0, Offset(wPx * 0.12f, hPx * 0.06f), null)
        }
    }
}
