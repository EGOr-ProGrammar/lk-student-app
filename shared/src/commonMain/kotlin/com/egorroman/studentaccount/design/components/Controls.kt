package com.egorroman.studentaccount.design.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.Modifier
import com.egorroman.studentaccount.design.Orange
import com.egorroman.studentaccount.design.Tokens

@Composable
fun AppTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    OutlinedTextField(
        state = state, label = { Text(label) }, modifier = modifier,
        lineLimits = TextFieldLineLimits.SingleLine,
        enabled = enabled,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        isError = error != null,
        supportingText = error?.let { message -> { Text(message) } },
        shape = RoundedCornerShape(Tokens.fieldRadius),
    )
}

@Composable
fun AppButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, busy: Boolean = false, icon: DrawableResource? = null) {
    Button(onClick = onClick, modifier = modifier.heightIn(min = Tokens.touch), enabled = !busy) {
        if (busy) {
            CircularProgressIndicator(modifier = Modifier.size(Tokens.gap), color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(Tokens.small))
        }
        if (!busy && icon != null) {
            Icon(painterResource(icon), contentDescription = null)
            Spacer(Modifier.width(Tokens.small))
        }
        Text(label)
    }
}

@Composable
fun LessonCard(title: String, time: String, place: String, teacher: String, featured: Boolean, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (featured) Tokens.featuredCardRadius else Tokens.cardRadius),
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (featured) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(Modifier.padding(Tokens.screen), verticalArrangement = Arrangement.spacedBy(Tokens.small)) {
            if (featured) HorizontalDivider(modifier = Modifier.width(Tokens.section), color = Orange)
            Text(time, style = if (featured) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleMedium)
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(place, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(teacher, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun StatePane(message: String, modifier: Modifier = Modifier, retry: (() -> Unit)? = null) {
    Column(modifier.padding(Tokens.screen), verticalArrangement = Arrangement.spacedBy(Tokens.gap)) {
        Text(message, style = MaterialTheme.typography.bodyLarge)
        if (retry != null) AppButton("Повторить загрузку", retry)
    }
}

@Composable
fun PickerField(
    label: String,
    value: String,
    icon: DrawableResource,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = Tokens.touch),
        enabled = enabled,
        shape = RoundedCornerShape(Tokens.fieldRadius),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.align(Alignment.CenterVertically))
    }
}
