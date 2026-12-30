package com.example.budget.ui.theme

import androidx.compose.ui.graphics.Color

/** Single accent colour used for selected states, primary actions and the raised add button. */
val AccentYellow = Color(0xFFFFD54F)

/** Darker stop of the accent gradient in the dark theme. */
val AccentYellowGradientEnd = Color(0xFFFFA000)

/** Light-theme accent: darker amber so text and icons stay readable on light surfaces. */
val AccentAmberLight = Color(0xFFA05E00)

/** Darker stop of the accent gradient in the light theme. */
val AccentAmberLightGradientEnd = Color(0xFF7A4500)

/** Content colour placed on top of [AccentYellow]. */
val OnAccentDark = Color(0xFF1A1A1A)

/** Selected segment fill in the Entry screen type switch. */
val SegmentSelected = Color(0xFFFFFFFF)

val BackgroundDark = Color(0xFF121212)
val SurfaceDark = Color(0xFF1E1E1E)
val SurfaceVariantDark = Color(0xFF2A2A2A)
val OnBackgroundDark = Color(0xFFECECEC)
val OnSurfaceVariantDark = Color(0xFF9E9E9E)
val OutlineDark = Color(0xFF3A3A3A)

val BackgroundLight = Color(0xFFF7F7F5)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFEDEDEB)
val OnBackgroundLight = Color(0xFF1A1A1A)
val OnSurfaceVariantLight = Color(0xFF5F5F5F)
val OutlineLight = Color(0xFFCACACA)

/** Signed-amount colours: expenses are red, income is green. Never the only signal. */
val ExpenseAmountDark = Color(0xFFFF6B6B)
val IncomeAmountDark = Color(0xFF66BB6A)
val ExpenseAmountLight = Color(0xFFD32F2F)
val IncomeAmountLight = Color(0xFF2E7D32)
