package com.egorroman.studentaccount.feature.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.egorroman.studentaccount.design.StudentTheme
import com.egorroman.studentaccount.design.Tokens
import com.egorroman.studentaccount.design.components.AppButton
import com.egorroman.studentaccount.design.components.AppTextField
import com.egorroman.studentaccount.domain.result.AppError
import com.egorroman.studentaccount.feature.message
import org.jetbrains.compose.resources.painterResource
import studentaccount.shared.generated.resources.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    state: LoginUiState,
    identifier: TextFieldState,
    password: TextFieldState,
    onSubmit: () -> Unit,
    onReset: () -> Unit,
) {
    val form = Modifier.widthIn(max = 480.dp).fillMaxWidth()
    val fields = (state.error as? AppError.Validation)?.fields.orEmpty()
    var visible by remember { mutableStateOf(false) }
    val passwordFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    if (!state.retryProfile) {
        AppTextField(
            identifier, "Логин", form,
            fields["identifier"]?.let { if (it == "invalid") "Введите логин" else it },
            enabled = !state.busy,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            onKeyboardAction = { passwordFocus.requestFocus() },
        )
        val passwordError = fields["password"]?.let { if (it == "invalid") "Введите пароль" else it }
        OutlinedSecureTextField(
            state = password,
            modifier = form.focusRequester(passwordFocus),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(Tokens.gap),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            onKeyboardAction = { keyboard?.hide(); onSubmit() },
            enabled = !state.busy,
            label = { Text("Пароль") },
            isError = passwordError != null,
            supportingText = passwordError?.let { message -> { Text(message) } },
            textObfuscationMode = if (visible) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
            trailingIcon = {
                IconToggleButton(visible, { visible = it }) {
                    Icon(
                        painterResource(if (visible) Res.drawable.symbol_visibility_off else Res.drawable.symbol_visibility),
                        if (visible) "Скрыть пароль" else "Показать пароль",
                    )
                }
            },
        )
    }
    state.error?.let { Text(it.message(), color = MaterialTheme.colorScheme.error) }
    AppButton(if (state.retryProfile) "Повторить загрузку профиля" else "Войти", onSubmit, form, state.busy)
    if (state.retryProfile) TextButton(onClick = onReset, enabled = !state.busy) { Text("Сменить аккаунт") }
}

@Preview
@Composable
private fun LoginErrorPreview() {
    StudentTheme {
        Column(Modifier.padding(Tokens.screen), verticalArrangement = Arrangement.spacedBy(Tokens.gap)) {
            LoginScreen(LoginUiState(busy = false, error = AppError.Unauthenticated),
                remember { TextFieldState("student") }, remember { TextFieldState() }, {}, {})
        }
    }
}
