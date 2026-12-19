package com.rideapp.rider

import android.content.Context
import android.os.Build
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// ───────────────────────── Colors (ek hi jagah, const jaisa) ─────────────────────────
private val PurpleMain = Color(0xFF7C3AED)
private val PurpleLight = Color(0xFFA78BFA)
private val PurpleSoft = Color(0xFFEDE7FB)
private val PurpleBg = Color(0xFFF6F4FC)
private val HomeDark = Color(0xFF14101A)
private val HomeGray = Color(0xFF6E6880)
private val HeroTop = Color(0xFFF1ECFD)
private val HeroBottom = Color(0xFFDCCFFA)
private val BannerStart = Color(0xFFEFE9FD)
private val BannerEnd = Color(0xFFE2D6FB)

/** Scroll ke upar/neeche wala blur-fade ki zone */
private val EdgeZone = 56.dp

/** Edge par maximum blur (dp). Kam rakha hai taaki GPU par bojh na pade. */
private val MaxEdgeBlur = 6.dp

private data class VehicleItem(val name: String, val kind: VehicleKind)
private data class PlaceItem(val title: String, val subtitle: String, val icon: ImageVector)

private val vehicles = listOf(
    VehicleItem("Bike", VehicleKind.BIKE),
    VehicleItem("Auto", VehicleKind.AUTO),
    VehicleItem("Cab", VehicleKind.CAB)
)

private val recentPlaces = listOf(
    PlaceItem("Home", "Your saved place", Icons.Filled.Home),
    PlaceItem("Office", "Workplace", Icons.Filled.Work),
    PlaceItem("College", "Education Hub", Icons.Filled.School)
)

/** Tab index: 0 = Home, 1 = History, 2 = Wallet, 3 = Profile (state RideRoot mein hai) */
@Composable
fun HomeScreen(
    tab: Int,
    onTabChange: (Int) -> Unit,
    onOpenProfile: () -> Unit,
    onLogout: () -> Unit,
    vehicleIndex: Int,
    onVehicleChange: (Int) -> Unit,
    onQuickBook: () -> Unit
) {
    val context = LocalContext.current
    val name = Session.name(context).ifBlank { "Guest" }
    val phone = Session.phone(context)
    var locationOn by remember { mutableStateOf(Perms.locationGranted(context)) }
    var locationText by remember { mutableStateOf("Locating...") }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        locationOn = Perms.locationGranted(context)
    }

    LaunchedEffect(Unit) {
        if (!Session.permissionsAsked(context) && !Perms.allGranted(context)) {
            delay(1400)
            Session.markPermissionsAsked(context)
            permLauncher.launch(Perms.required())
        }
    }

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
                    locationText = locationText,
                    onLocationTap = { permLauncher.launch(Perms.required()) },
                    onAvatarTap = onOpenProfile,
                    name = name,
                    vehicleIndex = vehicleIndex,
                    onVehicleChange = onVehicleChange,
                    onQuickBook = onQuickBook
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
                onSelect = onTabChange,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

// ───────────────────────── Home content ─────────────────────────
@Composable
private fun HomeContent(
    locationText: String,
    onLocationTap: () -> Unit,
    onAvatarTap: () -> Unit,
    name: String,
    vehicleIndex: Int,
    onVehicleChange: (Int) -> Unit,
    onQuickBook: () -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val zonePx = with(LocalDensity.current) { EdgeZone.toPx() }
    val blurPx = with(LocalDensity.current) { MaxEdgeBlur.toPx() }

    val e1 = rememberHomeEnter(100)
    val e2 = rememberHomeEnter(250)
    val e3 = rememberHomeEnter(400)
    val e4 = rememberHomeEnter(550)
    val e5 = rememberHomeEnter(700)

    val fx = EdgeFx(listState, zonePx, blurPx)

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = EdgeZone, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Box(Modifier.fillMaxWidth().edgeFx(fx, 0)) {
                    Header(
                        name = name,
                        locationText = locationText,
                        onLocationTap = onLocationTap,
                        onAvatarTap = onAvatarTap,
                        enter = e1
                    )
                }
            }

            item(key = "hero") {
                Box(Modifier.fillMaxWidth().edgeFx(fx, 1)) {
                    HeroCard(enter = e2, onSearch = { context.say("Search jald aayega") })
                }
            }

            item(key = "vehicles") {
                Box(Modifier.fillMaxWidth().edgeFx(fx, 2)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .riseIn(e3, 18f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        vehicles.forEachIndexed { index, v ->
                            VehicleCard(
                                v = v,
                                selected = vehicleIndex == index,
                                modifier = Modifier.weight(1f),
                                onClick = { onVehicleChange(index) }
                            )
                        }
                    }
                }
            }

            item(key = "banner") {
                Box(Modifier.fillMaxWidth().edgeFx(fx, 3)) {
                    OfferBanner(enter = e4, onQuickBook = onQuickBook)
                }
            }

            item(key = "recentTitle") {
                Box(Modifier.fillMaxWidth().edgeFx(fx, 4)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .riseIn(e5, 14f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Places", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = HomeDark)
                        Row(
                            Modifier.tapNoRipple { context.say("Sab places jald aayenge") },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("See all", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = PurpleMain)
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                null,
                                tint = PurpleMain,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            recentPlaces.forEachIndexed { i, p ->
                item(key = "place_$i") {
                    Box(Modifier.fillMaxWidth().edgeFx(fx, 5 + i)) {
                        PlaceRow(
                            p = p,
                            modifier = Modifier.riseIn(e5, 14f),
                            onClick = { context.say("${p.title} jald set hoga") }
                        )
                    }
                }
            }
        }
    }
}

// ───────────────────────── Edge blur-fade (optimized) ─────────────────────────
/**
 * Scroll state ka ek hi snapshot har frame par ek baar padhte hain.
 * Har item sirf apni draw phase mein ye values use karta hai.
 */
private class EdgeFx(val state: LazyListState, val zonePx: Float, val blurPx: Float)

/**
 * Item viewport ke top/bottom edge par aata hai to alpha kam hota hai, scale thoda chhota hota hai,
 * aur sirf edge ke bahut paas blur lagta hai (beech ke items par blur shaft nahi hota).
 */
private fun Modifier.edgeFx(fx: EdgeFx, index: Int): Modifier =
    graphicsLayer {
        val info = fx.state.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.index == index }
        if (item == null) {
            alpha = 0f
            return@graphicsLayer
        }
        val viewTop = info.viewportStartOffset.toFloat()
        val viewBottom = info.viewportEndOffset.toFloat()
        val itemTop = item.offset.toFloat()
        val itemBottom = itemTop + item.size

        val topT = ((viewTop + fx.zonePx - itemTop) / fx.zonePx).coerceIn(0f, 1f)
        val bottomT = ((itemBottom - (viewBottom - fx.zonePx)) / fx.zonePx).coerceIn(0f, 1f)
        val t = maxOf(topT, bottomT)

        alpha = 1f - 0.55f * t
        val s = 1f - 0.04f * t
        scaleX = s
        scaleY = s
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && t > 0.02f) {
            val r = t * fx.blurPx
            renderEffect = BlurEffect(r, r, TileMode.Decal)
        }
    }

// ───────────────────────── Sections ─────────────────────────
@Composable
private fun Header(
    name: String,
    locationText: String,
    onLocationTap: () -> Unit,
    onAvatarTap: () -> Unit,
    enter: Animatable<Float, AnimationVector1D>
) {
    Row(
        Modifier
            .fillMaxWidth()
            .riseIn(enter, 10f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(name, 44.dp, Modifier.tapNoRipple(onAvatarTap))
        Column(
            Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            Text("Hi, $name", fontSize = 12.sp, color = HomeGray)
            Row(
                Modifier
                    .padding(top = 2.dp)
                    .tapNoRipple(onLocationTap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Place, null, tint = PurpleMain, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    locationText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HomeDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(Icons.Filled.KeyboardArrowDown, null, tint = HomeDark, modifier = Modifier.size(18.dp))
            }
        }
        BellButton()
    }
}

@Composable
private fun HeroCard(enter: Animatable<Float, AnimationVector1D>, onSearch: () -> Unit) {
    val heroBrush = remember { Brush.linearGradient(listOf(HeroTop, HeroBottom)) }
    Box(
        Modifier
            .fillMaxWidth()
            .riseIn(enter, 16f)
            .height(170.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(heroBrush)
    ) {
        RoadPin(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 4.dp, end = 6.dp)
                .size(104.dp)
        )
        Column(
            Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = heroTitle,
                fontSize = 22.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = HomeDark
            )
            SearchBar(onTap = onSearch)
        }
    }
}

private val heroTitle = buildAnnotatedString {
    append("Where are\nyou ")
    withStyle(SpanStyle(color = PurpleMain)) { append("going") }
    append("?")
}

@Composable
private fun OfferBanner(enter: Animatable<Float, AnimationVector1D>, onQuickBook: () -> Unit) {
    val bannerBrush = remember { Brush.horizontalGradient(listOf(BannerStart, BannerEnd)) }
    Row(
        Modifier
            .fillMaxWidth()
            .riseIn(enter, 16f)
            .clip(RoundedCornerShape(22.dp))
            .background(bannerBrush)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.CardGiftcard, null, tint = PurpleMain, modifier = Modifier.size(38.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = offerTitle,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = HomeDark,
                maxLines = 1
            )
            Text("On your next 3 rides", fontSize = 12.sp, color = HomeGray, maxLines = 1)
        }
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(PurpleMain)
                .tapNoRipple(onQuickBook)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Quick Book", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private val offerTitle = buildAnnotatedString {
    append("Get ")
    withStyle(SpanStyle(color = PurpleMain)) { append("50%") }
    append(" OFF")
}

// ───────────────────────── Small pieces ─────────────────────────
@Composable
private fun SearchBar(onTap: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White)
            .tapNoRipple(onTap)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Search, null, tint = HomeGray, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Search destination...", fontSize = 13.sp, color = HomeGray, maxLines = 1)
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
                if (selected) 4.dp else 0.dp,
                RoundedCornerShape(22.dp),
                ambientColor = PurpleMain.copy(alpha = 0.2f),
                spotColor = PurpleMain.copy(alpha = 0.2f)
            )
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .border(2.dp, border, RoundedCornerShape(22.dp))
            .tapNoRipple(onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp)
    ) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            VehicleArt(v.kind, Modifier.fillMaxWidth(0.92f))
            Spacer(Modifier.height(6.dp))
            Text(v.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = HomeDark)
        }
        if (selected) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(PurpleMain),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
private fun PlaceRow(p: PlaceItem, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .tapNoRipple(onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(PurpleSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(p.icon, null, tint = PurpleMain, modifier = Modifier.size(20.dp))
        }
        Column(
            Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            Text(p.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = HomeDark)
            Text(p.subtitle, fontSize = 12.sp, color = HomeGray)
        }
        Icon(Icons.Filled.MoreHoriz, null, tint = HomeDark, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun Avatar(name: String, size: Dp, modifier: Modifier = Modifier) {
    val avatarBrush = remember { Brush.linearGradient(listOf(PurpleMain, PurpleLight)) }
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(avatarBrush),
        contentAlignment = Alignment.Center
    ) {
        Text(
            name.take(1).uppercase(),
            fontSize = (size.value * 0.42f).sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@Composable
private fun BellButton() {
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .tapNoRipple { },
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.Notifications, null, tint = HomeDark, modifier = Modifier.size(20.dp))
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 10.dp, end = 11.dp)
                .size(7.dp)
                .clip(CircleShape)
                .background(PurpleMain)
        )
    }
}

/**
 * Pin + road. Sirf translation animate hoti hai (draw phase mein), isliye
 * har frame par layout ya recomposition nahi hota.
 */
@Composable
private fun RoadPin(modifier: Modifier) {
    val floatY by rememberInfiniteTransition(label = "pinFloat").animateFloat(
        initialValue = 0f,
        targetValue = -8f,
        animationSpec = infiniteRepeatable(
            tween(1600, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "pinY"
    )
    Canvas(modifier.graphicsLayer { translationY = floatY.dp.toPx() }) {
        val w = size.width
        val h = size.height

        val road = Path().apply {
            moveTo(0f, h * 0.92f)
            cubicTo(w * 0.35f, h * 0.7f, w * 0.55f, h * 1.0f, w, h * 0.78f)
        }
        drawPath(road, Color.White, style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round))

        drawOval(
            PurpleLight.copy(alpha = 0.35f),
            topLeft = Offset(w * 0.22f, h * 0.84f),
            size = Size(w * 0.56f, h * 0.12f)
        )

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
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .shadow(
                8.dp,
                RoundedCornerShape(30.dp),
                ambientColor = PurpleMain.copy(alpha = 0.15f),
                spotColor = PurpleMain.copy(alpha = 0.15f)
            )
            .clip(RoundedCornerShape(30.dp))
            .background(Color.White)
            .padding(vertical = 8.dp),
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
        targetValue = if (selected) 28f else 0f,
        animationSpec = tween(300),
        label = "navLine"
    )
    Column(
        Modifier
            .weight(1f)
            .tapNoRipple(onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = color
        )
        Box(
            Modifier
                .padding(top = 3.dp)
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
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = HomeDark)
        Spacer(Modifier.height(6.dp))
        Text(text, fontSize = 14.sp, color = HomeGray)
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
        Avatar(name, 80.dp)
        Spacer(Modifier.height(10.dp))
        Text(name, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = HomeDark)
        Text(
            if (phone.isBlank()) "Guest user" else "+91 $phone",
            fontSize = 14.sp,
            color = HomeGray
        )
        Spacer(Modifier.height(26.dp))
        ActionRow("Permissions dobara dein", Icons.Filled.Phone, onAskPermissions)
        Spacer(Modifier.height(10.dp))
        ActionRow("Logout", Icons.Filled.ExitToApp, onLogout)
    }
}

@Composable
private fun ActionRow(text: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .tapNoRipple(onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = PurpleMain, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = HomeDark,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = HomeGray, modifier = Modifier.size(18.dp))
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

/** Neeche se halka upar aakar fade-in (sirf draw phase mein). */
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
