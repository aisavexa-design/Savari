package com.rideapp.rider

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Violet = Color(0xFF7C3AED)
private val VioletSoft = Color(0xFFEDE7FB)
private val InkDark = Color(0xFF14101A)
private val Muted = Color(0xFF6E6880)
private val Disabled = Color(0xFFCFC8DE)
private val PageBg = Color(0xFFF6F4FC)

private data class RideOption(val name: String, val price: Int, val eta: Int, val seats: Int, val bags: Int)
private data class PayOption(val name: String, val letter: String, val color: Color)

private val payOptions = listOf(
    PayOption("Google Pay", "G", Color(0xFF4285F4)),
    PayOption("PhonePe", "Pe", Color(0xFF5F259F)),
    PayOption("Paytm", "P", Color(0xFF00A6E0)),
    PayOption("Cash", "₹", Color(0xFF22A06B))
)

private fun optionsFor(kind: VehicleKind): List<RideOption> = when (kind) {
    VehicleKind.BIKE -> listOf(
        RideOption("Bike Lite", 39, 2, 1, 1),
        RideOption("Bike Plus", 59, 3, 1, 1)
    )
    VehicleKind.AUTO -> listOf(
        RideOption("Auto", 89, 4, 3, 1),
        RideOption("Auto AC", 109, 5, 3, 1)
    )
    VehicleKind.CAB -> listOf(
        RideOption("Mini", 129, 6, 4, 2),
        RideOption("Prime", 179, 8, 4, 2),
        RideOption("SUV", 229, 10, 6, 3)
    )
}

private fun nounFor(kind: VehicleKind): String = when (kind) {
    VehicleKind.BIKE -> "Bike"
    VehicleKind.AUTO -> "Auto"
    VehicleKind.CAB -> "Cab"
}

private fun titleFor(kind: VehicleKind): String = when (kind) {
    VehicleKind.BIKE -> "Choose a Bike"
    VehicleKind.AUTO -> "Choose an Auto"
    VehicleKind.CAB -> "Choose a Cab"
}

@Composable
fun BookScreen(
    vehicle: VehicleKind,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val options = remember(vehicle) { optionsFor(vehicle) }
    val noun = nounFor(vehicle)

    var optionIndex by rememberSaveable { mutableIntStateOf(0) }
    var payIndex by rememberSaveable { mutableIntStateOf(-1) }
    var showPay by remember { mutableStateOf(false) }
    var city by remember { mutableStateOf<String?>(null) }
    var origin by remember { mutableStateOf(FALLBACK_ORIGIN) }
    var route by remember { mutableStateOf(straightRoute(FALLBACK_ORIGIN, RAILWAY_STATION)) }
    var recenter by remember { mutableIntStateOf(0) }
    var sheetHeightPx by remember { mutableIntStateOf(0) }

    // Real location aur real route (OSRM). Pehle straight line dikhti hai, phir road route aata hai.
    LaunchedEffect(Unit) {
        city = currentCityName(context)
        val real = currentGeoPoint(context)
        val start = real ?: origin
        origin = start
        route = fetchRoute(start, RAILWAY_STATION) ?: straightRoute(start, RAILWAY_STATION)
    }

    val topPad = with(density) { 200.dp.roundToPx() }
    val bottomPad = sheetHeightPx + with(density) { 16.dp.roundToPx() }
    val sheetHeightDp = with(density) { sheetHeightPx.toDp() }

    val opt = options[optionIndex.coerceIn(0, options.lastIndex)]
    val payChosen = payIndex in payOptions.indices
    val fromText = if (city.isNullOrBlank()) "Current Location" else "Current Location, $city"

    ProvideTextStyle(TextStyle(fontFamily = AppFont)) {
        Box(Modifier.fillMaxSize().background(PageBg)) {

            RouteMap(
                origin = origin,
                destination = RAILWAY_STATION,
                path = route.path,
                topPaddingPx = topPad,
                bottomPaddingPx = bottomPad,
                recenterTick = recenter,
                modifier = Modifier.fillMaxSize()
            )

            // Top: back + From/To card, phir time/km pill
            Column(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassIcon(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            null,
                            tint = InkDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    FromToCard(
                        from = fromText,
                        to = "Pune Railway Station, Pune",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    RoutePill("${route.durationMin} min  •  ${"%.1f".format(route.distanceKm)} km")
                }
            }

            // Locate button: sheet ke upar, right side
            GlassIcon(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = sheetHeightDp + 12.dp),
                onClick = { recenter = recenter + 1 }
            ) {
                Icon(Icons.Filled.MyLocation, null, tint = Violet, modifier = Modifier.size(20.dp))
            }

            // Bottom glass sheet
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { sheetHeightPx = it.height }
                    .glass(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp), 0.86f)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 14.dp)
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x33140A2A))
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    titleFor(vehicle),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
                Spacer(Modifier.height(10.dp))

                options.forEachIndexed { i, o ->
                    OptionRow(
                        kind = vehicle,
                        o = o,
                        selected = optionIndex == i,
                        onClick = { optionIndex = i }
                    )
                    if (i != options.lastIndex) Spacer(Modifier.height(8.dp))
                }

                Spacer(Modifier.height(10.dp))
                PaymentRow(payIndex = payIndex, onOpen = { showPay = true })
                Spacer(Modifier.height(10.dp))

                ConfirmButton(
                    text = if (payChosen) "Confirm $noun  •  ₹${opt.price}" else "Select payment method",
                    enabled = payChosen,
                    onClick = {
                        if (payChosen) {
                            Toast.makeText(
                                context,
                                "Demo: ${opt.name} booked • ₹${opt.price} • ${payOptions[payIndex].name}",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            showPay = true
                        }
                    }
                )
            }

            // Payment popup: scrim + glass panel
            AnimatedVisibility(
                visible = showPay,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(160))
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                        .tapNoRipple { showPay = false }
                )
            }
            AnimatedVisibility(
                visible = showPay,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(tween(260)) { it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(160))
            ) {
                PaymentSheet(
                    selected = payIndex,
                    onPick = {
                        payIndex = it
                        showPay = false
                    }
                )
            }
        }
    }
}

// ───────────────────────── Pieces ─────────────────────────

@Composable
private fun FromToCard(from: String, to: String, modifier: Modifier) {
    Column(
        modifier
            .glass(RoundedCornerShape(20.dp), 0.85f)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(Violet))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("From", fontSize = 10.sp, color = Muted)
                Text(
                    from,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0xFFEC3B93)))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("To", fontSize = 10.sp, color = Muted)
                Text(
                    to,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RoutePill(text: String) {
    Row(
        Modifier
            .glass(RoundedCornerShape(50), 0.88f)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Schedule, null, tint = Violet, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkDark)
    }
}

@Composable
private fun OptionRow(kind: VehicleKind, o: RideOption, selected: Boolean, onClick: () -> Unit) {
    val ring by animateColorAsState(
        targetValue = if (selected) Violet else Color.Transparent,
        animationSpec = tween(220),
        label = "optRing"
    )
    Row(
        Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(22.dp), 0.72f)
            .border(2.dp, ring, RoundedCornerShape(22.dp))
            .tapNoRipple(onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        VehicleArt(kind, Modifier.width(66.dp))
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(o.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = InkDark)
            Text("${o.seats} seats  •  ${o.bags} bags", fontSize = 11.sp, color = Muted)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("₹${o.price}", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = InkDark)
            Text("${o.eta} min", fontSize = 11.sp, color = Muted)
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (selected) Violet else Color.Transparent)
                .border(1.5.dp, if (selected) Violet else Disabled, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun PaymentRow(payIndex: Int, onOpen: () -> Unit) {
    val chosen = payOptions.getOrNull(payIndex)
    Row(
        Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(18.dp), 0.78f)
            .tapNoRipple(onOpen)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (chosen != null) {
            PayBadge(chosen)
        } else {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(VioletSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.AccountBalanceWallet, null, tint = Violet, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Payment", fontSize = 11.sp, color = Muted)
            Text(
                chosen?.name ?: "Choose payment method",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (chosen != null) InkDark else Violet
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            null,
            tint = Violet,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun PaymentSheet(selected: Int, onPick: (Int) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), 0.92f)
            .navigationBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 18.dp)
    ) {
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .width(36.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x33140A2A))
        )
        Spacer(Modifier.height(12.dp))
        Text("Payment method", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = InkDark)
        Spacer(Modifier.height(10.dp))
        payOptions.forEachIndexed { i, p ->
            PayRow(p = p, selected = i == selected, onClick = { onPick(i) })
            if (i != payOptions.lastIndex) Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PayRow(p: PayOption, selected: Boolean, onClick: () -> Unit) {
    val fill by animateColorAsState(
        targetValue = if (selected) Violet else Color.Transparent,
        animationSpec = tween(200),
        label = "payFill"
    )
    Row(
        Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(18.dp), 0.72f)
            .tapNoRipple(onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PayBadge(p)
        Spacer(Modifier.width(12.dp))
        Text(
            p.name,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = InkDark,
            modifier = Modifier.weight(1f)
        )
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(fill)
                .border(1.5.dp, if (selected) Violet else Disabled, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun PayBadge(p: PayOption) {
    Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(p.color.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Text(p.letter, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = p.color)
    }
}

@Composable
private fun ConfirmButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (enabled) Violet else Disabled,
        animationSpec = tween(220),
        label = "confirmBg"
    )
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "confirmScale"
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                if (enabled) 10.dp else 0.dp,
                RoundedCornerShape(50),
                ambientColor = Violet.copy(alpha = 0.35f),
                spotColor = Violet.copy(alpha = 0.35f)
            )
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(src, null) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

@Composable
private fun GlassIcon(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .size(44.dp)
            .glass(CircleShape, 0.85f)
            .tapNoRipple(onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/** Glass effect: halki white gradient, soft shadow aur chamakdar border */
private fun Modifier.glass(shape: Shape, alpha: Float = 0.8f): Modifier = this
    .shadow(
        12.dp,
        shape,
        ambientColor = Violet.copy(alpha = 0.12f),
        spotColor = Violet.copy(alpha = 0.12f)
    )
    .clip(shape)
    .background(
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = (alpha + 0.1f).coerceAtMost(1f)),
                Color.White.copy(alpha = alpha)
            )
        )
    )
    .border(1.dp, Color.White.copy(alpha = 0.9f), shape)

@Composable
private fun Modifier.tapNoRipple(onClick: () -> Unit): Modifier =
    clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick
    )
