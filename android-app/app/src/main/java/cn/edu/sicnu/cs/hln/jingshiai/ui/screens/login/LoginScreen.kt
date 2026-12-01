package cn.edu.sicnu.cs.hln.jingshiai.ui.screens.login

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.GreenPrimary
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.PageBackground
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextSecondary

@Composable
fun LoginScreen(
    state: AuthUiState,
    onLogin: (username: String, password: String) -> Unit,
    onClearError: () -> Unit,
    onLoginHandled: () -> Unit,
    onLoginSuccess: () -> Unit,
    onOpenRegister: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    // 本地校验错误优先展示，其次是网络返回的错误
    val errorMessage = localError ?: state.errorMessage

    LaunchedEffect(state.loginResult) {
        if (state.loginResult != null) {
            Toast.makeText(
                context,
                state.loginMessage ?: "登录成功",
                Toast.LENGTH_SHORT
            ).show()
            onLoginHandled()
            onLoginSuccess()
        }
    }

    fun submit() {
        val error = validateLogin(username, password)
        localError = error
        if (error == null) {
            onLogin(username.trim(), password)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PageBackground)
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 24.dp)
    ) {
        AuthTopBar(title = "登录", onBack = onBack)

        Spacer(Modifier.height(26.dp))
        AuthBrand(
            title = "欢迎回来",
            subtitle = "登录后可保存识别记录与游戏成绩"
        )

        Spacer(Modifier.height(26.dp))
        AuthCard {
            AuthTextField(
                label = "用户名",
                value = username,
                onValueChange = {
                    username = it
                    localError = null
                    onClearError()
                },
                placeholder = "请输入用户名",
                enabled = !state.isLoading
            )

            Spacer(Modifier.height(16.dp))
            AuthTextField(
                label = "密码",
                value = password,
                onValueChange = {
                    password = it
                    localError = null
                    onClearError()
                },
                placeholder = "请输入密码",
                isPassword = true,
                enabled = !state.isLoading,
                imeAction = ImeAction.Done
            )

            if (errorMessage != null) {
                Spacer(Modifier.height(14.dp))
                AuthErrorBanner(errorMessage)
            }

            Spacer(Modifier.height(20.dp))
            AuthPrimaryButton(
                text = "登录",
                loading = state.isLoading,
                onClick = { submit() }
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "还没有账号？",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            TextButton(onClick = onOpenRegister, enabled = !state.isLoading) {
                Text(
                    text = "立即注册",
                    style = MaterialTheme.typography.labelLarge,
                    color = GreenPrimary
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        AuthFooter()
    }
}

// 登录页本地校验，不依赖后端
private fun validateLogin(username: String, password: String): String? = when {
    username.isBlank() -> "请输入用户名"
    username.trim().length < 3 -> "用户名至少需要 3 个字符"
    password.isBlank() -> "请输入密码"
    password.length < 6 -> "密码至少需要 6 个字符"
    else -> null
}
