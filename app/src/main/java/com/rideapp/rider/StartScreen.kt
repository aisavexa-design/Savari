package com.rideapp.rider

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// ───────────────────────── Colors ─────────────────────────
private val PinkMain = Color(0xFFEC3B93)
private val PinkLight = Color(0xFFF76DB3)
private val PinkSoft = Color(0xFFFBD3E8)
private val BgTop = Color(0xFFFFD3EA)
private val BgBottom = Color(0xFFFFF3FA)
private val TextDark = Color(0xFF14101A)
private val TextGray = Color(0xFF6A5A66)
private val CardWhite = Color(0xFFFFFFFF)

// ─────────────── Vehicle tuning (yahan se position/size badlo) ───────────────
private const val SCOOTY_WIDTH = 0.40f   // illustration width ka fraction
private const val AUTO_WIDTH = 0.31f
private const val CAR_WIDTH = 0.30f
private const val SCOOTY_X = 0.05f
private const val AUTO_X = 0.40f
private const val CAR_X = 0.66f
private val SCOOTY_BOTTOM = 8.dp
private val AUTO_BOTTOM = 44.dp
private val CAR_BOTTOM = 60.dp

// ───────────────────────── Helpers ─────────────────────────
@Composable
private fun rememberStagger(
    delayMs: Int,
    spec: AnimationSpec<Float> = tween(650, easing = FastOutSlowInEasing)
): Animatable<Float, AnimationVector1D> {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        anim.animateTo(1f, spec)
    }
    return anim
}

/** Fade + slide-up + thoda scale (card ke andar ke elements ke liye). */
@Composable
private fun Modifier.staggerIn(delayMs: Int): Modifier {
    val p = rememberStagger(delayMs, tween(550, easing = FastOutSlowInEasing))
    return graphicsLayer {
        alpha = p.value
        translationY = (1f - p.value) * 22.dp.toPx()
        val s = 0.94f + 0.06f * p.value
        scaleX = s
        scaleY = s
    }
}

/** Blur se fade-in hone wala content (Android 12+ pe blur, usse neeche sirf fade). */
@Composable
private fun BlurFadeIn(
    delayMs: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val p = rememberStagger(delayMs, tween(1000, easing = FastOutSlowInEasing))
    Box(
        modifier.graphicsLayer {
            alpha = p.value
            translationY = (1f - p.value) * 28.dp.toPx()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val r = (1f - p.value) * 24.dp.toPx()
                renderEffect = if (r > 0.5f) BlurEffect(r, r, TileMode.Decal) else null
            }
        }
    ) { content() }
}

// ───────────────────────── Screen ─────────────────────────
@Composable
fun StartScreen(
    onContinue: (String) -> Unit = {},
    onSkip: () -> Unit = {},
    onSocial: (String) -> Unit = {}
) {
    var phone by rememberSaveable { mutableStateOf("") }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val phoneFocus = remember { FocusRequester() }

    // Keyboard khula hai ya nahi.
    // WindowInsets.ime ek @Composable property hai, isliye ise composable body mein read karte hain.
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    val imeOpen = imeBottom > 0

    // 0f = normal, 1f = keyboard khula (top hissa chhup jayega)
    val kb by animateFloatAsState(
        targetValue = if (imeOpen) 1f else 0f,
        animationSpec = tween(360, easing = FastOutSlowInEasing),
        label = "keyboardProgress"
    )

    // Keyboard band karo aur field ka focus hatao
    fun closeKeyboard() {
        keyboard?.hide()
        focusManager.clearFocus()
    }

    // Mobile Number area tap hone par keyboard kholo
    fun openKeyboard() {
        runCatching {
            phoneFocus.requestFocus()
            keyboard?.show()
        }
    }

    fun submit() {
        closeKeyboard()
        if (phone.length == 10) {
            onContinue(phone)
        } else {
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
    }

    ProvideTextStyle(TextStyle(fontFamily = AppFont)) {
        Box(Modifier.fillMaxSize()) {
            ScreenBackground()

            Column(
                Modifier
                    .fillMaxSize()
                    .imePadding()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top hissa: Skip + heading + illustration.
                // Keyboard khulne par ye fade-out hokar height kho deta hai,
                // taaki card neeche aakar keyboard ke upar aa jaye.
                Column(
                    Modifier
                        .fillMaxWidth()
                        .weight((1f - kb).coerceAtLeast(0.001f))
                        .graphicsLayer { alpha = 1f - kb }
                ) {
                    // Skip
                    if (kb < 1f) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, end = 18.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            SkipButton(onSkip)
                        }
                    }

                    // Heading
                    Column(Modifier.padding(start = 22.dp, top = 14.dp)) {
                        BlurFadeIn(delayMs = 150) {
                            Text("Ride Smart,", style = headingStyle(TextDark))
                        }
                        BlurFadeIn(delayMs = 350) {
                            Text("Travel Easy", style = headingStyle(PinkMain))
                        }
                        BlurFadeIn(delayMs = 600, modifier = Modifier.padding(top = 8.dp)) {
                            Text(
                                "Book a bike, auto or cab\nin just a few taps",
                                style = TextStyle(
                                    fontSize = 17.sp,
                                    lineHeight = 23.sp,
                                    color = TextGray,
                                    fontFamily = AppFont
                                )
                            )
                        }
                    }

                    // Illustration
                    Illustration(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }

                // Login card (keyboard khulne par bhi Google/Apple/Facebook dikhenge)
                LoginCard(
                    phone = phone,
                    onPhoneChange = { v ->
                        phone = v.filter { it.isDigit() }.take(10)
                        // 10 digit ho jaye to keyboard band
                        if (phone.length == 10) closeKeyboard()
                    },
                    shakeX = { shake.value },
                    onContinue = { submit() },
                    onSocial = onSocial,
                    imeOpen = imeOpen,
                    phoneFocus = phoneFocus,
                    onFieldTap = { openKeyboard() }
                )

                Spacer(Modifier.height((46f * (1f - kb)).dp))
            }
        }
    }
}

private fun headingStyle(color: Color) = TextStyle(
    fontSize = 40.sp,
    lineHeight = 44.sp,
    fontWeight = FontWeight.ExtraBold,
    letterSpacing = (-1).sp,
    color = color,
    fontFamily = AppFont
)

// ───────────────────────── Background ─────────────────────────
@Composable
private fun ScreenBackground() {
    val p = rememberStagger(0, tween(1100, easing = FastOutSlowInEasing))
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(BgTop, BgBottom), 0f, h))

        // soft waves
        val a = p.value
        val wave1 = Path().apply {
            moveTo(w * 0.35f, 0f)
            cubicTo(w * 0.15f, h * 0.18f, w * 0.75f, h * 0.22f, w, h * 0.12f)
            lineTo(w, 0f)
            close()
        }
        drawPath(wave1, Color.White.copy(alpha = 0.28f * a))
        val wave2 = Path().apply {
            moveTo(w, h * 0.22f)
            cubicTo(w * 0.7f, h * 0.30f, w * 0.55f, h * 0.18f, w * 0.30f, h * 0.38f)
            cubicTo(w * 0.55f, h * 0.36f, w * 0.85f, h * 0.30f, w, h * 0.40f)
            close()
        }
        drawPath(wave2, Color.White.copy(alpha = 0.22f * a))

        // bottom hills
        val hill = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.955f)
            cubicTo(w * 0.3f, h * 0.915f, w * 0.65f, h * 0.99f, w, h * 0.945f)
            lineTo(w, h)
            close()
        }
        drawPath(hill, Color(0xFFFBC3E0).copy(alpha = 0.55f * a))

        // bottom mini skyline
        val base = h * 0.975f
        val bcol = Color(0xFFF7B3D6).copy(alpha = 0.6f * a)
        val b = listOf(
            0.52f to 0.045f, 0.57f to 0.03f, 0.62f to 0.075f, 0.68f to 0.04f,
            0.74f to 0.05f, 0.80f to 0.028f
        )
        b.forEach { (x, bh) ->
            drawRoundRect(
                bcol,
                Offset(w * x, base - h * bh),
                Size(w * 0.04f, h * bh),
                CornerRadius(4f, 4f)
            )
        }
        drawTree(Offset(w * 0.11f, h * 0.965f), h * 0.04f, a)
        drawTree(Offset(w * 0.93f, h * 0.962f), h * 0.045f, a)
    }
}

private fun DrawScope.drawTree(base: Offset, height: Float, alpha: Float) {
    val c = Color(0xFFF58FC4).copy(alpha = 0.75f * alpha)
    drawRect(c, Offset(base.x - 2f, base.y - height * 0.45f), Size(4f, height * 0.45f))
    drawCircle(c, height * 0.38f, Offset(base.x, base.y - height * 0.65f))
}

// ───────────────────────── Skip ─────────────────────────
@Composable
private fun SkipButton(onSkip: () -> Unit) {
    val p = rememberStagger(300, tween(600, easing = FastOutSlowInEasing))
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.92f else 1f,
        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "skipScale"
    )
    Row(
        Modifier
            .graphicsLayer {
                alpha = p.value
                translationY = (1f - p.value) * -24.dp.toPx()
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.75f))
            .clickable(src, null) { onSkip() }
            .padding(start = 15.dp, end = 9.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Skip", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextDark)
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = TextDark,
            modifier = Modifier.size(18.dp)
        )
    }
}

// ───────────────────────── Illustration ─────────────────────────
@Composable
private fun Illustration(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val pinSizePx = with(density) { 48.dp.toPx() }

        // pin position
        val pinX = wPx * 0.70f
        val pinY = hPx * 0.04f
        val tip = Offset(pinX + pinSizePx / 2f, pinY + pinSizePx * 0.92f)

        // skyline (peeche)
        Skyline(Modifier.fillMaxSize())

        // route curve
        RouteCurve(
            start = Offset(wPx * 0.50f, hPx * 0.62f),
            end = tip,
            modifier = Modifier.fillMaxSize()
        )

        // pin
        PinDrop(
            Modifier.offset { IntOffset(pinX.roundToInt(), pinY.roundToInt()) }
        )

        // ground shadow
        GroundShadow(Modifier.align(Alignment.BottomCenter))

        // Vehicles: car (peeche) → auto → scooty (aage)
        Vehicle(
            res = R.drawable.veh_car,
            width = maxWidth * CAR_WIDTH,
            x = maxWidth * CAR_X,
            bottom = CAR_BOTTOM,
            fromX = 140.dp,
            delayMs = 900,
            bobOffset = 700
        )
        Vehicle(
            res = R.drawable.veh_auto,
            width = maxWidth * AUTO_WIDTH,
            x = maxWidth * AUTO_X,
            bottom = AUTO_BOTTOM,
            fromX = 160.dp,
            delayMs = 700,
            bobOffset = 350
        )
        Vehicle(
            res = R.drawable.veh_scooty,
            width = maxWidth * SCOOTY_WIDTH,
            x = maxWidth * SCOOTY_X,
            bottom = SCOOTY_BOTTOM,
            fromX = (-180).dp,
            delayMs = 500,
            bobOffset = 0
        )
    }
}

@Composable
private fun BoxWithConstraintsScope.Vehicle(
    res: Int,
    width: Dp,
    x: Dp,
    bottom: Dp,
    fromX: Dp,
    delayMs: Int,
    bobOffset: Int
) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        p.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 110f))
    }
    val bob = rememberInfiniteTransition(label = "bob").animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(2400, easing = FastOutSlowInEasing),
            RepeatMode.Reverse,
            initialStartOffset = StartOffset(bobOffset)
        ),
        label = "bobValue"
    )

    // Height illustration area ke andar hi rakhi hai, taaki heading pe na chadhe
    val maxVehicleHeight = (maxHeight - bottom).coerceAtLeast(40.dp)

    Image(
        painter = painterResource(res),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        alignment = Alignment.BottomCenter,
        modifier = Modifier
            .align(Alignment.BottomStart)
            .offset(x = x, y = -bottom)
            .width(width)
            .heightIn(max = maxVehicleHeight)
            .graphicsLayer {
                val v = p.value
                alpha = (v * 2f).coerceIn(0f, 1f)
                translationX = (1f - v) * fromX.toPx()
                translationY = bob.value * 3.dp.toPx() * v.coerceIn(0f, 1f)
                val s = 0.82f + 0.18f * v
                scaleX = s
                scaleY = s
            }
    )
}

@Composable
private fun GroundShadow(modifier: Modifier = Modifier) {
    val p = rememberStagger(600, tween(900))
    Canvas(
        modifier
            .fillMaxWidth()
            .height(60.dp)
    ) {
        drawOval(
            Brush.radialGradient(
                listOf(Color(0xFFF4A6CF).copy(alpha = 0.45f * p.value), Color.Transparent),
                center = Offset(size.width / 2, size.height * 0.45f),
                radius = size.width * 0.5f
            ),
            topLeft = Offset(0f, size.height * 0.15f),
            size = Size(size.width, size.height * 0.7f)
        )
    }
}

@Composable
private fun Skyline(modifier: Modifier = Modifier) {
    val p = rememberStagger(450, tween(1100, easing = FastOutSlowInEasing))
    Canvas(
        modifier.graphicsLayer {
            alpha = p.value
            translationY = (1f - p.value) * 40.dp.toPx()
        }
    ) {
        val w = size.width
        val h = size.height
        val base = h * 0.80f
        val col = Brush.verticalGradient(
            listOf(Color(0xFFF6A9D0).copy(alpha = 0.75f), Color(0xFFFCD9EB).copy(alpha = 0.15f)),
            startY = h * 0.3f, endY = base
        )
        // (x, width, height) — sab illustration ke fraction mein
        val bl = listOf(
            Triple(0.00f, 0.07f, 0.20f), Triple(0.07f, 0.06f, 0.30f),
            Triple(0.13f, 0.05f, 0.22f), Triple(0.62f, 0.06f, 0.24f),
            Triple(0.68f, 0.07f, 0.34f), Triple(0.76f, 0.06f, 0.27f),
            Triple(0.82f, 0.09f, 0.52f), Triple(0.91f, 0.09f, 0.36f)
        )
        bl.forEach { (x, bw, bh) ->
            drawRoundRect(
                col,
                Offset(w * x, base - h * bh),
                Size(w * bw, h * bh),
                CornerRadius(6f, 6f)
            )
        }
    }
}

@Composable
private fun RouteCurve(start: Offset, end: Offset, modifier: Modifier = Modifier) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(1000)
        p.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
    }
    Canvas(modifier) {
        val path = Path().apply {
            moveTo(start.x, start.y)
            cubicTo(
                start.x + (end.x - start.x) * 0.1f, start.y - (start.y - end.y) * 0.65f,
                end.x - (end.x - start.x) * 0.55f, end.y + (start.y - end.y) * 0.55f,
                end.x, end.y
            )
        }
        val seg = Path()
        val pm = PathMeasure()
        pm.setPath(path, false)
        pm.getSegment(0f, pm.length * p.value, seg, true)
        drawPath(
            seg,
            Color(0xFFF08CC0),
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun PinDrop(modifier: Modifier = Modifier) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(1500)
        p.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 220f))
    }
    val bob = rememberInfiniteTransition(label = "pin").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1300, easing = FastOutSlowInEasing),
            RepeatMode.Reverse,
            initialStartOffset = StartOffset(2600)
        ),
        label = "pinBob"
    )
    Image(
        painter = painterResource(R.drawable.ic_pin),
        contentDescription = null,
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                alpha = p.value.coerceIn(0f, 1f)
                translationY = (1f - p.value) * -90.dp.toPx() - bob.value * 4.dp.toPx()
                transformOrigin = TransformOrigin(0.5f, 1f)
                val s = 0.6f + 0.4f * p.value
                scaleX = s
                scaleY = s
            }
    )
}

// ───────────────────────── Login Card ─────────────────────────
@Composable
private fun LoginCard(
    phone: String,
    onPhoneChange: (String) -> Unit,
    shakeX: () -> Float,
    onContinue: () -> Unit,
    onSocial: (String) -> Unit,
    imeOpen: Boolean,
    phoneFocus: FocusRequester,
    onFieldTap: () -> Unit
) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(700)
        p.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 130f))
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .graphicsLayer {
                alpha = p.value.coerceIn(0f, 1f)
                translationY = (1f - p.value) * 360.dp.toPx()
            }
            .shadow(
                16.dp, RoundedCornerShape(32.dp),
                ambientColor = PinkMain.copy(alpha = 0.25f),
                spotColor = PinkMain.copy(alpha = 0.25f)
            )
            .clip(RoundedCornerShape(32.dp))
            .background(CardWhite.copy(alpha = 0.92f))
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        // Mobile number row
        Row(
            Modifier
                .fillMaxWidth()
                .staggerIn(1000)
                .graphicsLayer { translationX = shakeX().dp.toPx() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.dp, PinkSoft, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                PhoneGlyph(Modifier.size(width = 15.dp, height = 20.dp))
            }

            // Poora label + input area tappable hai, tap par keyboard khulega
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onFieldTap() }
            ) {
                Text("Mobile Number", fontSize = 13.sp, color = TextGray)
                BasicTextField(
                    value = phone,
                    onValueChange = onPhoneChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextDark,
                        letterSpacing = 0.8.sp,
                        fontFamily = AppFont
                    ),
                    cursorBrush = SolidColor(TextDark),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onContinue() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 3.dp)
                        .height(28.dp)
                        .focusRequester(phoneFocus)
                )
            }

            Row(
                Modifier
                    .height(42.dp)
                    .clip(RoundedCornerShape(50))
                    .border(1.dp, PinkSoft, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("+91", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = TextDark)
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = TextDark,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        ContinueButton(Modifier.staggerIn(1150), onContinue)

        Spacer(Modifier.height(14.dp))

        // OR divider
        Row(
            Modifier
                .fillMaxWidth()
                .staggerIn(1300),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(PinkSoft)
            )
            Text(
                "OR",
                modifier = Modifier.padding(horizontal = 14.dp),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextGray
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(PinkSoft)
            )
        }

        Spacer(Modifier.height(14.dp))

        // Social buttons (keyboard ke saath bhi hamesha visible)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            SocialButton(R.drawable.ic_google, 1400) { onSocial("google") }
            Spacer(Modifier.width(16.dp))
            SocialButton(R.drawable.ic_apple, 1500) { onSocial("apple") }
            Spacer(Modifier.width(16.dp))
            SocialButton(R.drawable.ic_facebook, 1600) { onSocial("facebook") }
        }

        // Terms: keyboard khulne par fade-out hokar chhup jayega
        AnimatedVisibility(
            visible = !imeOpen,
            enter = fadeIn(tween(260)) + expandVertically(tween(260)),
            exit = fadeOut(tween(200)) + shrinkVertically(tween(260))
        ) {
            Column {
                Spacer(Modifier.height(14.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .staggerIn(1700),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("By continuing, you agree to our", fontSize = 12.sp, color = TextGray)
                    Row {
                        Text("Terms of Service", fontSize = 12.sp, color = PinkMain)
                        Text(" & ", fontSize = 12.sp, color = TextGray)
                        Text("Privacy Policy", fontSize = 12.sp, color = PinkMain)
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val sw = 2.dp.toPx()
        drawRoundRect(
            TextDark,
            topLeft = Offset(sw / 2, sw / 2),
            size = Size(size.width - sw, size.height - sw),
            cornerRadius = CornerRadius(4.dp.toPx()),
            style = Stroke(sw)
        )
        drawLine(
            TextDark,
            Offset(size.width * 0.34f, size.height - 4.dp.toPx()),
            Offset(size.width * 0.66f, size.height - 4.dp.toPx()),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun ContinueButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.95f else 1f,
        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "btnScale"
    )
    val shimmer = rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = 3600
                -0.5f at 0 using LinearEasing
                1.5f at 1500 using FastOutSlowInEasing
            }
        ),
        label = "shimmerX"
    )
    val arrowShift = rememberInfiniteTransition(label = "arrow").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(900, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "arrowX"
    )

    Box(
        modifier
            .fillMaxWidth()
            .height(54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                12.dp, RoundedCornerShape(50),
                ambientColor = PinkMain.copy(alpha = 0.4f),
                spotColor = PinkMain.copy(alpha = 0.4f)
            )
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(listOf(PinkMain, PinkLight)))
            .drawWithContent {
                drawContent()
                val x = size.width * shimmer.value
                drawRect(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.35f),
                            Color.Transparent
                        ),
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
                "Continue",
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

@Composable
private fun SocialButton(res: Int, delayMs: Int, onClick: () -> Unit) {
    val p = rememberStagger(delayMs, spring(0.55f, 320f))
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val press by animateFloatAsState(
        if (pressed) 0.88f else 1f,
        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "socialScale"
    )
    Box(
        Modifier
            .graphicsLayer {
                val s = p.value.coerceAtLeast(0f) * press
                scaleX = s
                scaleY = s
                alpha = p.value.coerceIn(0f, 1f)
            }
            .shadow(
                8.dp, RoundedCornerShape(22.dp),
                ambientColor = PinkMain.copy(alpha = 0.2f),
                spotColor = PinkMain.copy(alpha = 0.2f)
            )
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .clickable(src, null) { onClick() }
            .size(width = 68.dp, height = 54.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painterResource(res),
            contentDescription = null,
            modifier = Modifier.size(26.dp)
        )
    }
}
