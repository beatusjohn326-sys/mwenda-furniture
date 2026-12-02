package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.data.firestore.AppDistributionConfig
import com.example.localization.AppLanguage
import com.example.localization.LocalAppStrings
import com.example.localization.SwahiliStrings
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.screens.CustomerAccountScreen
import com.example.ui.theme.MwendaTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CustomerAccountScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val adminProfile = UserProfile(
        uid = "admin-uid",
        displayName = "Fundi Mwenda",
        email = "beatusjohn326@gmail.com",
        role = UserRole.ADMIN
    )

    @Test
    fun `admin dashboard button displays full Swahili label cleanly on compact 320dp screen`() {
        var clicked = false
        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides SwahiliStrings) {
                MwendaTheme {
                    Box(modifier = Modifier.width(320.dp)) {
                        CustomerAccountScreen(
                            userProfile = adminProfile,
                            userRole = UserRole.ADMIN,
                            isAuthBusy = false,
                            authError = null,
                            favoriteProducts = emptyList(),
                            currentLanguage = AppLanguage.SWAHILI,
                            darkModeOverride = false,
                            appDistributionConfig = AppDistributionConfig(),
                            isUpdateAvailable = false,
                            onSignInWithGoogle = {},
                            onSignOut = {},
                            onSaveProfile = { _, _, _, _, _ -> },
                            onSetLanguage = {},
                            onSetDarkMode = {},
                            onSelectProduct = {},
                            onOpenChatSupport = {},
                            onOpenAdminDashboard = { clicked = true }
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_admin_dashboard_btn")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Fungua Dashibodi ya Admin")
            .assertIsDisplayed()
            .performClick()
        assertTrue(clicked)
    }

    @Test
    fun `admin dashboard and sign out buttons render side by side cleanly on 800dp tablet width`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides SwahiliStrings) {
                MwendaTheme {
                    Box(modifier = Modifier.width(800.dp)) {
                        CustomerAccountScreen(
                            userProfile = adminProfile,
                            userRole = UserRole.ADMIN,
                            isAuthBusy = false,
                            authError = null,
                            favoriteProducts = emptyList(),
                            currentLanguage = AppLanguage.SWAHILI,
                            darkModeOverride = false,
                            appDistributionConfig = AppDistributionConfig(),
                            isUpdateAvailable = false,
                            onSignInWithGoogle = {},
                            onSignOut = {},
                            onSaveProfile = { _, _, _, _, _ -> },
                            onSetLanguage = {},
                            onSetDarkMode = {},
                            onSelectProduct = {},
                            onOpenChatSupport = {},
                            onOpenAdminDashboard = {}
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_admin_dashboard_btn")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Fungua Dashibodi ya Admin")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("customer_signout_btn")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }
}
