package com.kronmaker.kronix

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.arm.aichat.InferenceEngine
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import android.os.Handler
import android.os.Looper

private val Night = Color(0xFF111214)
private val Panel = Color(0xFF1A1B1E)
private val Cyan = Color(0xFFE5E5E5)
private val Muted = Color(0xFF96989D)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(17, 18, 20)
        window.navigationBarColor = android.graphics.Color.rgb(17, 18, 20)
        setContent { KronixRoot() }
    }
}

@Composable
fun KronixRoot() {
    val auth = remember { FirebaseAuth.getInstance() }
    var user by remember { mutableStateOf(auth.currentUser?.takeIf { it.isEmailVerified }) }
    var pendingEmail by remember {
        mutableStateOf(auth.currentUser?.takeIf { !it.isEmailVerified }?.email)
    }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val current = firebaseAuth.currentUser
            user = current?.takeIf { it.isEmailVerified }
            if (current != null && !current.isEmailVerified) pendingEmail = current.email
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Night, surface = Panel, primary = Cyan,
        onBackground = Color.White, onSurface = Color.White
    )) {
        if (user != null) {
            KronixHome(onSignOut = {
                auth.signOut()
                user = null
            })
        } else {
            AuthScreen(auth = auth, pendingEmail = pendingEmail)
        }
    }
}

@Composable
fun AuthScreen(auth: FirebaseAuth, pendingEmail: String?) {
    var email by remember(pendingEmail) { mutableStateOf(pendingEmail.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var isRegister by remember { mutableStateOf(false) }
    var isForgot by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val cream = Color(0xFFF2F2F2)
    val coral = Color(0xFFE0E0E0)

    Column(
        modifier = Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars)
            .background(Night)
            .padding(horizontal = 22.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("✳", color = coral, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Text("KRONIX", color = cream, fontSize = 32.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Serif)
            Spacer(Modifier.weight(1f))
            Text("1 GEN", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
        }
        Spacer(Modifier.height(22.dp))
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f).defaultMinSize(minHeight = 170.dp)
                .background(Panel, RoundedCornerShape(30.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(104.dp).background(Color(0xFF242528), RoundedCornerShape(30.dp)),
                    contentAlignment = Alignment.Center) {
                    Text("K", color = coral, fontSize = 82.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Serif)
                }
                Spacer(Modifier.height(16.dp))
                Text("ТВОЙ ИИ. ТВОИ ПРАВИЛА.", color = Color(0xFFE8E8E8),
                    fontSize = 11.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(7.dp))
                Text("Думай шире.", color = Muted, fontSize = 17.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Serif)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(when {
            isForgot -> "Восстанови\nдоступ"
            isRegister -> "Создай\nаккаунт"
            else -> "ИИ для тех,\nкто решает задачи"
        }, color = cream, fontSize = 36.sp, lineHeight = 39.sp,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Serif)
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(
            value = email, onValueChange = { email = it; error = ""; info = "" },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Введите электронную почту", color = Muted) },
            shape = RoundedCornerShape(30.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFFBFC1C5), unfocusedBorderColor = Color(0xFF484A4E),
                focusedTextColor = cream, unfocusedTextColor = cream, cursorColor = Color(0xFFE5E5E5)
            )
        )
        if (!isForgot) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = password, onValueChange = { password = it; error = ""; info = "" },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("Пароль", color = Color(0xFF99958E)) },
                visualTransformation = PasswordVisualTransformation(),
                shape = RoundedCornerShape(30.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF77736D), unfocusedBorderColor = Color(0xFF454545),
                    focusedTextColor = cream, unfocusedTextColor = cream, cursorColor = coral
                )
            )
        }
        if (error.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(error, color = Color(0xFFFF8B80), fontSize = 12.sp)
        }
        if (info.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(info, color = Color(0xFF9DD9C0), fontSize = 12.sp)
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                error = ""; info = ""
                val cleanEmail = email.trim()
                if (cleanEmail.isBlank() || (!isForgot && password.length < 6)) {
                    error = if (cleanEmail.isBlank()) "Введи адрес электронной почты."
                        else "Пароль должен содержать не менее 6 символов."
                } else {
                    busy = true
                    when {
                        isForgot -> auth.sendPasswordResetEmail(cleanEmail).addOnCompleteListener { task ->
                            busy = false
                            if (task.isSuccessful) info = "Письмо для сброса пароля отправлено."
                            else error = task.exception?.localizedMessage ?: "Не удалось отправить письмо."
                        }
                        isRegister -> auth.createUserWithEmailAndPassword(cleanEmail, password)
                            .addOnCompleteListener { task ->
                                if (task.isSuccessful) {
                                    task.result.user?.sendEmailVerification()?.addOnCompleteListener { verifyTask ->
                                        busy = false; auth.signOut()
                                        if (verifyTask.isSuccessful) info =
                                            "Аккаунт создан. Подтверди почту по ссылке из письма, затем войди."
                                        else error = verifyTask.exception?.localizedMessage ?: "Аккаунт создан, но письмо не отправлено."
                                    }
                                } else {
                                    busy = false
                                    error = task.exception?.localizedMessage ?: "Не удалось создать аккаунт."
                                }
                            }
                        else -> auth.signInWithEmailAndPassword(cleanEmail, password).addOnCompleteListener { task ->
                            busy = false
                            if (task.isSuccessful) {
                                val signedIn = task.result.user
                                if (signedIn?.isEmailVerified == true) info = "Вход выполнен."
                                else signedIn?.sendEmailVerification()?.addOnCompleteListener {
                                    auth.signOut(); info = "Сначала подтверди почту. Мы отправили письмо повторно."
                                } ?: run { auth.signOut(); error = "Не удалось проверить аккаунт. Попробуй ещё раз." }
                            } else error = task.exception?.localizedMessage ?: "Не удалось войти."
                        }
                    }
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(62.dp),
            shape = RoundedCornerShape(40.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE7E7E7), contentColor = Color(0xFF17181A))
        ) {
            Text(if (busy) "Подожди…" else when {
                isForgot -> "Отправить письмо"
                isRegister -> "Создать аккаунт"
                else -> "Продолжить"
            }, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        TextButton(onClick = { isForgot = !isForgot; isRegister = false; error = ""; info = "" },
            modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(if (isForgot) "Назад ко входу" else "Забыли пароль?", color = Color(0xFFBDB9B1))
        }
        if (!isForgot) {
            TextButton(onClick = { isRegister = !isRegister; error = ""; info = "" },
                modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(if (isRegister) "Уже есть аккаунт? Войти" else "Нет аккаунта? Зарегистрироваться",
                    color = Color(0xFFBDB9B1))
            }
        }
        Text("Продолжая, ты принимаешь условия использования KRONIX.",
            modifier = Modifier.fillMaxWidth(), color = Color(0xFF77797E),
            fontSize = 10.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}
private data class ChatMessage(val role: String, val text: String)

@Composable
fun KronixHome(onSignOut: () -> Unit) {
    val context = LocalContext.current
    val ai = remember(context) { LocalAiManager(context) }
    val aiState by ai.engine.state.collectAsState()
    val scope = rememberCoroutineScope()

    var prompt by remember { mutableStateOf("") }
    var messages by remember {
        mutableStateOf(listOf(ChatMessage("assistant", "Привет! Я KRONIX. Задай мне вопрос — я отвечу с помощью локальной модели после её установки.")))
    }
    var hasModel by remember { mutableStateOf(ai.hasModel) }
    var downloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableIntStateOf(0) }
    var loadingModel by remember { mutableStateOf(false) }
    var aiError by remember { mutableStateOf("") }
    var showTools by remember { mutableStateOf(false) }
    var webAddress by remember { mutableStateOf("https://www.google.com") }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    val modelReady = aiState is InferenceEngine.State.ModelReady

    LaunchedEffect(aiState, hasModel) {
        if (hasModel && aiState is InferenceEngine.State.Initialized && !loadingModel) {
            loadingModel = true
            aiError = ""
            try {
                ai.loadModel()
            } catch (error: Exception) {
                aiError = generateSequence(error as Throwable?) { it.cause }.take(4).joinToString(" → ") { "${it.javaClass.simpleName}: ${it.message ?: "без описания"}" }.ifBlank { "Ошибка запуска модели без подробностей." }
            } finally {
                loadingModel = false
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    fun sendMessage() {
        val question = prompt.trim()
        if (question.isEmpty() || downloading || loadingModel) return
        messages = messages + ChatMessage("user", question)
        prompt = ""
        if (!modelReady) {
            val status = if (hasModel) {
                "Модель уже скачана. KRONIX ещё запускает её — подожди немного и попробуй снова."
            } else {
                "Чтобы я мог отвечать, сначала установи локальную модель. Нажми «Скачать модель»."
            }
            messages = messages + ChatMessage("assistant", status)
            return
        }
        messages = messages + ChatMessage("assistant", "")
        val answerIndex = messages.lastIndex
        scope.launch {
            try {
                val answer = StringBuilder()
                ai.answer(question).collect { token ->
                    answer.append(token)
                    messages = messages.toMutableList().also {
                        it[answerIndex] = ChatMessage("assistant", answer.toString())
                    }
                }
            } catch (error: Exception) {
                messages = messages.toMutableList().also {
                    it[answerIndex] = ChatMessage("assistant", "Не удалось сгенерировать ответ: ${error.localizedMessage ?: "попробуй ещё раз"}.")
                }
            }
        }
    }

    Column(
        Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars)
            .background(Night)
    ) {
        // ChatGPT-inspired compact conversation header
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("☰", color = Color.White, fontSize = 23.sp,
                modifier = Modifier.padding(end = 16.dp))
            Column(Modifier.weight(1f)) {
                Text("KRONIX", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("1 GEN · ${if (modelReady) "Готов к работе" else if (loadingModel) "Загружаю модель…" else "Локальный ИИ"}",
                    color = Muted, fontSize = 11.sp)
            }
            TextButton(onClick = { showTools = true }) {
                Text(if (modelReady) "●" else "⚙", color = Color(0xFFE1E1E1), fontSize = 19.sp)
            }
            TextButton(onClick = {
                messages = listOf(ChatMessage("assistant", "Новый чат начат. Чем могу помочь?"))
                aiError = ""
            }) { Text("＋", color = Color.White, fontSize = 25.sp) }
        }
        Divider(color = Panel, thickness = 1.dp)

        if (downloading) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
                LinearProgressIndicator(
                    progress = { downloadProgress / 100f },
                    modifier = Modifier.fillMaxWidth(),
                    color = Cyan,
                    trackColor = Panel
                )
                Text("Скачивание модели · $downloadProgress%", color = Muted, fontSize = 10.sp)
            }
        }
        if (aiError.isNotBlank()) {
            Text(aiError, Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
                color = Color(0xFFD0D0D0), fontSize = 11.sp)
        }

        if (messages.size == 1 && messages[0].role == "assistant") {
            Spacer(Modifier.weight(1f))
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier.size(58.dp).background(Cyan.copy(alpha = .10f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) { Text("K", color = Cyan, fontSize = 34.sp, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.height(18.dp))
                Text("Чем займёмся?", color = Color.White, fontSize = 25.sp,
                    fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(7.dp))
                Text("Спроси что угодно — KRONIX готов помочь.",
                    color = Muted, fontSize = 13.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                if (!hasModel) {
                    Spacer(Modifier.height(18.dp))
                    Surface(
                        color = Panel, shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Локальная модель не установлена", color = Color.White, fontSize = 12.sp)
                                Text("Qwen3 · 1,28 ГБ", color = Muted, fontSize = 10.sp)
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        downloading = true
                                        downloadProgress = 0
                                        aiError = ""
                                        try {
                                            ai.downloadModel { value ->
                                                Handler(Looper.getMainLooper()).post { downloadProgress = value }
                                            }
                                            hasModel = ai.hasModel
                                            if (!hasModel) aiError = "Загрузка завершилась, но файл модели не найден."
                                        } catch (error: Exception) {
                                            aiError = error.localizedMessage ?: "Не удалось скачать модель."
                                        } finally {
                                            downloading = false
                                        }
                                    }
                                },
                                enabled = !downloading,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) { Text("Скачать", fontSize = 11.sp) }
                        }
                    }
                } else if (!modelReady) {
                    Spacer(Modifier.height(18.dp))
                    Surface(
                        color = Panel, shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(
                                if (loadingModel) "Запускаю KRONIX…" else if (aiError.isNotBlank()) "Не удалось запустить модель" else "Модель скачана · подготовка к запуску",
                                color = Color.White, fontSize = 12.sp
                            )
                            Text(
                                aiError.ifBlank { "Qwen3 уже сохранена на телефоне. Повторно скачивать её не нужно." },
                                color = Muted, fontSize = 10.sp
                            )
                            if (aiError.isNotBlank() && !loadingModel) {
                                TextButton(onClick = {
                                    scope.launch {
                                        loadingModel = true
                                        aiError = ""
                                        try {
                                            ai.loadModel()
                                        } catch (error: Exception) {
                                            aiError = generateSequence(error as Throwable?) { it.cause }.take(4).joinToString(" → ") { "${it.javaClass.simpleName}: ${it.message ?: "без описания"}" }.ifBlank { "Ошибка запуска модели без подробностей." }
                                        } finally {
                                            loadingModel = false
                                        }
                                    }
                                }) { Text("Повторить запуск", color = Cyan) }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                items(messages.size) { index ->
                    val message = messages[index]
                    if (message.role == "user") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Surface(color = Panel, shape = RoundedCornerShape(22.dp),
                                modifier = Modifier.widthIn(max = 300.dp)) {
                                Text(message.text, Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    color = Color.White, fontSize = 15.sp, lineHeight = 22.sp)
                            }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            Box(
                                Modifier.size(28.dp).background(Cyan.copy(alpha = .13f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) { Text("K", color = Cyan, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                message.text.ifBlank { "Думаю…" },
                                Modifier.weight(1f).padding(top = 3.dp),
                                color = Color(0xFFE7E7E8), fontSize = 15.sp, lineHeight = 23.sp
                            )
                        }
                    }
                }
            }
        }

        // Composer anchored to the bottom, with multiline input and send control
        Surface(color = Night, shadowElevation = 8.dp) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(28.dp)).padding(6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Сообщение KRONIX", color = Muted, fontSize = 14.sp) },
                        maxLines = 5,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Cyan
                        )
                    )
                    Spacer(Modifier.width(4.dp))
                    Button(
                        onClick = { sendMessage() },
                        enabled = prompt.isNotBlank() && !downloading && !loadingModel,
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) { Text("↑", fontSize = 23.sp, fontWeight = FontWeight.Bold) }
                }
                Text(
                    if (modelReady) "KRONIX отвечает локально на твоём устройстве"
                    else "Установи модель, чтобы начать общение с локальным ИИ",
                    Modifier.fillMaxWidth().padding(top = 7.dp),
                    color = Muted, fontSize = 10.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }

    if (showTools) {
        AlertDialog(
            onDismissRequest = { showTools = false },
            containerColor = Panel,
            title = { Text("Настройки KRONIX", color = Color.White) },
            text = {
                Column {
                    Text("Модель: Qwen3 1.7B · Q4_K_M", color = Color.White, fontSize = 13.sp)
                    Spacer(Modifier.height(5.dp))
                    Text(
                        when {
                            modelReady -> "Статус: готова"
                            loadingModel -> "Статус: загружается в память"
                            hasModel -> "Статус: файл найден"
                            else -> "Статус: не установлена"
                        },
                        color = Muted, fontSize = 12.sp
                    )
                    if (!hasModel && !downloading) {
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                showTools = false
                                scope.launch {
                                    downloading = true
                                    downloadProgress = 0
                                    aiError = ""
                                    try {
                                        ai.downloadModel { value ->
                                            Handler(Looper.getMainLooper()).post { downloadProgress = value }
                                        }
                                        hasModel = ai.hasModel
                                    } catch (error: Exception) {
                                        aiError = error.localizedMessage ?: "Не удалось скачать модель."
                                    } finally {
                                        downloading = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Скачать модель") }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = webAddress, onValueChange = { webAddress = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("Открыть сайт в браузере") }
                    )
                    TextButton(onClick = {
                        val raw = webAddress.trim()
                        if (raw.isNotEmpty()) {
                            val normalized = if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "https://$raw"
                            runCatching {
                                context.startActivity(Intent.createChooser(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(normalized)), "Выбери браузер"
                                ))
                            }.onFailure { aiError = "Не удалось открыть сайт." }
                        }
                    }) { Text("Открыть сайт") }
                    TextButton(onClick = onSignOut) { Text("Выйти из аккаунта", color = Color(0xFFD0D0D0)) }
                }
            },
            confirmButton = { TextButton(onClick = { showTools = false }) { Text("Готово") } }
        )
    }
}
