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

private val Night = Color(0xFF080F1D)
private val Panel = Color(0xFF111D30)
private val Cyan = Color(0xFF55DDF5)
private val Muted = Color(0xFF91A4BA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

    Column(
        modifier = Modifier.fillMaxSize().background(Night).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(64.dp).background(Cyan.copy(alpha = .14f), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("K", color = Cyan, fontSize = 36.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(16.dp))
        Text("KRONIX", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
        Text("FIRST GENERATION", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(28.dp))
        Surface(color = Panel, shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Text(
                    when {
                        isForgot -> "Восстановление пароля"
                        isRegister -> "Создать аккаунт"
                        else -> "Вход в KRONIX"
                    },
                    color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Аккаунт KRONIX с подтверждением электронной почты.",
                    color = Muted, fontSize = 13.sp
                )
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; error = ""; info = "" },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Электронная почта") },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Cyan, unfocusedBorderColor = Muted.copy(alpha = .35f),
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White
                    )
                )
                if (!isForgot) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; error = ""; info = "" },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Пароль") },
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Cyan, unfocusedBorderColor = Muted.copy(alpha = .35f),
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White
                        )
                    )
                }
                if (error.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(error, color = Color(0xFFFF8A80), fontSize = 12.sp)
                }
                if (info.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(info, color = Cyan, fontSize = 12.sp)
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        error = ""
                        info = ""
                        val cleanEmail = email.trim()
                        if (cleanEmail.isBlank() || (!isForgot && password.length < 6)) {
                            error = if (cleanEmail.isBlank()) "Введи адрес электронной почты."
                            else "Пароль должен содержать не менее 6 символов."
                        } else {
                            busy = true
                            when {
                                isForgot -> auth.sendPasswordResetEmail(cleanEmail)
                                    .addOnCompleteListener { task ->
                                        busy = false
                                        if (task.isSuccessful) info = "Письмо для сброса пароля отправлено."
                                        else error = task.exception?.localizedMessage ?: "Не удалось отправить письмо."
                                    }
                                isRegister -> auth.createUserWithEmailAndPassword(cleanEmail, password)
                                    .addOnCompleteListener { task ->
                                        if (task.isSuccessful) {
                                            task.result.user?.sendEmailVerification()
                                                ?.addOnCompleteListener { verifyTask ->
                                                    busy = false
                                                    auth.signOut()
                                                    if (verifyTask.isSuccessful) {
                                                        info = "Аккаунт создан. Подтверди почту по ссылке из письма, затем войди."
                                                    } else {
                                                        error = verifyTask.exception?.localizedMessage ?: "Аккаунт создан, но письмо не отправлено. Попробуй войти ещё раз."
                                                    }
                                                }
                                        } else {
                                            busy = false
                                            error = task.exception?.localizedMessage ?: "Не удалось создать аккаунт."
                                        }
                                    }
                                else -> auth.signInWithEmailAndPassword(cleanEmail, password)
                                    .addOnCompleteListener { task ->
                                        busy = false
                                        if (task.isSuccessful) {
                                            val signedIn = task.result.user
                                            if (signedIn?.isEmailVerified == true) {
                                                info = "Вход выполнен."
                                            } else {
                                                signedIn?.sendEmailVerification()?.addOnCompleteListener {
                                                    auth.signOut()
                                                    info = "Сначала подтверди почту. Мы отправили письмо повторно."
                                                } ?: run {
                                                    auth.signOut()
                                                    error = "Не удалось проверить аккаунт. Попробуй ещё раз."
                                                }
                                            }
                                        } else {
                                            error = task.exception?.localizedMessage ?: "Не удалось войти."
                                        }
                                    }
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        if (busy) "Подожди…" else when {
                            isForgot -> "Отправить письмо"
                            isRegister -> "Зарегистрироваться"
                            else -> "Войти"
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = {
                        isForgot = !isForgot
                        isRegister = false
                        error = ""; info = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isForgot) "Назад ко входу" else "Забыл пароль?")
                }
                if (!isForgot) {
                    TextButton(
                        onClick = {
                            isRegister = !isRegister
                            error = ""; info = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isRegister) "Уже есть аккаунт? Войти" else "Создать новый аккаунт")
                    }
                }
            }
        }
    }
}

@Composable
fun KronixHome(onSignOut: () -> Unit) {
    val context = LocalContext.current
    val ai = remember(context) { LocalAiManager(context) }
    val aiState by ai.engine.state.collectAsState()
    val scope = rememberCoroutineScope()

    var prompt by remember { mutableStateOf("") }
    var webAddress by remember { mutableStateOf("https://www.google.com") }
    var messages by remember {
        mutableStateOf(listOf("Привет! Я KRONIX. Скачай локальную модель, чтобы включить мой собственный ИИ."))
    }
    var hasModel by remember { mutableStateOf(ai.hasModel) }
    var downloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableIntStateOf(0) }
    var loadingModel by remember { mutableStateOf(false) }
    var aiError by remember { mutableStateOf("") }

    val modelReady = aiState is InferenceEngine.State.ModelReady

    LaunchedEffect(aiState, hasModel) {
        if (hasModel && aiState is InferenceEngine.State.Initialized && !loadingModel) {
            loadingModel = true
            aiError = ""
            try {
                ai.loadModel()
            } catch (error: Exception) {
                aiError = error.localizedMessage ?: "Не удалось загрузить модель."
            } finally {
                loadingModel = false
            }
        }
    }

    Column(Modifier.fillMaxSize().background(Night).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).background(Cyan.copy(alpha = .14f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) { Text("K", color = Cyan, fontSize = 25.sp, fontWeight = FontWeight.Black) }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("KRONIX", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("1 GEN · LOCAL AI", color = Muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onSignOut) { Text("Выйти") }
        }
        Spacer(Modifier.height(14.dp))

        Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("МОЗГ KRONIX", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text(
                        when {
                            modelReady -> "РАБОТАЕТ OFFLINE"
                            loadingModel -> "ЗАГРУЗКА МОДЕЛИ"
                            downloading -> "СКАЧИВАНИЕ"
                            hasModel -> "МОДЕЛЬ НАЙДЕНА"
                            else -> "НЕ УСТАНОВЛЕН"
                        },
                        color = if (modelReady) Color(0xFF75E6A3) else Muted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(7.dp))
                Text("Qwen3 1.7B · Q4_K_M · около 1,28 ГБ", color = Color.White, fontSize = 14.sp)
                if (downloading) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { downloadProgress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = Cyan,
                        trackColor = Night
                    )
                    Text("$downloadProgress%", color = Muted, fontSize = 11.sp)
                }
                if (!hasModel && !downloading) {
                    Spacer(Modifier.height(8.dp))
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
                                } catch (error: Exception) {
                                    aiError = error.localizedMessage ?: "Ошибка скачивания модели."
                                } finally {
                                    downloading = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(13.dp),
                        enabled = !downloading
                    ) { Text("Скачать мозг KRONIX") }
                }
                if (loadingModel) {
                    Spacer(Modifier.height(6.dp))
                    Text("Загружаю модель в память телефона…", color = Muted, fontSize = 11.sp)
                }
                if (aiError.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(aiError, color = Color(0xFFFF8A80), fontSize = 11.sp)
                }
                if (modelReady) {
                    Spacer(Modifier.height(5.dp))
                    Text("Локальный ИИ готов отвечать без интернета.", color = Color(0xFF75E6A3), fontSize = 11.sp)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Text("ОТКРЫТЬ САЙТ В БРАУЗЕРЕ", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = webAddress,
                    onValueChange = { webAddress = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Адрес сайта") },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Cyan, unfocusedBorderColor = Muted.copy(alpha = .35f),
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White
                    )
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val raw = webAddress.trim()
                        if (raw.isNotEmpty()) {
                            val normalized = if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "https://$raw"
                            runCatching {
                                val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
                                context.startActivity(Intent.createChooser(viewIntent, "Выбери браузер"))
                            }.onFailure {
                                messages = messages + "KRONIX: Не удалось открыть ссылку. Проверь адрес и наличие браузера."
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Выбрать браузер и открыть") }
            }
        }

        Spacer(Modifier.height(12.dp))
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages.size) { index ->
                Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
                    Text(messages[index], Modifier.padding(14.dp), color = Color.White, fontSize = 14.sp)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Напиши Крониксу…", color = Muted) },
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Cyan, unfocusedBorderColor = Panel,
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                )
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    val question = prompt.trim()
                    if (question.isNotEmpty()) {
                        messages = messages + "Ты: $question"
                        prompt = ""
                        if (modelReady) {
                            messages = messages + "KRONIX: "
                            val answerIndex = messages.lastIndex
                            scope.launch {
                                try {
                                    val answer = StringBuilder()
                                    ai.answer(question).collect { token ->
                                        answer.append(token)
                                        messages = messages.toMutableList().also {
                                            it[answerIndex] = "KRONIX: $answer"
                                        }
                                    }
                                } catch (error: Exception) {
                                    messages = messages + "KRONIX: Ошибка генерации: ${error.localizedMessage ?: "попробуй ещё раз"}"
                                }
                            }
                        } else {
                            messages = messages + "KRONIX: Сначала скачай и загрузи мою локальную модель в блоке «Мозг KRONIX»."
                        }
                    }
                },
                enabled = !downloading && !loadingModel,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp)
            ) { Text("➤") }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "После установки модели обычный чат работает на телефоне без облачного ИИ.",
            color = Muted, fontSize = 10.sp
        )
    }
}
