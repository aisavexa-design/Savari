package com.rideapp.rider

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Work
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// ───────────────────────── Colors ─────────────────────────
private val PurpleMain = Color(0xFF7C3AED)
private val PurpleLight = Color(0xFFA78BFA)
private val PurpleSoft = Color(0xFFEDE7FB)
private val PurpleBg = Color(0xFFF6F4FC)
private val HomeDark = Color(0xFF14101A)
private val HomeGray = Color(0xFF6E6880)

private data class VehicleItem(val name: String, val res: Int)
private data class PlaceItem(val title: String, val subtitle: String, val icon: ImageVector)

private val vehicles = listOf(
    VehicleItem("Bike", R.drawable.veh_scooty),
    VehicleItem("Auto", R.drawable.veh_auto),
    VehicleItem("Cab", R.drawable.veh_car)
)

private val recentPlaces = listOf(
    PlaceItem("Home", "Your saved place", Icons.Filled.Home),
    PlaceItem("Office", "Workplace", Icons.Filled.Work),
    PlaceItem("College", "Education Hub", Icons.Filled.School)
)

/** Tab index: 0 = Home, 1 = History, 2 = Wallet, 3 = Profile */
@Composable
fun HomeScreen(onLogout: () -> Unit) {
    val context = LocalContext.current
    val name = Session.name(context).ifBlank { "Guest" }
    val phone = Session.phone(context)
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var locationOn by remember { mutableStateOf(Perms.locationGranted(context)) }
    var locationText by remember { mutableStateOf("Locating...") }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        locationOn = Perms.locationGranted(context)
    }

    // Pehli baar Home khulne par saari permissions ek saath maango (transition khatam hone ke baad)
    LaunchedEffect(Unit) {
        if (!Session.permissionsAsked(context) && !Perms.allGranted(context)) {
            delay(1400)
            Session.markPermissionsAsked(context)
            permLauncher.launch(Perms.required())
        }
    }

    // Location permission mile to current city nikalo
    LaunchedEffect(locationOn) {
        if (locationOn) {
            locationText = "Locating..."
            locationText = currentCityName(context) ?: "Location unavailable"
        } else {
            locationText = "Location permission off"
        }
    }

    ProvideTextStyle(TextStyle(fontFamily = AppFont)) {
        Box(Modifier.fillMaxSize().background(PurpleBg)) {
            when (tab) {
                0 -> HomeContent(
                    name = name,
                    locationText = locationText,
                    onLocationTap = { permLauncher.launch(Perms.required()) }
                )

                1 -> InfoTab("History", "Aapki rides yahan dikhengi")
                2 -> InfoTab("Wallet", "Wallet jald aayega")
                else -> ProfileTab(
                    name = name,
                    phone = phone,
                    onAskPermissions = { permLauncher.launch(Perms.required()) },
                    onLogout = onLogout
                )
            }

            BottomNav(
                current = tab,
                onSelect = { tab = it },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

// ───────────────────────── Home content ─────────────────────────
@Composable
private fun HomeContent(name: String, locationText: String, onLocationTap: () -> Unit) {
    val context = LocalContext.current
    var vehicle by rememberSaveable { mutableIntStateOf(0) }

    val e1 = rememberHomeEnter(100)
    val e2 = rememberHomeEnter(250)
    val e3 = rememberHomeEnter(400)
    val e4 = rememberHomeEnter(550)
    val e5 = rememberHomeEnter(700)

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp)
    ) {
        // Header: avatar + naam + current location, aur bell
        Row(
            Modifier
                .fillMaxWidth()
                .riseIn(e1, 12f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(name, 56.dp)
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text("Hi, $name", fontSize = 13.sp, color = HomeGray)
                Row(
                    Modifier
                        .padding(top = 2.dp)
                        .tapNoRipple(onLocationTap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Place, null, tint = PurpleMain, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        locationText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HomeDark
                    )
                    Icon(Icons.Filled.KeyboardArrowDown, null, tint = HomeDark, modifier = Modifier.size(20.dp))
                }
            }
            BellButton()
        }

        // Hero card: "Where are you going?" + search + pin illustration
        Box(
            Modifier
                .padding(top = 20.dp)
                .fillMaxWidth()
                .riseIn(e2, 20f)
                .height(230.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFF1ECFD), Color(0xFFDCCFFA))))
        ) {
            RoadPin(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
                    .size(160.dp)
            )
            Column(
                Modifier
                    .padding(22.dp)
                    .fillMaxWidth(0.66f)
            ) {
                Text(
                    text = buildAnnotatedString {
                        append("Where are\nyou ")
                        withStyle(SpanStyle(color = PurpleMain)) { append("going") }
                        append("?")
                    },
                    fontSize = 26.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = HomeDark
                )
                Spacer(Modifier.height(18.dp))
                SearchBar(onTap = { context.say("Search jald aayega") })
            }
        }

        // Vehicle selection: Bike / Auto / Cab
        Row(
            Modifier
                .padding(top = 20.dp)
                .fillMaxWidth()
                .riseIn(e3, 20f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            vehicles.forEachIndexed { index, v ->
                VehicleCard(
                    v = v,
                    selected = vehicle == index,
                    modifier = Modifier.weight(1f),
                    onClick = { vehicle = index }
                )
            }
        }

        // Offer banner
        Row(
            Modifier
                .padding(top = 20.dp)
                .fillMaxWidth()
                .riseIn(e4, 20f)
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFFEFE9FD), Color(0xFFE2D6FB))))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.CardGiftcard,
                null,
                tint = PurpleMain,
                modifier = Modifier.size(54.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = buildAnnotatedString {
                        append("Get ")
                        withStyle(SpanStyle(color = PurpleMain)) { append("50%") }
                        append(" OFF")
                    },
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = HomeDark
                )
                Text("On your next 3 rides", fontSize = 13.sp, color = HomeGray)
            }
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White)
                    .tapNoRipple { context.say("Offers jald aayenge") }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("View Offers", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = HomeDark)
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    null,
                    tint = HomeDark,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Recent places
        Row(
            Modifier
                .padding(top = 26.dp)
                .fillMaxWidth()
                .riseIn(e5, 16f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Recent Places", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = HomeDark)
            Row(
                Modifier.tapNoRipple { context.say("Sab places jald aayenge") },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("See all", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = PurpleMain)
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    null,
                    tint = PurpleMain,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        recentPlaces.forEach { p ->
            PlaceRow(
                p = p,
                modifier = Modifier
                    .padding(top = 12.dp)
                    .riseIn(e5, 16f),
                onClick = { context.say("${p.title} jald set hoga") }
            )
        }
    }
}

// ───────────────────────── Small pieces ─────────────────────────
@Composable
private fun SearchBar(onTap: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White)
            .tapNoRipple(onTap)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Search, null, tint = HomeGray, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text("Search destination...", fontSize = 15.sp, color = HomeGray)
    }
}

@Composable
private fun VehicleCard(v: VehicleItem, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
        label = "vehScale"
    )
    val border by animateColorAsState(
        targetValue = if (selected) PurpleMain else Color.Transparent,
        animationSpec = tween(250),
        label = "vehBorder"
    )
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                if (selected) 10.dp else 2.dp,
                RoundedCornerShape(26.dp),
                ambientColor = PurpleMain.copy(alpha = 0.25f),
                spotColor = PurpleMain.copy(alpha = 0.25f)
            )
            .clip(RoundedCornerShape(26.dp))
            .background(Color.White)
            .border(2.dp, border, RoundedCornerShape(26.dp))
            .tapNoRipple(onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp)
    ) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(v.res),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(v.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = HomeDark)
        }
        if (selected) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(PurpleMain),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun PlaceRow(p: PlaceItem, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
            .tapNoRipple(onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(PurpleSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(p.icon, null, tint = PurpleMain, modifier = Modifier.size(24.dp))
        }
        Column(
            Modifier
                .weight(1f)
                .padding(start = 14.dp)
        ) {
            Text(p.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = HomeDark)
            Text(p.subtitle, fontSize = 14.sp, color = HomeGray)
        }
        Icon(Icons.Filled.MoreHoriz, null, tint = HomeDark, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun Avatar(name: String, size: Dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(PurpleMain, PurpleLight))),
        contentAlignment = Alignment.Center
    ) {
        Text(
            name.take(1).uppercase(),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@Composable
private fun BellButton() {
    Box(
        Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .tapNoRipple { },
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.Notifications, null, tint = HomeDark, modifier = Modifier.size(24.dp))
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 12.dp, end = 13.dp)
                .size(9.dp)
                .clip(CircleShape)
                .background(PurpleMain)
        )
    }
}

/** Pin + road ka illustration, halka float karta hai */
@Composable
private fun RoadPin(modifier: Modifier) {
    val floatY by rememberInfiniteTransition(label = "pinFloat").animateFloat(
        initialValue = 0f,
        targetValue = -10f,
        animationSpec = infiniteRepeatable(
            tween(1600, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "pinY"
    )
    Canvas(modifier.graphicsLayer { translationY = floatY.dp.toPx() }) {
        val w = size.width
        val h = size.height

        // road
        val road = Path().apply {
            moveTo(0f, h * 0.92f)
            cubicTo(w * 0.35f, h * 0.7f, w * 0.55f, h * 1.0f, w, h * 0.78f)
        }
        drawPath(road, Color.White, style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round))

        // glow ellipse
        drawOval(
            PurpleLight.copy(alpha = 0.35f),
            topLeft = Offset(w * 0.22f, h * 0.84f),
            size = Size(w * 0.56f, h * 0.12f)
        )

        // pin
        val r = w * 0.27f
        val cx = w * 0.5f
        val cy = h * 0.33f
        val tip = Path().apply {
            moveTo(cx - r * 0.95f, cy + r * 0.25f)
            lineTo(cx, h * 0.8f)
            lineTo(cx + r * 0.95f, cy + r * 0.25f)
            close()
        }
        drawPath(tip, PurpleMain)
        drawCircle(PurpleMain, r, Offset(cx, cy))
        drawCircle(Color.White, r * 0.42f, Offset(cx, cy))
    }
}

@Composable
private fun BottomNav(current: Int, onSelect: (Int) -> Unit, modifier: Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 16.dp)
            .shadow(
                16.dp,
                RoundedCornerShape(32.dp),
                ambientColor = PurpleMain.copy(alpha = 0.2f),
                spotColor = PurpleMain.copy(alpha = 0.2f)
            )
            .clip(RoundedCornerShape(32.dp))
            .background(Color.White)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        NavItem(Icons.Filled.Home, "Home", current == 0) { onSelect(0) }
        NavItem(Icons.Filled.History, "History", current == 1) { onSelect(1) }
        NavItem(Icons.Filled.AccountBalanceWallet, "Wallet", current == 2) { onSelect(2) }
        NavItem(Icons.Filled.Person, "Profile", current == 3) { onSelect(3) }
    }
}

@Composable
private fun RowScope.NavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val color by animateColorAsState(
        targetValue = if (selected) PurpleMain else HomeGray,
        animationSpec = tween(250),
        label = "navColor"
    )
    val lineW by animateFloatAsState(
        targetValue = if (selected) 36f else 0f,
        animationSpec = tween(300),
        label = "navLine"
    )
    Column(
        Modifier
            .weight(1f)
            .tapNoRipple(onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(26.dp))
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = color
        )
        Box(
            Modifier
                .padding(top = 4.dp)
                .height(3.dp)
                .width(lineW.dp)
                .clip(RoundedCornerShape(50))
                .background(PurpleMain)
        )
    }
}

@Composable
private fun InfoTab(title: String, text: String) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(bottom = 120.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = HomeDark)
        Spacer(Modifier.height(8.dp))
        Text(text, fontSize = 15.sp, color = HomeGray)
    }
}

@Composable
private fun ProfileTab(name: String, phone: String, onAskPermissions: () -> Unit, onLogout: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 120.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Avatar(name, 90.dp)
        Spacer(Modifier.height(12.dp))
        Text(name, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = HomeDark)
        Text(
            if (phone.isBlank()) "Guest user" else "+91 $phone",
            fontSize = 15.sp,
            color = HomeGray
        )
        Spacer(Modifier.height(30.dp))
        ActionRow("Permissions dobara dein", Icons.Filled.Phone, onAskPermissions)
        Spacer(Modifier.height(12.dp))
        ActionRow("Logout", Icons.Filled.ExitToApp, onLogout)
    }
}

@Composable
private fun ActionRow(text: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .tapNoRipple(onClick)
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = PurpleMain, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = HomeDark,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = HomeGray, modifier = Modifier.size(20.dp))
    }
}

// ───────────────────────── Helpers ─────────────────────────
@Composable
private fun rememberHomeEnter(delayMs: Int): Animatable<Float, AnimationVector1D> {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        p.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
    }
    return p
}

/** Neeche se halka upar aakar fade-in. */
private fun Modifier.riseIn(p: Animatable<Float, AnimationVector1D>, lift: Float): Modifier =
    graphicsLayer {
        alpha = p.value
        translationY = (1f - p.value) * lift.dp.toPx()
    }

@Composable
private fun Modifier.tapNoRipple(onClick: () -> Unit): Modifier =
    clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick
    )

private fun Context.say(msg: String) {
    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
