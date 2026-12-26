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
    var prompt by remember { mutableStateOf("") }
    var webAddress by remember { mutableStateOf("https://www.google.com") }
    var messages by remember {
        mutableStateOf(listOf("KRONIX запущен. Браузер можно открыть через системный выбор приложений. ИИ и веб-поиск ещё подключаются."))
    }
    val context = LocalContext.current

    Column(Modifier.fillMaxSize().background(Night).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).background(Cyan.copy(alpha = .14f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) { Text("K", color = Cyan, fontSize = 25.sp, fontWeight = FontWeight.Black) }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("KRONIX", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("FIRST GENERATION · ONLINE TOOLS", color = Muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onSignOut) { Text("Выйти") }
        }
        Spacer(Modifier.height(22.dp))
        Text("Привет. Я Кроникс.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Интернет-инструменты и браузеры будут доступны из приложения.", color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(16.dp))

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
                Text(
                    "Chrome, Firefox, Opera, Яндекс Браузер и другие установленные приложения появятся, если Android поддерживает открытие ссылки.",
                    color = Muted, fontSize = 10.sp
                )
            }
        }

        Spacer(Modifier.height(14.dp))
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
                value = prompt, onValueChange = { prompt = it },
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
                    if (prompt.isNotBlank()) {
                        messages = messages + "Ты: $prompt" + "KRONIX: Мой ИИ-движок и онлайн-поиск ещё не подключены. Пока работает интерфейсный прототип."
                        prompt = ""
                    }
                },
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp)
            ) { Text("➤") }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Браузер открывается через Android; чтение вкладок и управление ими потребуют отдельной интеграции.",
            color = Muted, fontSize = 10.sp
        )
    }
}