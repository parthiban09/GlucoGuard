package com.glucoguard.shared

/** One line of the Security Centre. */
enum class SecurityCheckKind {
    SCREEN_LOCK,
    HARDWARE_KEY,
    DATA_ENCRYPTED,
    GENUINE_APP,
    NOT_ROOTED,
    NO_HACKING_TOOLS,
    NO_DEBUGGER,
    OVERLAY_BLOCKED,
    SCREEN_CAPTURE_BLOCKED,
    NO_CLOUD_BACKUP,
    ENCRYPTED_NETWORK,
    AUTO_LOCK,
    REAL_DEVICE,
}

enum class CheckState { PASS, WARN, FAIL }

data class SecurityCheck(val kind: SecurityCheckKind, val state: CheckState)

object SecurityPolicy {
    /** Failing any of these means the app itself is being attacked: hide all health data. */
    val CRITICAL = setOf(
        SecurityCheckKind.GENUINE_APP,
        SecurityCheckKind.NO_HACKING_TOOLS,
        SecurityCheckKind.NO_DEBUGGER,
    )

    fun isBlocked(checks: List<SecurityCheck>) =
        checks.any { it.kind in CRITICAL && it.state == CheckState.FAIL }

    fun isAllGood(checks: List<SecurityCheck>) = checks.none { it.state == CheckState.FAIL }
}
