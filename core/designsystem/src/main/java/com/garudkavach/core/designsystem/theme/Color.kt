package com.garudkavach.core.designsystem.theme

import androidx.compose.ui.graphics.Color

// Brand — ported from the web dashboards' actual Tailwind utility classes (slate neutrals +
// orange accent), not the unused grayscale shadcn/ui tokens that only style generic primitives
// there. See Garud-Kavach/src/Screens/dashboards/*.jsx and DashboardLayout.jsx active-nav states.
val GkNavy = Color(0xFF1E293B) // slate-800
val GkNavyDark = Color(0xFF0F172A) // slate-900
val GkAmber = Color(0xFFF59E0B) // amber-500 — warning, distinct from the orange brand accent
val BrandOrangeLight = Color(0xFFEA580C) // orange-600
val BrandOrangeDark = Color(0xFFF97316) // orange-500

// Semantic — mirrors the status colors used across the web dashboards
// (SOS/red, on-duty/green, outside-geofence/amber, off-duty/slate)
val StatusSos = Color(0xFFDC2626)
val StatusOnDuty = Color(0xFF16A34A)
val StatusGeofenceBreach = Color(0xFFF59E0B)
val StatusOffDuty = Color(0xFF64748B) // slate-500

val SeverityLow = Color(0xFF3B82F6)
val SeverityMedium = Color(0xFFF59E0B)
val SeverityHigh = Color(0xFFEA580C)
val SeveritySos = StatusSos

// General-purpose categorical accents — used to give metrics, icon badges, and list rows
// visual variety beyond the semantic status/severity colors above, which stay reserved for
// their specific meanings (SOS, on-duty, etc). Not sourced from the web app (which has no
// per-category icon color concept) — kept from the prior design pass for icon/text contrast.
val AccentIndigo = Color(0xFF6366F1)
val AccentTeal = Color(0xFF0D9488)
val AccentViolet = Color(0xFF8B5CF6)
val AccentRose = Color(0xFFE11D48)

/**
 * Full tonal palette for [GarudKavachTheme]'s `ColorScheme` (Customer, HR, Manager, SuperAdmin,
 * Finance, Auth) — every Material 3 role is filled in, derived from the web admin dashboards'
 * slate-neutral + orange-accent palette (`bg-slate-50`, `dark:bg-slate-950`, `orange-600`/
 * `orange-500`, etc.) so the Android app matches Garud-Kavach's actual look instead of a
 * from-scratch scheme.
 */
internal object GkPalette {
    // Light — mirrors bg-slate-50 page / bg-white cards / orange-600 accent
    val primaryLight = BrandOrangeLight
    val onPrimaryLight = Color(0xFFFFFFFF)
    val primaryContainerLight = Color(0xFFFFF7ED) // orange-50
    val onPrimaryContainerLight = Color(0xFFC2410C) // orange-700
    val secondaryLight = Color(0xFF475569) // slate-600
    val onSecondaryLight = Color(0xFFFFFFFF)
    val secondaryContainerLight = Color(0xFFF1F5F9) // slate-100
    val onSecondaryContainerLight = Color(0xFF334155) // slate-700
    val tertiaryLight = GkAmber
    val onTertiaryLight = Color(0xFF3D2E00)
    val tertiaryContainerLight = Color(0xFFFEF3C7) // amber-100
    val onTertiaryContainerLight = Color(0xFF92400E) // amber-800
    val errorLight = StatusSos
    val onErrorLight = Color(0xFFFFFFFF)
    val errorContainerLight = Color(0xFFFEE2E2) // red-100
    val onErrorContainerLight = Color(0xFFB91C1C) // red-700
    val backgroundLight = Color(0xFFF8FAFC) // slate-50
    val onBackgroundLight = Color(0xFF0F172A) // slate-900
    val surfaceLight = Color(0xFFFFFFFF) // cards are white on a slate-50 page
    val onSurfaceLight = Color(0xFF0F172A) // slate-900
    val surfaceVariantLight = Color(0xFFF1F5F9) // slate-100
    val onSurfaceVariantLight = Color(0xFF64748B) // slate-500
    val outlineLight = Color(0xFFCBD5E1) // slate-300
    val outlineVariantLight = Color(0xFFE2E8F0) // slate-200
    val inverseSurfaceLight = Color(0xFF1E293B)
    val inverseOnSurfaceLight = Color(0xFFF1F5F9)
    val inversePrimaryLight = Color(0xFFFDBA74) // orange-300
    val surfaceContainerLowestLight = Color(0xFFFFFFFF)
    val surfaceContainerLowLight = Color(0xFFF8FAFC) // slate-50
    val surfaceContainerLight = Color(0xFFF1F5F9) // slate-100
    val surfaceContainerHighLight = Color(0xFFE2E8F0) // slate-200
    val surfaceContainerHighestLight = Color(0xFFCBD5E1) // slate-300
    val surfaceBrightLight = Color(0xFFFFFFFF)
    val surfaceDimLight = Color(0xFFE2E8F0)

    // Dark — mirrors dark:bg-slate-950 page / dark:bg-slate-900 cards / orange-500 accent
    val primaryDark = BrandOrangeDark
    val onPrimaryDark = Color(0xFFFFFFFF)
    val primaryContainerDark = Color(0xFF431407) // orange-950
    val onPrimaryContainerDark = Color(0xFFFB923C) // orange-400
    val secondaryDark = Color(0xFFCBD5E1) // slate-300
    val onSecondaryDark = Color(0xFF0F172A)
    val secondaryContainerDark = Color(0xFF1E293B) // slate-800
    val onSecondaryContainerDark = Color(0xFFE2E8F0) // slate-200
    val tertiaryDark = Color(0xFFFBBF24) // amber-400
    val onTertiaryDark = Color(0xFF422006)
    val tertiaryContainerDark = Color(0xFF451A03) // amber-950
    val onTertiaryContainerDark = Color(0xFFFCD34D) // amber-300
    val errorDark = Color(0xFFF87171) // red-400
    val onErrorDark = Color(0xFF450A0A)
    val errorContainerDark = Color(0xFF450A0A) // red-950
    val onErrorContainerDark = Color(0xFFFCA5A5) // red-300
    val backgroundDark = Color(0xFF020617) // slate-950
    val onBackgroundDark = Color(0xFFF8FAFC) // slate-50
    val surfaceDark = Color(0xFF0F172A) // slate-900
    val onSurfaceDark = Color(0xFFF8FAFC) // slate-50
    val surfaceVariantDark = Color(0xFF1E293B) // slate-800
    val onSurfaceVariantDark = Color(0xFF94A3B8) // slate-400
    val outlineDark = Color(0xFF334155) // slate-700
    val outlineVariantDark = Color(0xFF1E293B) // slate-800
    val inverseSurfaceDark = Color(0xFFF1F5F9)
    val inverseOnSurfaceDark = Color(0xFF1E293B)
    val inversePrimaryDark = BrandOrangeLight
    val surfaceContainerLowestDark = Color(0xFF020617) // slate-950
    val surfaceContainerLowDark = Color(0xFF0B1220)
    val surfaceContainerDark = Color(0xFF1E293B) // slate-800
    val surfaceContainerHighDark = Color(0xFF334155) // slate-700
    val surfaceContainerHighestDark = Color(0xFF475569) // slate-600
    val surfaceBrightDark = Color(0xFF334155)
    val surfaceDimDark = Color(0xFF020617)
}

/**
 * Full tonal palette for [GarudKavachGuardTheme] — the Guard role's own mobile PWA
 * (Garud-Kavach-Guard) uses a distinct blue accent and dark-first neutral scale, kept separate
 * from the orange-branded admin dashboards it's ported alongside. Values match the PWA's CSS
 * custom properties (`src/index.css`, `[data-theme="dark"|"light"]`) exactly.
 */
internal object GkGuardPalette {
    // Light — --bg:#f1f5f9 --surface:#fff --accent:#2563eb
    val primaryLight = Color(0xFF2563EB)
    val onPrimaryLight = Color(0xFFFFFFFF)
    val primaryContainerLight = Color(0xFFE7EEFC) // accent-soft, approximated solid
    val onPrimaryContainerLight = Color(0xFF1D4ED8) // accent-hover
    val secondaryLight = Color(0xFF475569)
    val onSecondaryLight = Color(0xFFFFFFFF)
    val secondaryContainerLight = Color(0xFFE2E8F0) // --surface2
    val onSecondaryContainerLight = Color(0xFF334155)
    val tertiaryLight = Color(0xFFD97706) // --warning light
    val onTertiaryLight = Color(0xFF422006)
    val tertiaryContainerLight = Color(0xFFFEF3C7)
    val onTertiaryContainerLight = Color(0xFF92400E)
    val errorLight = Color(0xFFDC2626) // --danger light
    val onErrorLight = Color(0xFFFFFFFF)
    val errorContainerLight = Color(0xFFFEE2E2)
    val onErrorContainerLight = Color(0xFFB91C1C)
    val backgroundLight = Color(0xFFF1F5F9) // --bg
    val onBackgroundLight = Color(0xFF0F172A) // --text
    val surfaceLight = Color(0xFFFFFFFF) // --surface
    val onSurfaceLight = Color(0xFF0F172A)
    val surfaceVariantLight = Color(0xFFE2E8F0) // --surface2
    val onSurfaceVariantLight = Color(0xFF64748B) // --text-muted
    val outlineLight = Color(0xFFCBD5E1) // --border
    val outlineVariantLight = Color(0xFFE2E8F0)
    val inverseSurfaceLight = Color(0xFF1E293B)
    val inverseOnSurfaceLight = Color(0xFFF1F5F9)
    val inversePrimaryLight = Color(0xFF93C5FD)
    val surfaceContainerLowestLight = Color(0xFFFFFFFF)
    val surfaceContainerLowLight = Color(0xFFF8FAFC)
    val surfaceContainerLight = Color(0xFFF1F5F9)
    val surfaceContainerHighLight = Color(0xFFE2E8F0)
    val surfaceContainerHighestLight = Color(0xFFCBD5E1)
    val surfaceBrightLight = Color(0xFFFFFFFF)
    val surfaceDimLight = Color(0xFFE2E8F0)

    // Dark (default theme for the Guard PWA) — --bg:#0f172a --surface:#1e293b --accent:#3b82f6
    val primaryDark = Color(0xFF3B82F6)
    val onPrimaryDark = Color(0xFFFFFFFF)
    val primaryContainerDark = Color(0xFF1E3A5F) // accent-soft, approximated solid
    val onPrimaryContainerDark = Color(0xFF93C5FD) // blue-300
    val secondaryDark = Color(0xFFCBD5E1)
    val onSecondaryDark = Color(0xFF0F172A)
    val secondaryContainerDark = Color(0xFF334155) // --surface2 dark
    val onSecondaryContainerDark = Color(0xFFE2E8F0)
    val tertiaryDark = Color(0xFFF59E0B) // --warning dark
    val onTertiaryDark = Color(0xFF422006)
    val tertiaryContainerDark = Color(0xFF451A03)
    val onTertiaryContainerDark = Color(0xFFFCD34D)
    val errorDark = Color(0xFFEF4444) // --danger dark
    val onErrorDark = Color(0xFFFFFFFF)
    val errorContainerDark = Color(0xFF450A0A)
    val onErrorContainerDark = Color(0xFFFCA5A5)
    val backgroundDark = Color(0xFF0F172A) // --bg
    val onBackgroundDark = Color(0xFFF1F5F9) // --text
    val surfaceDark = Color(0xFF1E293B) // --surface
    val onSurfaceDark = Color(0xFFF1F5F9)
    val surfaceVariantDark = Color(0xFF334155) // --surface2
    val onSurfaceVariantDark = Color(0xFF94A3B8) // --text-muted
    val outlineDark = Color(0xFF334155) // --border
    val outlineVariantDark = Color(0xFF1E293B)
    val inverseSurfaceDark = Color(0xFFF1F5F9)
    val inverseOnSurfaceDark = Color(0xFF1E293B)
    val inversePrimaryDark = Color(0xFF2563EB)
    val surfaceContainerLowestDark = Color(0xFF0F172A)
    val surfaceContainerLowDark = Color(0xFF16202F)
    val surfaceContainerDark = Color(0xFF1E293B)
    val surfaceContainerHighDark = Color(0xFF334155)
    val surfaceContainerHighestDark = Color(0xFF475569)
    val surfaceBrightDark = Color(0xFF334155)
    val surfaceDimDark = Color(0xFF0F172A)
}
