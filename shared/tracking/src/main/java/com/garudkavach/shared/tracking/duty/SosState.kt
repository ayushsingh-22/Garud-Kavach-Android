package com.garudkavach.shared.tracking.duty

/**
 * Arm/confirm/send state machine for the guard SOS button — mirrors the Guard PWA's
 * double-tap safety UX (`Dashboard.jsx`): first tap arms (with a countdown to auto-cancel),
 * a second tap within the window confirms and sends.
 */
sealed interface SosState {
    data object Idle : SosState
    data class Armed(val secondsRemaining: Int) : SosState
    data object Sending : SosState
    data object Sent : SosState
}

internal const val SOS_ARM_WINDOW_SECONDS = 5
