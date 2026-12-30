package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode
import com.example.ui.ActionState
import com.example.ui.theme.NawashefTheme

// ---------------------------------------------------------------------------
// Login Entry Previews — Both Themes (Dark Glass & Light)
// ---------------------------------------------------------------------------

@Preview(name = "1. Login - Dark Glass", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun PreviewProtoLoginDark() {
    NawashefTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ARABIC, userReducedMotion = true) {
        LoginGateScreen(
            themeMode = ThemeMode.DARK, language = AppLanguage.ARABIC,
            actionState = ActionState.Idle,
            onBack = {}, onThemeChange = {}, onLanguageChange = {},
            onGoogleSignIn = {}, onContinueAsGuest = {}
        )
    }
}

@Preview(name = "6. Login - Light", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun PreviewProtoLoginFresh() {
    NawashefTheme(themeMode = ThemeMode.LIGHT, language = AppLanguage.ARABIC, userReducedMotion = true) {
        LoginGateScreen(
            themeMode = ThemeMode.LIGHT, language = AppLanguage.ARABIC,
            actionState = ActionState.Idle,
            onBack = {}, onThemeChange = {}, onLanguageChange = {},
            onGoogleSignIn = {}, onContinueAsGuest = {}
        )
    }
}
