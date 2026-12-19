package com.rideapp.rider

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * App ka root. Pages: 0 = Start, 1 = OTP, 2 = Home.
 * Sab page badalne par liquid transition yahin se hota hai.
 */
@Composable
fun RideRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // cover: glow ring screen ko kitna cover kar chuki hai (0 -> 1)
    // fade:  cover ke baad overlay kitna hat chuka hai (0 -> 1)
    val cover = remember { Animatable(0f) }
    val fade = remember { Animatable(0f) }

    // Agar pehle se login hai to seedha Home (page 2) se shuru
    var page by rememberSaveable { mutableStateOf(if (Session.isLoggedIn(context)) 2 else 0) }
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

        val fromSkip = Offset(wPx * 0.88f, hPx * 0.07f)
        val fromVerify = Offset(wPx * 0.5f, hPx * 0.86f)
        val fromBack = Offset(wPx * 0.12f, hPx * 0.06f)

        when (page) {
            0 -> StartScreen(
                onContinue = { p -> go(1, Offset(wPx * 0.5f, hPx * 0.46f), p) },
                onSkip = { go(2, fromSkip, null) },
                onSocial = {}
            )

            1 -> OtpScreen(
                phone = phone,
                onBack = { go(0, fromBack, null) },
                onVerified = {
                    scope.launch {
                        val name = KycRepository.nameForPhone(phone)
                        Session.saveLogin(context, phone, name)
                        go(2, fromVerify, null)
                    }
                }
            )

            else -> HomeScreen(
                onLogout = {
                    Session.logout(context)
                    go(0, fromBack, null)
                }
            )
        }

        // Overlay sirf transition ke dauran mount hota hai.
        if (busy) {
            LiquidOverlay(
                cover = cover,
                fade = fade,
                origin = origin,
                modifier = Modifier.fillMaxSize()
            )
        }

        BackHandler(enabled = page == 1 && !busy) {
            go(0, fromBack, null)
        }
    }
}
