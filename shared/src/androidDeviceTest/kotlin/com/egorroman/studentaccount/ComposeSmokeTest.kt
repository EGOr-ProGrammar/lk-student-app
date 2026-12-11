package com.egorroman.studentaccount

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ComposeSmokeTest {
    @Test
    fun navigationRendersStateBasedMaterialField() = runComposeUiTest {
        setContent {
            MaterialTheme {
                NavDisplay(
                    backStack = listOf("login"),
                    onBack = {},
                    entryProvider = { key ->
                        NavEntry(key) {
                            OutlinedTextField(
                                state = rememberTextFieldState(),
                                modifier = Modifier.testTag("login"),
                            )
                        }
                    },
                )
            }
        }

        onNodeWithTag("login").performTextInput("student")
        onNodeWithTag("login").assertTextContains("student")
    }
}