package com.rideapp.rider

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
 * App ka root. Pages: 0 = Start, 1 = OTP, 2 = Home, 3 = Book.
 * Sab page badalne par liquid transition yahin se hota hai.
 */
@Composable
fun RideRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val cover = remember { Animatable(0f) }
    val fade = remember { Animatable(0f) }

    var page by rememberSaveable { mutableStateOf(if (Session.isLoggedIn(context)) 2 else 0) }
    var phone by rememberSaveable { mutableStateOf("") }
    var homeTab by rememberSaveable { mutableIntStateOf(0) }
    var vehicleIndex by rememberSaveable { mutableIntStateOf(0) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var busy by remember { mutableStateOf(false) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }

        fun runLiquid(from: Offset, change: () -> Unit) {
            if (busy) return
            busy = true
            origin = from
            scope.launch {
                cover.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
                change()
                delay(250)
                fade.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
                cover.snapTo(0f)
                fade.snapTo(0f)
                busy = false
            }
        }

        fun go(target: Int, from: Offset, newPhone: String?) {
            if (target == page) return
            runLiquid(from) {
                if (newPhone != null) phone = newPhone
                page = target
            }
        }

        fun switchHomeTab(target: Int, from: Offset) {
            if (target == homeTab) return
            runLiquid(from) { homeTab = target }
        }

        val fromSkip = Offset(wPx * 0.88f, hPx * 0.07f)
        val fromVerify = Offset(wPx * 0.5f, hPx * 0.86f)
        val fromBack = Offset(wPx * 0.12f, hPx * 0.06f)
        val fromAvatar = Offset(wPx * 0.12f, hPx * 0.09f)
        val fromQuick = Offset(wPx * 0.80f, hPx * 0.62f)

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
                        homeTab = 0
                        go(2, fromVerify, null)
                    }
                }
            )

            2 -> HomeScreen(
                tab = homeTab,
                onTabChange = { homeTab = it },
                onOpenProfile = { switchHomeTab(3, fromAvatar) },
                onLogout = {
                    homeTab = 0
                    Session.logout(context)
                    go(0, fromBack, null)
                },
                vehicleIndex = vehicleIndex,
                onVehicleChange = { vehicleIndex = it },
                onQuickBook = { go(3, fromQuick, null) }
            )

            else -> BookScreen(
                vehicle = VehicleKind.values()[vehicleIndex],
                onBack = { go(2, fromBack, null) }
            )
        }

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
        BackHandler(enabled = page == 2 && homeTab != 0 && !busy) {
            switchHomeTab(0, fromAvatar)
        }
        BackHandler(enabled = page == 3 && !busy) {
            go(2, fromBack, null)
        }
    }
}
