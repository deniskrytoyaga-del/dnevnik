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
import androidx.compose.foundation.gestures.detectDragGestures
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
import kotlin.math.roundToInt

private val Black = Color(0xFF000000)
private val Panel = Color(0xFF101010)
private val Panel2 = Color(0xFF191919)
private val White = Color(0xFFFFFFFF)
private val Muted = Color(0xFF929292)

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
    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1400)
        showSplash = false
    }
    var selected by remember { mutableStateOf(Tab.HOME) }
    var showPreview by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("dnevnik_state", Context.MODE_PRIVATE) }
    var hasConfirmedLogin by remember { mutableStateOf(prefs.getBoolean("portal_login_confirmed", false)) }
    var showPortalLogin by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Black, surface = Panel, onBackground = White,
        onSurface = White, primary = White, onPrimary = Black
    )) {
        Surface(Modifier.fillMaxSize(), color = Black) {
            AnimatedContent(
                targetState = showSplash,
                transitionSpec = { fadeIn(tween(280)) togetherWith fadeOut(tween(220)) },
                label = "splash"
            ) { splash ->
                if (splash) SplashScreen()
                else if (showPreview || hasConfirmedLogin) MainShell(selected, { selected = it })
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
private fun MainShell(selected: Tab, onSelect: (Tab) -> Unit) {
    val haptic = LocalHapticFeedback.current
    Scaffold(
        containerColor = Black,
        bottomBar = {
            BoxWithConstraints(
                Modifier.fillMaxWidth().background(Black).navigationBarsPadding()
                    .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 12.dp)
            ) {
                val slot = maxWidth / Tab.values().size
                val density = LocalDensity.current
                var dragDistance by remember { mutableFloatStateOf(0f) }
                val selectedIndex = Tab.values().indexOf(selected).coerceAtLeast(0)
                val animatedOffset by animateDpAsState(
                    targetValue = slot * selectedIndex,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 430f),
                    label = "nav-slide"
                )
                Box(
                    Modifier.fillMaxWidth().height(68.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Black)
                        .border(1.3.dp, White.copy(alpha = 0.9f), RoundedCornerShape(28.dp))
                ) {
                    Box(
                        Modifier.offset(x = animatedOffset + with(density) { dragDistance.toDp() })
                            .padding(5.dp)
                            .width(slot - 10.dp).fillMaxHeight()
                            .clip(RoundedCornerShape(23.dp))
                            .background(White.copy(alpha = 0.10f))
                            .border(1.dp, White.copy(alpha = 0.85f), RoundedCornerShape(23.dp))
                            .zIndex(1f).pointerInput(selected, slot) {
                                detectDragGestures(
                                    onDragStart = { dragDistance = 0f },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragDistance = (dragDistance + amount.x).coerceIn(-size.width.toFloat(), size.width.toFloat())
                                    },
                                    onDragEnd = {
                                        val step = with(density) { slot.toPx() }
                                        val move = if (step > 0f) (dragDistance / step).roundToInt() else 0
                                        val next = (selectedIndex + move).coerceIn(0, Tab.values().lastIndex)
                                        dragDistance = 0f
                                        if (next != selectedIndex) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onSelect(Tab.values()[next])
                                        }
                                    },
                                    onDragCancel = { dragDistance = 0f }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Tab.values()[selectedIndex].icon, null, tint = White, modifier = Modifier.size(23.dp))
                            Spacer(Modifier.height(3.dp))
                            Text(Tab.values()[selectedIndex].title, color = White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Row(Modifier.fillMaxSize().zIndex(0f), verticalAlignment = Alignment.CenterVertically) {
                        Tab.values().forEachIndexed { index, tab ->
                            Box(
                                Modifier.weight(1f).fillMaxHeight()
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(tab)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (index != selectedIndex) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(tab.icon, null, tint = Muted, modifier = Modifier.size(21.dp))
                                        Spacer(Modifier.height(3.dp))
                                        Text(tab.title, color = Muted, fontSize = 9.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = selected,
            modifier = Modifier.padding(padding),
            transitionSpec = {
                (fadeIn(tween(260)) + slideInHorizontally(tween(300)) { it / 7 }) togetherWith
                    (fadeOut(tween(150)) + slideOutHorizontally(tween(220)) { -it / 12 })
            },
            label = "pages"
        ) { tab ->
            when (tab) {
                Tab.HOME -> HomePage()
                Tab.HOMEWORK -> HomeworkPage()
                Tab.SCHEDULE -> SchedulePage()
                Tab.GRADES -> GradesPage()
                Tab.SETTINGS -> SettingsPage()
            }
        }
    }
}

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
    val infinite = rememberInfiniteTransition(label = "floating-bubbles")
    val bob0 by infinite.animateFloat(-8f, 9f, infiniteRepeatable(tween(2300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bubble-0")
    val bob1 by infinite.animateFloat(7f, -10f, infiniteRepeatable(tween(2700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bubble-1")
    val bob2 by infinite.animateFloat(-6f, 11f, infiniteRepeatable(tween(2100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bubble-2")
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(28.dp))
            Text("Добрый вечер", color = White, fontSize = 29.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(22.dp))
            Text(
                "20:08",
                color = White,
                fontSize = 76.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-4).sp,
                modifier = Modifier.align(Alignment.CenterHorizontally).graphicsLayer { scaleX = 1.28f }
            )
            Spacer(Modifier.height(10.dp))
            Text("ПЯТНИЦА  •  11 ДЕКАБРЯ", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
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
                            .clip(CircleShape)
                            .background(if (index == 1) Color(0xFFE9E9E9) else White)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            days.forEachIndexed { i, day ->
                val active = selectedDay == i
                TextButton(
                    onClick = { selectedDay = i },
                    colors = ButtonDefaults.textButtonColors(containerColor = if (active) White else Black, contentColor = if (active) Black else Muted),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).padding(horizontal = 2.dp)
                ) { Text(day, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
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
private fun SettingsPage() {
    Column(Modifier.fillMaxSize()) {
        PageTitle("Настройки", "Внешний вид и поведение")
        Text("ТЕМА", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp))
        listOf("Как в системе", "AMOLED").forEach { option ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 5.dp).clip(RoundedCornerShape(16.dp)).border(1.dp, White, RoundedCornerShape(16.dp)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { }.padding(16.dp)) { Text(option, color = White) }
        }
        Text("АНИМАЦИЯ ПЕРЕХОДОВ", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp))
        listOf("Колесо", "Квадрат", "Плавное затухание").forEach { option ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 5.dp).clip(RoundedCornerShape(16.dp)).border(1.dp, White, RoundedCornerShape(16.dp)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { }.padding(16.dp)) { Text(option, color = White) }
        }
    }
}
