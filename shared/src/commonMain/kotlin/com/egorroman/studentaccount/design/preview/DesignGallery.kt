package com.egorroman.studentaccount.design.preview

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.egorroman.studentaccount.design.StudentTheme
import com.egorroman.studentaccount.design.Tokens
import com.egorroman.studentaccount.design.components.*
import studentaccount.shared.generated.resources.*

@Preview
@Composable
private fun LightGallery() = DesignGallery(false)

@Preview
@Composable
private fun DarkGallery() = DesignGallery(true)

@Composable
private fun DesignGallery(dark: Boolean) {
    StudentTheme(dark) {
        Surface {
            Column(Modifier.padding(Tokens.screen), verticalArrangement = Arrangement.spacedBy(Tokens.gap)) {
                LessonCard("Методы разработки мобильных приложений", "09:05–10:40", "ауд. 318", "Иван Петров", true, {})
                AppTextField(rememberTextFieldState(), "Логин", error = "Введите логин")
                PickerField("Семестр", "Осень 2026", Res.drawable.symbol_arrow_forward, onClick = {})
                AppButton("Войти", {}, busy = true)
            }
        }
    }
}
