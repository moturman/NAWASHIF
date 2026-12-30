package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Legacy color aliases delegating directly to the unified [NawashefPalette] in Theme.kt.
 * Keeps existing screens compiling cleanly while Theme.kt remains the single source of truth.
 */
val NavyBlue: Color = NawashefPalette.LightTextPrimary
val DeepNavy: Color = NawashefPalette.DarkBackground
val MidnightNavy: Color = NawashefPalette.DarkCard
val PrimaryBlue: Color = NawashefPalette.ButtonPrimary
val TurquoiseAccent: Color = NawashefPalette.ChartGreen
val TurquoiseBright: Color = NawashefPalette.DarkAccent
val SkyBlue: Color = NawashefPalette.DarkAccent
val IceBlue: Color = NawashefPalette.LightBackground
val AppBackgroundLight: Color = NawashefPalette.LightBackground
val ArcticSurfaceSoft: Color = NawashefPalette.LightCard
val ArcticBorder: Color = NawashefPalette.LightBorder
val PureWhite: Color = NawashefPalette.LightCard
val SuccessGreen: Color = NawashefPalette.SuccessLight
val SuccessMint: Color = NawashefPalette.ChartGreen
val DarkText: Color = NawashefPalette.LightTextPrimary
val SecondaryText: Color = NawashefPalette.LightTextSecondary
val SecondaryTextDark: Color = NawashefPalette.DarkTextSecondary

val WarningAmber: Color = NawashefPalette.WarningLight
val ErrorCoral: Color = NawashefPalette.ErrorLight
val GoldPremium: Color = NawashefPalette.DarkGold

val LightGlassSurface: Color = NawashefPalette.LightCard
val LightGlassSurfaceElevated: Color = NawashefPalette.LightCard
val LightGlassBorderTop: Color = NawashefPalette.LightBorder
val LightGlassBorderBottom: Color = NawashefPalette.LightBorder

val DarkGlassSurface: Color = NawashefPalette.DarkCard
val DarkGlassSurfaceElevated: Color = NawashefPalette.DarkCard
val DarkGlassBorderTop: Color = NawashefPalette.DarkBorder
val DarkGlassBorderBottom: Color = NawashefPalette.DarkBorder
