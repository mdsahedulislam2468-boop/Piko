package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.localization.LocalPikoStrings
import com.example.localization.stringsFor
import com.example.model.PikoLanguage
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreatePostScreen
import com.example.ui.theme.PikoTheme
import com.example.ui.viewmodel.AiGenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PikoRobolectricUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `auth screen switches between English and Bengali dynamically`() {
        var lang by mutableStateOf(PikoLanguage.EN)
        composeRule.setContent {
            PikoTheme {
                CompositionLocalProvider(LocalPikoStrings provides stringsFor(lang)) {
                    AuthScreen(
                        currentLanguage = lang,
                        onLanguageChange = { lang = it },
                        onAuthSuccess = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Continue with Google").assertIsDisplayed()

        composeRule.onNodeWithTag("auth_lang_bn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Google দিয়ে শুরু করুন").assertIsDisplayed()
    }

    @Test
    fun `create post screen shows live validation warning for YouTube without video`() {
        composeRule.setContent {
            PikoTheme {
                CompositionLocalProvider(LocalPikoStrings provides stringsFor(PikoLanguage.EN)) {
                    CreatePostScreen(
                        editingPost = null,
                        defaultTimezone = "Asia/Dhaka",
                        language = PikoLanguage.EN,
                        aiState = AiGenState.Idle,
                        onResetAiState = {},
                        onGenerateAi = { _, _, _, _ -> },
                        onSaveOrSchedule = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                        onDeletePost = {},
                        onCancelEdit = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("platform_chip_youtube").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("validation_issue_youtube").assertIsDisplayed()
    }
}
