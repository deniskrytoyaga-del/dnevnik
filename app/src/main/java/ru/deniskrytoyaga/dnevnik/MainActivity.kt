package ru.deniskrytoyaga.dnevnik

import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.content.Context
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.activity.compose.BackHandler
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class AppPalette(val background: Color, val panel: Color, val panel2: Color, val foreground: Color, val muted: Color)
private val DarkPalette = AppPalette(Color(0xFF000000), Color(0xCC17191D), Color(0xD923262B), Color.White, Color(0xFF9299A3))
private val LightPalette = AppPalette(Color(0xFFF4F4F4), Color(0xDFFFFFFF), Color(0xDCE9EDF2), Color(0xFF111111), Color(0xFF777777))
private val LocalPalette = compositionLocalOf { DarkPalette }
private val LocalHapticsEnabled = compositionLocalOf { true }
private val Black @Composable get() = LocalPalette.current.background
private val Panel @Composable get() = LocalPalette.current.panel
private val Panel2 @Composable get() = LocalPalette.current.panel2
private val White @Composable get() = LocalPalette.current.foreground
private val Muted @Composable get() = LocalPalette.current.muted
private enum class AppThemeMode { SYSTEM, LIGHT, DARK }
private enum class PageTransition { WHEEL, SQUARE, FADE }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        window.decorView.systemUiVisibility = 0
        setContent { DnevnikApp() }
    }
}

private enum class Tab(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    HOME("Главная", Icons.Default.Home),
    HOMEWORK("ДЗ", Icons.Default.MenuBook),
    SCHEDULE("Расписание", Icons.Default.CalendarMonth),
    GRADES("Оценки", Icons.Default.BarChart), SETTINGS("Настройки", Icons.Default.Settings)
}

@Composable
private fun DnevnikApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("dnevnik_state", Context.MODE_PRIVATE) }
    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(1400); showSplash = false }
    var selected by remember { mutableStateOf(Tab.HOME) }
    val systemDark = isSystemInDarkTheme()
    var themeMode by remember { mutableStateOf(runCatching { AppThemeMode.valueOf(prefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM") }.getOrDefault(AppThemeMode.SYSTEM)) }
    var pageTransition by remember { mutableStateOf(runCatching { PageTransition.valueOf(prefs.getString("page_transition", "WHEEL") ?: "WHEEL") }.getOrDefault(PageTransition.WHEEL)) }
    var hapticsEnabled by remember { mutableStateOf(prefs.getBoolean("haptics_enabled", true)) }
    var showPreview by remember { mutableStateOf(false) }
    var hasConfirmedLogin by remember { mutableStateOf(prefs.getBoolean("portal_login_confirmed", false)) }
    var showPortalLogin by remember { mutableStateOf(false) }
    val palette = when (themeMode) { AppThemeMode.SYSTEM -> if (systemDark) DarkPalette else LightPalette; AppThemeMode.LIGHT -> LightPalette; AppThemeMode.DARK -> DarkPalette }
    MaterialTheme(colorScheme = if (palette == DarkPalette) darkColorScheme(
        background = palette.background, surface = palette.panel, onBackground = palette.foreground,
        onSurface = palette.foreground, primary = palette.foreground, onPrimary = palette.background
    ) else lightColorScheme(
        background = palette.background, surface = palette.panel, onBackground = palette.foreground,
        onSurface = palette.foreground, primary = palette.foreground, onPrimary = palette.background
    )) {
        CompositionLocalProvider(LocalPalette provides palette, LocalHapticsEnabled provides hapticsEnabled) {
            Surface(Modifier.fillMaxSize(), color = palette.background) {
                AnimatedContent(
                    targetState = showSplash,
                    transitionSpec = { fadeIn(tween(280)) togetherWith fadeOut(tween(220)) },
                    label = "splash"
                ) { splash ->
                    if (splash) SplashScreen()
                    else if (showPreview || hasConfirmedLogin) MainShell(
                        selected = selected,
                        onSelect = { selected = it },
                        themeMode = themeMode,
                        transition = pageTransition,
                        hapticsEnabled = hapticsEnabled,
                        onHapticsChange = { enabled -> hapticsEnabled = enabled; prefs.edit().putBoolean("haptics_enabled", enabled).apply() },
                        onThemeChange = { mode ->
                            themeMode = mode
                            prefs.edit().putString("theme_mode", mode.name).apply()
                        },
                        onTransitionChange = { value ->
                            pageTransition = value
                            prefs.edit().putString("page_transition", value.name).apply()
                        }
                    )
                    else if (showPortalLogin) PortalLoginScreen(
                        onBack = { showPortalLogin = false },
                        onContinue = {
                            prefs.edit().putBoolean("portal_login_confirmed", true).apply()
                            hasConfirmedLogin = true
                            showPortalLogin = false
                        }
                    )
                    else LoginScreen(onLogin = { showPortalLogin = true }, onPreview = { showPreview = true })
                }
            }
        }
    }
}
@Composable
private fun SplashScreen() {
    val infinite = rememberInfiniteTransition(label = "logo")
    val scale by infinite.animateFloat(
        initialValue = 0.92f, targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale"
    )
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        delay(300)
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        if (vibrator?.hasVibrator() == true) {
            vibrator.vibrate(VibrationEffect.createOneShot(24, 45))
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(104.dp).scale(scale).clip(RoundedCornerShape(30.dp))
                    .background(White), contentAlignment = Alignment.Center
            ) {
                Text("Д", color = Black, fontSize = 58.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(22.dp))
            Text("ДНЕВНИК", color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
        }
    }
}

@Composable
private fun LoginScreen(onLogin: () -> Unit, onPreview: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(76.dp).clip(RoundedCornerShape(24.dp)).background(White), contentAlignment = Alignment.Center) {
            Text("Д", color = Black, fontSize = 44.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(28.dp))
        Text("Твой дневник.", color = White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("Оценки, задания и расписание\nв одном удобном месте.", color = Muted, fontSize = 15.sp, textAlign = TextAlign.Center, lineHeight = 22.sp)
        Spacer(Modifier.height(38.dp))
        Button(
            onClick = onLogin,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = Black),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text("Войти через Госуслуги", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        Spacer(Modifier.height(14.dp))
        Text("Откроется официальный портал дневника. Пароль Госуслуг вводится только там.", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 16.sp)
    }
}


@Composable
private fun PortalLoginScreen(onBack: () -> Unit, onContinue: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(Black)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("‹ Назад", color = White) }
            Spacer(Modifier.width(8.dp))
            Text("Официальный вход", color = White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = onContinue) { Text("Я вошёл — продолжить", color = White) }
        }
        Text(
            "Авторизация проходит на edu.gounn.ru и Госуслугах. Приложение не запрашивает и не считывает пароль.",
            color = Muted, fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
        )
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            return request.url.scheme != "https"
                        }
                    }
                    loadUrl("https://edu.gounn.ru/")
                }
            },
            update = { }
        )
    }
}

@Composable
private fun MainShell(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    themeMode: AppThemeMode,
    transition: PageTransition,
    onThemeChange: (AppThemeMode) -> Unit,
    onTransitionChange: (PageTransition) -> Unit,
    hapticsEnabled: Boolean,
    onHapticsChange: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Scaffold(
        containerColor = Black,
        bottomBar = {
            BoxWithConstraints(
                Modifier.fillMaxWidth().background(Black).navigationBarsPadding()
                    .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 12.dp)
            ) {
                val navWidth = maxWidth
                val slot = navWidth / Tab.values().size
                val density = LocalDensity.current
                val scope = rememberCoroutineScope()
                val selectedIndex = Tab.values().indexOf(selected).coerceAtLeast(0)
                val slotPx = with(density) { slot.toPx() }
                val maxOffsetPx = with(density) { (maxWidth - slot).toPx() }
                val navOffset = remember { Animatable(slotPx * selectedIndex) }
                var dragging by remember { mutableStateOf(false) }
                var animatingIndicator by remember { mutableStateOf(false) }
                var fingerDown by remember { mutableStateOf(false) }
                val indicatorInteractions = remember { MutableInteractionSource() }
                var dragPositionPx by remember { mutableFloatStateOf(slotPx * selectedIndex) }
                var lastHapticIndex by remember { mutableIntStateOf(selectedIndex) }

                LaunchedEffect(indicatorInteractions) {
                    indicatorInteractions.interactions.collect { interaction ->
                        when (interaction) {
                            is androidx.compose.foundation.interaction.PressInteraction.Press -> fingerDown = true
                            is androidx.compose.foundation.interaction.PressInteraction.Release,
                            is androidx.compose.foundation.interaction.PressInteraction.Cancel -> fingerDown = false
                        }
                    }
                }

                LaunchedEffect(slotPx, selectedIndex) {
                    if (!dragging) {
                        animatingIndicator = true
                        try {
                            navOffset.animateTo(
                                (slotPx * selectedIndex).coerceIn(0f, maxOffsetPx),
                                spring(dampingRatio = 0.72f, stiffness = 520f)
                            )
                        } finally {
                            animatingIndicator = false
                        }
                    }
                }

                Box(Modifier.fillMaxWidth().height(68.dp)) {
                    // Каркас панели не обрезает индикатор: во время перетаскивания
                    // он может выходить за верхнюю и нижнюю границы.
                    Box(
                        Modifier.fillMaxSize()
                            .background(Black.copy(alpha = 0.88f), RoundedCornerShape(28.dp))
                            .border(1.3.dp, White.copy(alpha = 0.9f), RoundedCornerShape(28.dp))
                    )
                    Row(Modifier.fillMaxSize().zIndex(1f), verticalAlignment = Alignment.CenterVertically) {
                        Tab.values().forEachIndexed { index, tab ->
                            Box(
                                Modifier.weight(1f).fillMaxHeight().noRippleClick {
                                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(tab)
                                    scope.launch {
                                        navOffset.animateTo(
                                            slotPx * index,
                                            spring(dampingRatio = 0.72f, stiffness = 520f)
                                        )
                                    }
                                },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(tab.icon, null, tint = if (index == selectedIndex) White else Muted, modifier = Modifier.size(21.dp))
                                    Spacer(Modifier.height(3.dp))
                                    Text(tab.title, color = if (index == selectedIndex) White else Muted, fontSize = 9.sp)
                                }
                            }
                        }
                    }
                    Box(
                        Modifier.offset(x = with(density) { (if (dragging) dragPositionPx else navOffset.value).toDp() }, y = 0.dp)
                            .padding(horizontal = 5.dp)
                            .width(slot - 10.dp)
                            .height(58.dp)
                            .graphicsLayer {
                                // Увеличение кратковременное: при нажатии или анимации,
                                // но никогда во время перетаскивания.
                                val expansion = if (!dragging && (fingerDown || animatingIndicator)) 1.10f else 1f
                                scaleX = expansion
                                scaleY = expansion
                            }
                            .clip(RoundedCornerShape(25.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(White.copy(alpha = if (dragging) 0.23f else 0.16f), White.copy(alpha = 0.07f))
                                )
                            )
                            .border(1.dp, White.copy(alpha = 0.86f), RoundedCornerShape(25.dp))
                            .zIndex(3f)
                            .clickable(interactionSource = indicatorInteractions, indication = null) { }
                            .pointerInput(slotPx, maxOffsetPx) {
                                detectDragGestures(
                                    onDragStart = {
                                        dragging = true
                                        dragPositionPx = navOffset.value
                                        lastHapticIndex = (dragPositionPx / slotPx).roundToInt().coerceIn(0, Tab.values().lastIndex)
                                        scope.launch { navOffset.stop() }
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        val next = (dragPositionPx + amount.x).coerceIn(0f, maxOffsetPx)
                                        dragPositionPx = next
                                        val crossedIndex = (next / slotPx).roundToInt().coerceIn(0, Tab.values().lastIndex)
                                        if (crossedIndex != lastHapticIndex) {
                                            lastHapticIndex = crossedIndex
                                            onSelect(Tab.values()[crossedIndex])
                                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    },
                                    onDragEnd = {
                                        val releasedPosition = dragPositionPx
                                        val index = (releasedPosition / slotPx).roundToInt().coerceIn(0, Tab.values().lastIndex)
                                        onSelect(Tab.values()[index])
                                        dragging = false
                                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        scope.launch {
                                            navOffset.snapTo(releasedPosition)
                                            navOffset.animateTo(
                                                (index * slotPx).coerceIn(0f, maxOffsetPx),
                                                spring(dampingRatio = 0.72f, stiffness = 650f)
                                            )
                                        }
                                    },
                                    onDragCancel = {
                                        val index = selectedIndex.coerceIn(0, Tab.values().lastIndex)
                                        dragging = false
                                        scope.launch {
                                            navOffset.snapTo(dragPositionPx)
                                            navOffset.animateTo(
                                                (index * slotPx).coerceIn(0f, maxOffsetPx),
                                                spring(dampingRatio = 0.72f, stiffness = 650f)
                                            )
                                        }
                                    }
                                )
                            }
                    )
                }
            }
        }
    ) { padding ->
        var swipeAmount by remember { mutableFloatStateOf(0f) }
        var swipeCommitted by remember { mutableStateOf(false) }
        var pageContentVisible by remember { mutableStateOf(true) }
        LaunchedEffect(selected) {
            pageContentVisible = false
            delay(65)
            pageContentVisible = true
        }
        Box(
            Modifier.fillMaxSize().padding(padding).pointerInput(selected) {
                detectHorizontalDragGestures(
                    onDragStart = { swipeAmount = 0f; swipeCommitted = false },
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        if (!swipeCommitted) {
                            swipeAmount += amount
                            // Переключаем страницу сразу при пересечении небольшого порога,
                            // не ждём отпускания пальца — интерфейс ощущается отзывчивее.
                            if (swipeAmount <= -26f && selected.ordinal < Tab.values().lastIndex) {
                                swipeCommitted = true
                                onSelect(Tab.values()[selected.ordinal + 1])
                            } else if (swipeAmount >= 26f && selected.ordinal > 0) {
                                swipeCommitted = true
                                onSelect(Tab.values()[selected.ordinal - 1])
                            }
                        }
                    },
                    onDragEnd = { swipeAmount = 0f; swipeCommitted = false }
                )
            }
        ) {
            AnimatedContent(
                targetState = selected to pageContentVisible,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    when (transition) {
                        PageTransition.WHEEL -> (fadeIn(tween(120)) + slideInHorizontally(tween(160)) { it / 5 } + scaleIn(initialScale = 0.97f, animationSpec = tween(160))) togetherWith
                            (fadeOut(tween(100)) + slideOutHorizontally(tween(140)) { -it / 6 } + scaleOut(targetScale = 0.98f, animationSpec = tween(140)))
                        PageTransition.SQUARE -> (fadeIn(tween(150)) + scaleIn(initialScale = 0.90f, animationSpec = tween(170))) togetherWith
                            (fadeOut(tween(120)) + scaleOut(targetScale = 0.92f, animationSpec = tween(150)))
                        PageTransition.FADE -> fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                    }
                },
                label = "pages"
            ) { (tab, visible) ->
                if (!visible) {
                    Box(Modifier.fillMaxSize())
                } else {
                Box(Modifier.fillMaxSize().animateEnterExit(
                    enter = fadeIn(tween(190)) + slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 7 }
                )) {
                    when (tab) {
                        Tab.HOME -> HomePage()
                        Tab.HOMEWORK -> HomeworkPage()
                        Tab.SCHEDULE -> SchedulePage()
                        Tab.GRADES -> GradesPage()
                        Tab.SETTINGS -> SettingsPage(themeMode, transition, onThemeChange, onTransitionChange, hapticsEnabled, onHapticsChange)
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun Modifier.noRippleClick(onClick: () -> Unit): Modifier =
    this.clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onClick)

@Composable
private fun PageTitle(title: String, subtitle: String? = null) {
    Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 18.dp)) {
        Text(title, color = White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
        if (subtitle != null) {
            Spacer(Modifier.height(5.dp))
            Text(subtitle, color = Muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun HomePage() {
    val tasks = listOf("Математика" to "Номер 428, 430", "Русский язык" to "Упражнение 156", "История" to "Прочитать параграф 12")
    var opened by remember { mutableStateOf<Pair<String, String>?>(null) }
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val context = LocalContext.current
    val bubblePop = remember { Animatable(1f) }
    val infinite = rememberInfiniteTransition(label = "floating-bubbles")
    val bob0 by infinite.animateFloat(-8f, 9f, infiniteRepeatable(tween(2300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bubble-0")
    val bob1 by infinite.animateFloat(7f, -10f, infiniteRepeatable(tween(2700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bubble-1")
    val bob2 by infinite.animateFloat(-6f, 11f, infiniteRepeatable(tween(2100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bubble-2")
    LaunchedEffect(opened) {
        if (opened != null) {
            bubblePop.snapTo(0.82f)
            bubblePop.animateTo(1.08f, spring(dampingRatio = 0.48f, stiffness = 420f))
            bubblePop.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 360f))
        } else bubblePop.snapTo(1f)
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(28.dp))
            Text("Добрый вечер", color = White, fontSize = 29.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(22.dp))
            var clockText by remember { mutableStateOf(java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))) }
            var dateText by remember { mutableStateOf(java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE  •  d MMMM", java.util.Locale("ru"))).uppercase(java.util.Locale("ru"))) }
            LaunchedEffect(Unit) {
                while (true) {
                    clockText = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                    dateText = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE  •  d MMMM", java.util.Locale("ru"))).uppercase(java.util.Locale("ru"))
                    delay(1000)
                }
            }
            AnimatedContent(clockText, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) }, label = "clock-digits") { time ->
                Text(time, color = White, fontSize = 88.sp, fontWeight = FontWeight.ExtraLight, letterSpacing = (-5).sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().graphicsLayer { scaleX = 1.42f })
            }
            Spacer(Modifier.height(10.dp))
            Text(dateText, color = Muted, fontSize = 11.sp, letterSpacing = 2.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(38.dp))
            Text("БЫСТРЫЙ ДОСТУП К ДЗ", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, modifier = Modifier.padding(horizontal = 22.dp))
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 18.dp, vertical = 16.dp)) {
                val bubbleSize = maxWidth * 0.39f
                val bob = listOf(bob0, bob1, bob2)
                tasks.forEachIndexed { index, task ->
                    val x = when(index) { 0 -> 0.dp; 1 -> maxWidth * 0.56f; else -> maxWidth * 0.27f }
                    val y = when(index) { 0 -> 20.dp; 1 -> 115.dp; else -> 230.dp }
                    val size = if (index == 0) bubbleSize * 1.12f else bubbleSize
                    Column(
                        Modifier.offset(x, y + bob[index].dp).size(size)
                            .graphicsLayer { scaleX = bubblePop.value; scaleY = bubblePop.value }
                            .clip(CircleShape)
                            .background(if (index == 1) Color(0xFFE9E9E9) else White)
                            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                                if (vibrator?.hasVibrator() == true) vibrator.vibrate(VibrationEffect.createOneShot(42, 190))
                                opened = task
                            }
                            .padding(13.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(task.first, color = Black, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(5.dp))
                        Text("Открыть", color = Color.DarkGray, fontSize = 10.sp)
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = opened != null,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.35f, animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f)),
            exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.7f, animationSpec = tween(160))
        ) {
            Box(
                Modifier.fillMaxSize().background(Black.copy(alpha = 0.78f)).clickable { opened = null },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 28.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .background(Black)
                        .border(1.4.dp, White, RoundedCornerShape(30.dp))
                        .clickable { }
                        .padding(24.dp)
                ) {
                    Text("ДОМАШНЕЕ ЗАДАНИЕ", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Text(opened?.first.orEmpty(), color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Text(opened?.second.orEmpty(), color = White, fontSize = 16.sp, lineHeight = 23.sp)
                    Spacer(Modifier.height(24.dp))
                    Box(
                        Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(16.dp))
                            .border(1.dp, White, RoundedCornerShape(16.dp))
                            .clickable { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); opened = null },
                        contentAlignment = Alignment.Center
                    ) { Text("Закрыть", color = White, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun HomeworkPage() {
    val weeks = listOf("8–14 декабря", "1–7 декабря", "24–30 ноября")
    var week by remember { mutableIntStateOf(0) }
    val sample = listOf(
        Triple("Понедельник, 8 декабря", "Математика", "№ 428, 430"),
        Triple("Вторник, 9 декабря", "Русский язык", "Упражнение 156"),
        Triple("Среда, 10 декабря", "История", "Прочитать параграф 12"),
        Triple("Пятница, 12 декабря", "Физика", "Подготовить ответы на вопросы")
    )
    Column(Modifier.fillMaxSize()) {
        PageTitle("Домашние задания", "Все задания по неделям")
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            weeks.forEachIndexed { i, label ->
                Box(
                    Modifier.clip(RoundedCornerShape(18.dp))
                        .background(Black)
                        .border(1.dp, if (week == i) White else Muted.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                        .clickable { week = i }
                        .padding(horizontal = 15.dp, vertical = 10.dp)
                ) {
                    Text(label, color = White, fontSize = 12.sp, fontWeight = if (week == i) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
        LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(sample) { item ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(16.dp)) {
                    Text(item.first, color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(item.second, color = White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(item.third, color = Muted, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun SchedulePage() {
    val days = listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ")
    var selectedDay by remember { mutableIntStateOf(4) }
    val lessons = listOf("Алгебра" to "08:30 — 09:15", "Русский язык" to "09:25 — 10:10", "История" to "10:25 — 11:10", "Физкультура" to "11:25 — 12:10", "Английский язык" to "12:25 — 13:10")
    Column(Modifier.fillMaxSize()) {
        PageTitle("Расписание", "Выбери день недели")
        val haptic = LocalHapticFeedback.current
        val hapticsEnabled = LocalHapticsEnabled.current
        val scope = rememberCoroutineScope()
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp)) {
            val slot = maxWidth / days.size
            val density = LocalDensity.current
            val slotPx = with(density) { slot.toPx() }
            val maxOffsetPx = with(density) { (maxWidth - slot).toPx() }
            val offset = remember { Animatable(slotPx * selectedDay) }
            var dragging by remember { mutableStateOf(false) }
            var lastHapticIndex by remember { mutableIntStateOf(selectedDay) }

            LaunchedEffect(slotPx, maxOffsetPx) {
                offset.snapTo((slotPx * selectedDay).coerceIn(0f, maxOffsetPx))
            }

            Box(
                Modifier.fillMaxWidth().height(56.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Black)
                    .border(1.2.dp, White.copy(alpha = 0.9f), RoundedCornerShape(22.dp))
            ) {
                Row(Modifier.fillMaxSize().zIndex(1f), verticalAlignment = Alignment.CenterVertically) {
                    days.forEachIndexed { i, day ->
                        Box(
                            Modifier.weight(1f).fillMaxHeight().noRippleClick {
                                selectedDay = i
                                lastHapticIndex = i
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch { offset.animateTo(slotPx * i, spring(dampingRatio = 0.78f, stiffness = 650f)) }
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(day, color = if (selectedDay == i) White else Muted,
                                fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
                Box(
                    Modifier.offset(x = with(density) { offset.value.toDp() }).padding(4.dp)
                        .width(slot - 8.dp).fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(White.copy(alpha = 0.13f))
                        .border(1.dp, White.copy(alpha = 0.8f), RoundedCornerShape(18.dp))
                        .zIndex(2f)
                        .pointerInput(slotPx, maxOffsetPx) {
                            detectDragGestures(
                                onDragStart = {
                                    dragging = true
                                    lastHapticIndex = (offset.value / slotPx).roundToInt().coerceIn(0, days.lastIndex)
                                    scope.launch { offset.stop() }
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    val next = (offset.value + amount.x).coerceIn(0f, maxOffsetPx)
                                    scope.launch { offset.snapTo(next) }
                                    val crossedIndex = (next / slotPx).roundToInt().coerceIn(0, days.lastIndex)
                                    if (crossedIndex != lastHapticIndex) {
                                        lastHapticIndex = crossedIndex
                                        selectedDay = crossedIndex
                                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDragEnd = {
                                    val index = (offset.value / slotPx).roundToInt().coerceIn(0, days.lastIndex)
                                    selectedDay = index
                                    dragging = false
                                    scope.launch {
                                        offset.animateTo(index * slotPx, spring(dampingRatio = 0.72f, stiffness = 700f))
                                    }
                                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDragCancel = {
                                    dragging = false
                                    val index = selectedDay.coerceIn(0, days.lastIndex)
                                    scope.launch { offset.animateTo(index * slotPx, spring(dampingRatio = 0.72f, stiffness = 700f)) }
                                }
                            )
                        }
                )
            }
        }
        LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(if (selectedDay == 5) emptyList() else lessons) { lesson ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(lesson.first, color = White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(Modifier.height(5.dp))
                        Text(lesson.second, color = Muted, fontSize = 12.sp)
                    }
                    Text("—", color = Muted, fontSize = 18.sp)
                }
            }
            if (selectedDay == 5) item { Text("На этот день уроки не добавлены", color = Muted, modifier = Modifier.padding(12.dp)) }
        }
    }
}

@Composable
private fun GradesPage() {
    val subjects = listOf("Математика" to listOf("5", "4", "5", "5"), "Русский язык" to listOf("4", "5", "4"), "История" to listOf("5", "5", "4"), "Английский" to listOf("4", "4", "5"))
    Column(Modifier.fillMaxSize()) {
        PageTitle("Оценки", "Успеваемость и результаты")
        LazyColumn(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(subjects) { subject ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(16.dp)) {
                    Text(subject.first, color = White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        subject.second.forEach { grade ->
                            Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(White), contentAlignment = Alignment.Center) {
                                Text(grade, color = Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                        }
                    }
                }
            }
            item {
                Text("Демонстрационные данные — реальные оценки появятся после подключения ЭлЖур.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(vertical = 12.dp))
            }
        }
    }
}


@Composable
private fun SettingsPage(
    themeMode: AppThemeMode,
    transition: PageTransition,
    onThemeChange: (AppThemeMode) -> Unit,
    onTransitionChange: (PageTransition) -> Unit,
    hapticsEnabled: Boolean,
    onHapticsChange: (Boolean) -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        PageTitle("Настройки", "Внешний вид и поведение")
        Text("ТЕМА", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp))
        listOf(AppThemeMode.SYSTEM to "Как в системе", AppThemeMode.LIGHT to "Светлая", AppThemeMode.DARK to "Тёмная (AMOLED)").forEach { (mode, label) ->
            SettingOption(label = label, selected = themeMode == mode, onClick = { onThemeChange(mode) })
        }
        Text("ТАКТИЛЬНАЯ ОТДАЧА", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 5.dp)
                .clip(RoundedCornerShape(16.dp)).background(Panel)
                .border(1.dp, Muted.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Вибрация при касаниях", color = White, fontSize = 14.sp)
                Text("Навигация и перетаскивание", color = Muted, fontSize = 11.sp)
            }
            Switch(checked = hapticsEnabled, onCheckedChange = onHapticsChange)
        }
        Text("АНИМАЦИЯ ПЕРЕХОДОВ", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp))
        listOf(PageTransition.WHEEL to "Колесо", PageTransition.SQUARE to "Квадрат", PageTransition.FADE to "Плавное затухание").forEach { (mode, label) ->
            SettingOption(label = label, selected = transition == mode, onClick = { onTransitionChange(mode) })
        }
        Text("Настройки сохраняются автоматически.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp))
    }
}

@Composable
private fun SettingOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) White.copy(alpha = 0.10f) else Panel)
            .border(1.dp, if (selected) White else Muted.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .noRippleClick(onClick)
            .padding(horizontal = 16.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = White, modifier = Modifier.weight(1f), fontSize = 14.sp)
        if (selected) Icon(Icons.Default.Check, contentDescription = "Выбрано", tint = White)
    }
}
