package com.example.tomatofocus.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tomatofocus.R
import com.example.tomatofocus.data.AuthManager
import kotlinx.coroutines.delay

/** 认证根界面：先绽放两朵番茄花（登录 / 注册），点击后进入对应表单 */
@Composable
fun AuthScreen(onLoggedIn: () -> Unit) {
    var mode by remember { mutableStateOf(AuthMode.SELECT) }
    Box(Modifier.fillMaxSize()) {
        when (mode) {
            AuthMode.SELECT -> FlowerGate(
                onLogin = { mode = AuthMode.LOGIN },
                onRegister = { mode = AuthMode.REGISTER }
            )
            AuthMode.LOGIN -> {
                // 登录表单背景：红番茄在前
                TomatoGrowthBackground(
                    frontIsRed = true,
                    onSelectRed = {},
                    onSelectGreen = {}
                )
                LoginScreen(
                    onLoggedIn = onLoggedIn,
                    onGoRegister = { mode = AuthMode.REGISTER }
                )
            }
            AuthMode.REGISTER -> {
                // 注册表单背景：青番茄在前
                TomatoGrowthBackground(
                    frontIsRed = false,
                    onSelectRed = {},
                    onSelectGreen = {}
                )
                RegisterScreen(
                    onRegistered = onLoggedIn,
                    onGoLogin = { mode = AuthMode.LOGIN }
                )
            }
        }
    }
}

private enum class AuthMode { SELECT, LOGIN, REGISTER }

/**
 * 开始页：两朵番茄花依次绽放，左红=登录，右青=注册。
 * 纯纸感背景 + 花名标签，轻点花朵进入对应表单。
 */
@Composable
private fun FlowerGate(
    onLogin: () -> Unit,
    onRegister: () -> Unit
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(150)
        started = true
    }
    val bloomLogin by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "bloomLogin"
    )
    val bloomRegister by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 1000, delayMillis = 380, easing = FastOutSlowInEasing),
        label = "bloomRegister"
    )

    Box(Modifier.fillMaxSize()) {
        PaperBackdrop()

        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "TOMATOFOCUS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 5.sp,
                color = Color(0xFFC23B22)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "一颗番茄，一段专注",
                fontSize = 13.sp,
                letterSpacing = 0.5.sp,
                color = Color(0xFF6B5B50)
            )
            Spacer(Modifier.height(46.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FlowerChoice(
                    drawableRes = R.drawable.flower_login,
                    title = "登录",
                    caption = "回到我的专注",
                    bloom = bloomLogin,
                    onClick = onLogin
                )
                FlowerChoice(
                    drawableRes = R.drawable.flower_register,
                    title = "注册",
                    caption = "创建专注账户",
                    bloom = bloomRegister,
                    onClick = onRegister
                )
            }

            Spacer(Modifier.height(42.dp))
            Text(
                "轻点一朵番茄花开始",
                fontSize = 12.sp,
                color = Color(0xFF6B5B50).copy(alpha = 0.6f)
            )
        }
    }
}

/** 一朵可点击的番茄花：从花苞缓缓绽开，下方带文字标签 */
@Composable
private fun FlowerChoice(
    drawableRes: Int,
    title: String,
    caption: String,
    bloom: Float,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(132.dp)
            .clickable(enabled = bloom > 0.9f, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(132.dp)
                .graphicsLayer {
                    val s = 0.35f + 0.65f * bloom
                    scaleX = s
                    scaleY = s
                    alpha = bloom
                    translationY = (1f - bloom) * 36f
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(drawableRes),
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            title,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.sp,
            color = Color(0xFF2B211C),
            modifier = Modifier.graphicsLayer { alpha = bloom }
        )
        Spacer(Modifier.height(2.dp))
        Text(
            caption,
            fontSize = 11.sp,
            letterSpacing = 0.5.sp,
            color = Color(0xFF6B5B50).copy(alpha = 0.75f),
            modifier = Modifier.graphicsLayer { alpha = bloom }
        )
    }
}

/** 登录界面 */
@Composable
private fun LoginScreen(onLoggedIn: () -> Unit, onGoRegister: () -> Unit) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AuthScaffold(title = "登录", subtitle = "专注，从一颗番茄开始") {
        OutlinedTextField(
            value = username,
            onValueChange = { username = it; error = null },
            label = { Text("用户名") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color.White.copy(alpha = 0.40f),
                focusedContainerColor = Color.White.copy(alpha = 0.62f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.80f),
                focusedBorderColor = Color(0xFFC23B22),
                unfocusedLabelColor = Color(0xFF6B5B50)
            )
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; error = null },
            label = { Text("密码") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color.White.copy(alpha = 0.40f),
                focusedContainerColor = Color.White.copy(alpha = 0.62f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.80f),
                focusedBorderColor = Color(0xFFC23B22),
                unfocusedLabelColor = Color(0xFF6B5B50)
            )
        )
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                error!!,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp
            )
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                when (val r = AuthManager.login(username, password)) {
                    is AuthManager.AuthResult.Success -> {
                        com.example.tomatofocus.data.Store.onUserLoggedIn(r.user.userId)
                        onLoggedIn()
                    }
                    is AuthManager.AuthResult.Failure -> error = r.message
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) { Text("登录", fontSize = 16.sp) }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onGoRegister, modifier = Modifier.fillMaxWidth()) {
            Text("还没有账号？去注册")
        }
    }
}

/** 注册界面 */
@Composable
private fun RegisterScreen(onRegistered: () -> Unit, onGoLogin: () -> Unit) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AuthScaffold(title = "注册", subtitle = "创建你的专注账户") {
        OutlinedTextField(
            value = username,
            onValueChange = { username = it; error = null },
            label = { Text("用户名（3-20 字符）") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color.White.copy(alpha = 0.40f),
                focusedContainerColor = Color.White.copy(alpha = 0.62f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.80f),
                focusedBorderColor = Color(0xFFC23B22),
                unfocusedLabelColor = Color(0xFF6B5B50)
            )
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; error = null },
            label = { Text("密码（至少 6 位）") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color.White.copy(alpha = 0.40f),
                focusedContainerColor = Color.White.copy(alpha = 0.62f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.80f),
                focusedBorderColor = Color(0xFFC23B22),
                unfocusedLabelColor = Color(0xFF6B5B50)
            )
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = confirm,
            onValueChange = { confirm = it; error = null },
            label = { Text("确认密码") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color.White.copy(alpha = 0.40f),
                focusedContainerColor = Color.White.copy(alpha = 0.62f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.80f),
                focusedBorderColor = Color(0xFFC23B22),
                unfocusedLabelColor = Color(0xFF6B5B50)
            )
        )
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                error!!,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp
            )
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                if (password != confirm) {
                    error = "两次密码不一致"
                    return@Button
                }
                when (val r = AuthManager.register(username, password)) {
                    is AuthManager.AuthResult.Success -> {
                        // 注册成功即自动登录，直接进入应用
                        when (val l = AuthManager.login(r.user.username, password)) {
                            is AuthManager.AuthResult.Success -> {
                                com.example.tomatofocus.data.Store.onUserLoggedIn(l.user.userId)
                                onRegistered()
                            }
                            is AuthManager.AuthResult.Failure -> error = l.message
                        }
                    }
                    is AuthManager.AuthResult.Failure -> error = r.message
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) { Text("注册", fontSize = 16.sp) }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onGoLogin, modifier = Modifier.fillMaxWidth()) {
            Text("已有账号？去登录")
        }
    }
}

/** 登录/注册共用的布局容器（透明玻璃表单 + 真实番茄生长背景） */
@Composable
private fun AuthScaffold(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "TOMATOFOCUS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 5.sp,
                color = Color(0xFFC23B22)
            )
            Spacer(Modifier.height(14.dp))
            Text(
                title,
                fontSize = 32.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 2.sp,
                color = Color(0xFF2B211C)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                subtitle,
                fontSize = 13.sp,
                letterSpacing = 0.5.sp,
                color = Color(0xFF6B5B50),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(30.dp))
            // 轻薄玻璃卡片：更透亮，让背景自然透出
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.White.copy(alpha = 0.52f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.72f)),
                shadowElevation = 6.dp
            ) {
                Column(Modifier.padding(22.dp)) { content() }
            }
        }
    }
}
