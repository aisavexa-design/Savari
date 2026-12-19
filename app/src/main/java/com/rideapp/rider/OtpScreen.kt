package com.rideapp.rider

import android.os.Build
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val OTP_LENGTH = 6
private const val RESEND_SECONDS = 57   // design mein 00:57 tha

private val OtpPink = Color(0xFFEC3B93)
private val OtpPinkLight = Color(0xFFF76DB3)
private val OtpPinkSoft = Color(0xFFFBD3E8)
private val OtpDark = Color(0xFF14101A)
private val OtpGray = Color(0xFF6A5A66)

private fun newDemoCode(): String = (100000..999999).random().toString()

private fun formatPhone(p: String): String =
    if (p.length > 5) p.take(5) + " " + p.drop(5) else p

private fun formatTime(s: Int): String = "00:" + s.toString().padStart(2, '0')

// ───────────────────────── Enter animation helpers ─────────────────────────
@Composable
private fun rememberEnter(delayMs: Int, durationMs: Int = 800): Animatable<Float, AnimationVector1D> {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        p.animateTo(1f, tween(durationMs, easing = FastOutSlowInEasing))
    }
    return p
}

/** Blur se clear hokar upar aane wala effect. Android 12+ pe asli blur, neeche fade + slide. */
private fun Modifier.blurEnter(
    p: Animatable<Float, AnimationVector1D>,
    liftDp: Float = 26f
): Modifier = graphicsLayer {
    val v = p.value
    alpha = v
    translationY = (1f - v) * liftDp.dp.toPx()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val r = (1f - v) * 18.dp.toPx()
        renderEffect = if (r > 0.5f) BlurEffect(r, r, TileMode.Decal) else null
    }
}

@Composable
private fun Modifier.plainClick(onClick: () -> Unit): Modifier =
    clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick
    )

// ───────────────────────── Screen ─────────────────────────
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OtpScreen(
    phone: String,
    onBack: () -> Unit,
    onVerified: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    // OTP section (boxes + timer + verify) ko keyboard khulne par screen mein laane ke liye
    val otpSectionRequester = remember { BringIntoViewRequester() }

    var demoCode by remember { mutableStateOf(newDemoCode()) }
    var otp by rememberSaveable { mutableStateOf("") }
    var focused by remember { mutableStateOf(false) }
    var seconds by remember { mutableIntStateOf(RESEND_SECONDS) }
    val shake = remember { Animatable(0f) }

    val e1 = rememberEnter(150)
    val e2 = rememberEnter(300)
    val e3 = rememberEnter(420)
    val e4 = rememberEnter(520)
    val e5 = rememberEnter(650)
    val e6 = rememberEnter(780)
    val e7 = rememberEnter(900)
    val e8 = rememberEnter(1000)
    val e9 = rememberEnter(1100)
    val e10 = rememberEnter(1200)

    // Demo OTP: screen khulne par aur Resend par Toast mein dikhega
    LaunchedEffect(demoCode) {
        Toast.makeText(context, "Demo OTP: $demoCode", Toast.LENGTH_LONG).show()
    }

    // Timer
    LaunchedEffect(seconds) {
        if (seconds > 0) {
            delay(1000)
            seconds -= 1
        }
    }

    // Keyboard automatic nahi khulta. Sirf OTP box par tap karne par khulega.

    fun openOtpKeyboard() {
        runCatching {
            focusRequester.requestFocus()
            keyboard?.show()
        }
        // Keyboard animation ke baad OTP section ko screen mein scroll karo
        scope.launch {
            delay(250)
            otpSectionRequester.bringIntoView()
        }
    }

    fun shakeBoxes() {
        scope.launch {
            shake.snapTo(0f)
            shake.animateTo(
                0f,
                animationSpec = keyframes {
                    durationMillis = 420
                    -14f at 60
                    12f at 140
                    -8f at 220
                    5f at 300
                    0f at 420
                }
            )
        }
    }

    fun verify() {
        when {
            otp.length != OTP_LENGTH -> shakeBoxes()
            otp == demoCode -> {
                keyboard?.hide()
                Toast.makeText(context, "OTP verified", Toast.LENGTH_SHORT).show()
                onVerified()
            }
            else -> {
                Toast.makeText(context, "Galat OTP, dobara try karein", Toast.LENGTH_SHORT).show()
                otp = ""
                shakeBoxes()
            }
        }
    }

    fun resend() {
        if (seconds > 0) return
        demoCode = newDemoCode()
        otp = ""
        seconds = RESEND_SECONDS
    }

    ProvideTextStyle(TextStyle(fontFamily = AppFont)) {
        Box(Modifier.fillMaxSize()) {
            OtpBackground()

            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Back button (left)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, top = 8.dp)
                ) {
                    BackButton(onBack)
                }

                EnvelopeIllustration(
                    Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .padding(top = 6.dp)
                        .blurEnter(e1, 16f)
                )

                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = OtpPink)) { append("OTP ") }
                        withStyle(SpanStyle(color = OtpDark)) { append("Verification") }
                    },
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier
                        .padding(top = 14.dp)
                        .blurEnter(e2)
                )

                Text(
                    "Enter the 6-digit code sent to",
                    fontSize = 15.sp,
                    color = OtpGray,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .blurEnter(e3)
                )

                // Phone pill
                Row(
                    Modifier
                        .padding(top = 14.dp)
                        .blurEnter(e4)
                        .clip(RoundedCornerShape(50))
                        .background(OtpPinkSoft.copy(alpha = 0.55f))
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PhoneGlyph(Modifier.size(width = 14.dp, height = 20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "+91 ${formatPhone(phone)}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = OtpDark
                    )
                    Spacer(Modifier.width(18.dp))
                    EditGlyph(
                        Modifier
                            .size(18.dp)
                            .plainClick { onBack() }
                    )
                }

                // OTP section: boxes + timer + verify. Keyboard khulne par ye screen mein laaya jayega.
                Column(
                    Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(otpSectionRequester),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // OTP boxes (hidden text field se input)
                    BasicTextField(
                        value = otp,
                        onValueChange = { v ->
                            if (v.length <= OTP_LENGTH && v.all { it.isDigit() }) otp = v
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { verify() }),
                        cursorBrush = SolidColor(Color.Transparent),
                        textStyle = TextStyle(color = Color.Transparent, fontSize = 1.sp),
                        modifier = Modifier
                            .padding(top = 26.dp)
                            .focusRequester(focusRequester)
                            .onFocusChanged { focused = it.isFocused }
                            .graphicsLayer { translationX = shake.value.dp.toPx() }
                            .blurEnter(e5, 30f),
                        decorationBox = { inner ->
                            Box {
                                Box(Modifier.size(1.dp)) { inner() }
                                OtpBoxes(
                                    otp = otp,
                                    focused = focused,
                                    onTap = { openOtpKeyboard() }
                                )
                            }
                        }
                    )

                    // Timer + Resend
                    Row(
                        Modifier
                            .padding(top = 18.dp)
                            .blurEnter(e6),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClockGlyph(Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            formatTime(seconds),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = OtpPink
                        )
                        Box(
                            Modifier
                                .padding(horizontal = 14.dp)
                                .size(width = 1.dp, height = 18.dp)
                                .background(OtpPinkSoft)
                        )
                        Text(
                            "Resend OTP",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (seconds == 0) OtpPink else OtpPink.copy(alpha = 0.4f),
                            modifier = Modifier.plainClick { resend() }
                        )
                    }

                    VerifyButton(
                        Modifier
                            .padding(top = 22.dp, start = 24.dp, end = 24.dp)
                            .blurEnter(e7),
                        onClick = { verify() }
                    )
                }

                // Divider
                Row(
                    Modifier
                        .padding(top = 22.dp, start = 40.dp, end = 40.dp)
                        .fillMaxWidth()
                        .blurEnter(e8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f).height(1.dp).background(OtpPinkSoft))
                    Text(
                        "Didn't receive the code?",
                        modifier = Modifier.padding(horizontal = 12.dp),
                        fontSize = 13.sp,
                        color = OtpGray
                    )
                    Box(Modifier.weight(1f).height(1.dp).background(OtpPinkSoft))
                }

                // Try again
                Row(
                    Modifier
                        .padding(top = 12.dp)
                        .blurEnter(e9)
                        .plainClick { resend() },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RefreshGlyph(
                        Modifier.size(20.dp),
                        color = if (seconds == 0) OtpPink else OtpPink.copy(alpha = 0.4f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Try again",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (seconds == 0) OtpPink else OtpPink.copy(alpha = 0.4f)
                    )
                }

                CityFooter(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp)
                        .height(170.dp)
                        .blurEnter(e10, 40f)
                )
            }
        }
    }
}

// ───────────────────────── OTP boxes ─────────────────────────
@Composable
private fun OtpBoxes(otp: String, focused: Boolean, onTap: () -> Unit) {
    val activeIndex = otp.length.coerceAtMost(OTP_LENGTH - 1)
    Row(
        Modifier.plainClick(onTap),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        repeat(OTP_LENGTH) { i ->
            OtpBox(
                char = otp.getOrNull(i)?.toString() ?: "",
                active = focused && i == activeIndex
            )
        }
    }
}

@Composable
private fun OtpBox(char: String, active: Boolean) {
    val scale by animateFloatAsState(
        targetValue = if (char.isNotEmpty()) 1.05f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "otpScale"
    )
    val border by animateColorAsState(
        targetValue = if (active) OtpPink else OtpPinkSoft,
        animationSpec = tween(200),
        label = "otpBorder"
    )
    val blink by rememberInfiniteTransition(label = "cursor").animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse),
        label = "cursorBlink"
    )

    Box(
        Modifier
            .size(width = 48.dp, height = 58.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.85f))
            .border(if (active) 2.dp else 1.5.dp, border, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (char.isNotEmpty()) {
            Text(
                char,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                color = OtpDark
            )
        } else if (active) {
            Box(
                Modifier
                    .size(width = 2.dp, height = 26.dp)
                    .graphicsLayer { alpha = blink }
                    .background(OtpDark)
            )
        }
    }
}

// ───────────────────────── Verify button ─────────────────────────
@Composable
private fun VerifyButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.95f else 1f,
        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "verifyScale"
    )
    val shimmer = rememberInfiniteTransition(label = "verifyShimmer").animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = 3600
                -0.5f at 0 using LinearEasing
                1.5f at 1500 using FastOutSlowInEasing
            }
        ),
        label = "verifyShimmerX"
    )
    val arrowShift = rememberInfiniteTransition(label = "verifyArrow").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "verifyArrowX"
    )

    Box(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                12.dp, RoundedCornerShape(50),
                ambientColor = OtpPink.copy(alpha = 0.4f),
                spotColor = OtpPink.copy(alpha = 0.4f)
            )
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(listOf(OtpPink, OtpPinkLight)))
            .drawWithContent {
                drawContent()
                val x = size.width * shimmer.value
                drawRect(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent),
                        startX = x - size.width * 0.2f,
                        endX = x + size.width * 0.2f
                    )
                )
            }
            .clickable(src, null) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Verify OTP",
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(10.dp))
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { translationX = arrowShift.value * 4.dp.toPx() }
            )
        }
    }
}

// ───────────────────────── Back button ─────────────────────────
@Composable
private fun BackButton(onBack: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.9f else 1f,
        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "backScale"
    )
    Box(
        Modifier
            .size(46.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.7f))
            .clickable(src, null) { onBack() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = null,
            tint = OtpDark,
            modifier = Modifier.size(26.dp)
        )
    }
}

// ───────────────────────── Illustrations (placeholder, baad mein PNG se replace) ─────────────────────────
@Composable
private fun EnvelopeIllustration(modifier: Modifier = Modifier) {
    val float by rememberInfiniteTransition(label = "envelope").animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            tween(2200, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "envelopeY"
    )
    Canvas(modifier.graphicsLayer { translationY = float.dp.toPx() }) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val ew = w * 0.42f
        val eh = ew * 0.66f
        val left = cx - ew / 2f
        val top = cy - eh / 2f + 10.dp.toPx()

        // orbit dashed line
        drawArc(
            color = OtpPinkLight.copy(alpha = 0.6f),
            startAngle = 150f,
            sweepAngle = 200f,
            useCenter = false,
            topLeft = Offset(w * 0.1f, cy - ew * 0.3f),
            size = Size(w * 0.8f, ew * 0.6f),
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            )
        )

        // envelope body
        drawRoundRect(
            color = Color(0xFFFF9ED6),
            topLeft = Offset(left, top),
            size = Size(ew, eh),
            cornerRadius = CornerRadius(12.dp.toPx())
        )
        // envelope flap
        val flap = Path().apply {
            moveTo(left, top)
            lineTo(cx, top + eh * 0.55f)
            lineTo(left + ew, top)
            close()
        }
        drawPath(flap, Color(0xFFFFFFFF))

        // shield
        val s = 26.dp.toPx()
        val sx = cx
        val sy = top + eh * 0.42f
        val shield = Path().apply {
            moveTo(sx, sy - s)
            lineTo(sx + s * 0.9f, sy - s * 0.55f)
            lineTo(sx + s * 0.9f, sy + s * 0.1f)
            quadraticBezierTo(sx + s * 0.8f, sy + s * 0.8f, sx, sy + s * 1.05f)
            quadraticBezierTo(sx - s * 0.8f, sy + s * 0.8f, sx - s * 0.9f, sy + s * 0.1f)
            lineTo(sx - s * 0.9f, sy - s * 0.55f)
            close()
        }
        drawPath(shield, OtpPink)
        // check mark
        drawPath(
            Path().apply {
                moveTo(sx - s * 0.4f, sy)
                lineTo(sx - s * 0.1f, sy + s * 0.35f)
                lineTo(sx + s * 0.45f, sy - s * 0.3f)
            },
            Color.White,
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )

        // paper plane
        val px = w * 0.84f
        val py = h * 0.14f
        val plane = Path().apply {
            moveTo(px, py)
            lineTo(px + 26.dp.toPx(), py - 10.dp.toPx())
            lineTo(px + 6.dp.toPx(), py + 22.dp.toPx())
            lineTo(px - 2.dp.toPx(), py + 6.dp.toPx())
            close()
        }
        drawPath(plane, OtpPink)
    }
}

@Composable
private fun CityFooter(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height

        // road
        drawPath(
            Path().apply {
                moveTo(0f, h * 0.93f)
                quadraticBezierTo(w * 0.5f, h * 0.84f, w, h * 0.95f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            },
            OtpPinkSoft
        )

        // skyline
        val base = h * 0.92f
        val buildings = listOf(
            0.02f to 0.30f, 0.11f to 0.45f, 0.20f to 0.25f, 0.30f to 0.55f,
            0.41f to 0.35f, 0.52f to 0.60f, 0.63f to 0.40f, 0.74f to 0.70f, 0.86f to 0.50f
        )
        buildings.forEach { (x, bh) ->
            drawRoundRect(
                color = OtpPinkLight.copy(alpha = 0.45f),
                topLeft = Offset(w * x, base - h * bh),
                size = Size(w * 0.075f, h * bh),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
        }

        // scooty rider placeholder
        val sx = w * 0.82f
        val sy = h * 0.93f
        drawCircle(OtpDark, 9.dp.toPx(), Offset(sx - 18.dp.toPx(), sy))
        drawCircle(OtpDark, 9.dp.toPx(), Offset(sx + 22.dp.toPx(), sy))
        drawRoundRect(
            color = OtpPink,
            topLeft = Offset(sx - 20.dp.toPx(), sy - 30.dp.toPx()),
            size = Size(44.dp.toPx(), 16.dp.toPx()),
            cornerRadius = CornerRadius(8.dp.toPx())
        )
        drawCircle(OtpDark, 7.dp.toPx(), Offset(sx + 4.dp.toPx(), sy - 40.dp.toPx()))
    }
}

@Composable
private fun OtpBackground() {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(
            Brush.verticalGradient(
                listOf(Color(0xFFFCD9F0), Color(0xFFF6D6F3), Color(0xFFFFEEF8)),
                0f, h
            )
        )
        drawCircle(Color.White.copy(alpha = 0.28f), w * 0.6f, Offset(w * 0.2f, h * 0.12f))
        drawCircle(Color(0xFFE9D0FF).copy(alpha = 0.35f), w * 0.5f, Offset(w * 0.9f, h * 0.35f))
    }
}

@Composable
private fun PhoneGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val sw = 2.dp.toPx()
        drawRoundRect(
            OtpDark,
            topLeft = Offset(sw / 2, sw / 2),
            size = Size(size.width - sw, size.height - sw),
            cornerRadius = CornerRadius(4.dp.toPx()),
            style = Stroke(sw)
        )
        drawLine(
            OtpDark,
            Offset(size.width * 0.34f, size.height - 4.dp.toPx()),
            Offset(size.width * 0.66f, size.height - 4.dp.toPx()),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun EditGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val sw = 2.dp.toPx()
        drawLine(
            OtpPink,
            Offset(size.width * 0.15f, size.height * 0.85f),
            Offset(size.width * 0.8f, size.height * 0.2f),
            strokeWidth = sw * 1.4f,
            cap = StrokeCap.Round
        )
        drawLine(
            OtpPink,
            Offset(size.width * 0.15f, size.height * 0.85f),
            Offset(size.width * 0.35f, size.height * 0.75f),
            strokeWidth = sw * 1.4f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun ClockGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val sw = 2.dp.toPx()
        drawCircle(OtpPink, size.minDimension / 2 - sw, center, style = Stroke(sw))
        drawLine(OtpPink, center, Offset(center.x, center.y - size.height * 0.28f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(OtpPink, center, Offset(center.x + size.width * 0.22f, center.y), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
private fun RefreshGlyph(modifier: Modifier = Modifier, color: Color = OtpPink) {
    Canvas(modifier) {
        val sw = 2.dp.toPx()
        val inset = sw * 2
        drawArc(
            color = color,
            startAngle = -60f,
            sweepAngle = 280f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2, size.height - inset * 2),
            style = Stroke(sw, cap = StrokeCap.Round)
        )
        // arrow head
        val ax = size.width - inset
        val ay = inset + (size.height - inset * 2) * 0.1f
        drawLine(color, Offset(ax, ay), Offset(ax - 6.dp.toPx(), ay + 1.dp.toPx()), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, Offset(ax, ay), Offset(ax - 1.dp.toPx(), ay + 6.dp.toPx()), strokeWidth = sw, cap = StrokeCap.Round)
    }
}
