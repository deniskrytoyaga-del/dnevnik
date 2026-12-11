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
    GRADES("Оценки", Icons.Default.BarChart)
}

@Composable
private fun DnevnikApp() {
    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1400)
        showSplash = false
    }
    var selected by remember { mutableStateOf(Tab.HOME) }
    var showAuthNotice by remember { mutableStateOf(false) }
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
        if (showAuthNotice) {
            AlertDialog(
                onDismissRequest = { showAuthNotice = false },
                containerColor = Panel2,
                title = { Text("Авторизация пока не подключена", color = White) },
                text = { Text("Для настоящего входа через Госуслуги нужна официальная регистрация приложения в ЕСИА и подтверждённая схема интеграции ЭлЖур. Сейчас кнопка не отправляет данные и не имитирует вход.", color = White) },
                confirmButton = {
                    TextButton(onClick = { showAuthNotice = false }) {
                        Text("Понятно", color = White)
                    }
                }
            )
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
    Scaffold(
        containerColor = Black,
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().background(Black).navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Tab.values().forEach { tab ->
                    val active = selected == tab
                    val haptic = LocalHapticFeedback.current
                    Column(
                        Modifier.clip(RoundedCornerShape(18.dp))
                            .clickable { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onSelect(tab) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(tab.icon, null, tint = if (active) White else Muted, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(tab.title, color = if (active) White else Muted, fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = selected,
            modifier = Modifier.padding(padding),
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "pages"
        ) { tab ->
            when (tab) {
                Tab.HOME -> HomePage()
                Tab.HOMEWORK -> HomeworkPage()
                Tab.SCHEDULE -> SchedulePage()
                Tab.GRADES -> GradesPage()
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
    Column(Modifier.fillMaxSize()) {
        PageTitle("Добрый вечер", "Пятница, 11 декабря")
        Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp), verticalAlignment = Alignment.Bottom) {
            Text("20:08", color = White, fontSize = 54.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
            Spacer(Modifier.width(12.dp))
            Text("ПЯТНИЦА", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(bottom = 12.dp))
        }
        Spacer(Modifier.height(26.dp))
        Text("БЫСТРЫЙ ДОСТУП К ДЗ", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, modifier = Modifier.padding(horizontal = 22.dp))
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).padding(18.dp)) {
            val bubbleSize = maxWidth * 0.39f
            tasks.forEachIndexed { index, task ->
                val x = when(index) { 0 -> 0.dp; 1 -> maxWidth * 0.53f; else -> maxWidth * 0.28f }
                val y = when(index) { 0 -> 18.dp; 1 -> 105.dp; else -> 220.dp }
                Column(
                    Modifier.offset(x, y).size(if (index == 0) bubbleSize * 1.15f else bubbleSize)
                        .clip(CircleShape).background(if (index == 1) Color(0xFFE6E6E6) else White)
                        .clickable { haptic.performHapticFeedback(HapticFeedbackType.LongPress); opened = task }
                        .padding(14.dp),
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
    if (opened != null) {
        AlertDialog(
            onDismissRequest = { opened = null },
            containerColor = Panel2,
            title = { Text(opened!!.first, color = White) },
            text = { Text(opened!!.second, color = White) },
            confirmButton = { TextButton(onClick = { opened = null }) { Text("Закрыть", color = White) } }
        )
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
                FilterChip(selected = week == i, onClick = { week = i }, label = { Text(label) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = White, selectedLabelColor = Black, labelColor = White))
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
