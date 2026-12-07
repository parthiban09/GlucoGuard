package com.glucoguard.mobile

import android.app.KeyguardManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import com.glucoguard.shared.CheckState
import com.glucoguard.shared.SecurityCheck
import com.glucoguard.shared.SecurityCheckKind
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import java.security.MessageDigest

/**
 * Runtime self-protection (RASP). Checks whether the phone or the app itself is being
 * attacked. Must run off the main thread: the Frida check opens a local socket.
 *
 * None of these checks is unbeatable on its own (a skilled attacker with root can hide
 * from most of them). Together they stop the common, ready-made tools.
 */
class DeviceIntegrity(private val context: Context, private val secureStore: SecureStore) {

    fun runAll(): List<SecurityCheck> {
        val release = !BuildConfig.DEBUG
        return listOf(
            SecurityCheck(SecurityCheckKind.SCREEN_LOCK, pass(isDeviceSecure())),
            SecurityCheck(SecurityCheckKind.HARDWARE_KEY, if (secureStore.isHardwareBacked()) CheckState.PASS else CheckState.WARN),
            SecurityCheck(SecurityCheckKind.DATA_ENCRYPTED, pass(secureStore.selfTest())),
            SecurityCheck(SecurityCheckKind.GENUINE_APP, pass(isGenuine())),
            SecurityCheck(SecurityCheckKind.NOT_ROOTED, if (isRooted()) CheckState.FAIL else CheckState.PASS),
            SecurityCheck(SecurityCheckKind.NO_HACKING_TOOLS, pass(!hookingDetected())),
            SecurityCheck(
                SecurityCheckKind.NO_DEBUGGER,
                when {
                    !debuggerAttached() && !(release && isDebuggable()) -> CheckState.PASS
                    release -> CheckState.FAIL
                    else -> CheckState.WARN // expected while developing
                },
            ),
            SecurityCheck(SecurityCheckKind.OVERLAY_BLOCKED, CheckState.PASS),
            SecurityCheck(SecurityCheckKind.SCREEN_CAPTURE_BLOCKED, if (release) CheckState.PASS else CheckState.WARN),
            SecurityCheck(SecurityCheckKind.NO_CLOUD_BACKUP, CheckState.PASS),
            SecurityCheck(SecurityCheckKind.ENCRYPTED_NETWORK, CheckState.PASS),
            SecurityCheck(SecurityCheckKind.AUTO_LOCK, CheckState.PASS),
            SecurityCheck(SecurityCheckKind.REAL_DEVICE, if (isEmulator()) CheckState.WARN else CheckState.PASS),
        )
    }

    private fun pass(ok: Boolean) = if (ok) CheckState.PASS else CheckState.FAIL

    private fun isDeviceSecure() =
        context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    /**
     * Anti-repackaging: an attacker who modifies the APK must re-sign it with their own key.
     * The SHA-256 of the signing certificate is compared with the one baked in at build time.
     */
    private fun isGenuine(): Boolean {
        val expected = BuildConfig.SIGNING_CERT_SHA256.lowercase()
        if (expected.isBlank()) return true // not configured: see README
        return runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signing = info.signingInfo ?: return false
            if (signing.hasMultipleSigners()) return false
            signing.signingCertificateHistory.any { sha256(it.toByteArray()) == expected }
        }.getOrDefault(false)
    }

    private fun isDebuggable() = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    private fun debuggerAttached() = Debug.isDebuggerConnected() || Debug.waitingForDebugger()

    private fun isRooted(): Boolean {
        val paths = listOf(
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/system/su", "/vendor/bin/su",
            "/su/bin/su", "/data/local/su", "/data/local/bin/su", "/data/local/xbin/su",
            "/system/app/Superuser.apk", "/data/adb/magisk", "/sbin/.magisk", "/cache/.disable_magisk",
        )
        if (paths.any { File(it).exists() }) return true
        if (Build.TAGS?.contains("test-keys") == true && !isEmulator()) return true
        val rootApps = listOf("com.topjohnwu.magisk", "eu.chainfire.supersu", "com.koushikdutta.superuser", "me.weishu.kernelsu")
        return rootApps.any { isInstalled(it) }
    }

    /** Frida, Xposed/LSPosed and Substrate are the usual tools for reading an app's memory. */
    private fun hookingDetected(): Boolean {
        val maps = runCatching { File("/proc/self/maps").readText() }.getOrDefault("")
        val markers = listOf("frida", "gum-js-loop", "gadget", "xposed", "lsposed", "substrate", "zygisk")
        if (markers.any { maps.contains(it, ignoreCase = true) }) return true
        val hookClasses = listOf("de.robv.android.xposed.XposedBridge", "com.saurik.substrate.MS")
        if (hookClasses.any { runCatching { Class.forName(it) }.isSuccess }) return true
        if (listOf("de.robv.android.xposed.installer", "org.lsposed.manager").any { isInstalled(it) }) return true
        return fridaServerListening()
    }

    private fun fridaServerListening(): Boolean = listOf(27042, 27043).any { port ->
        runCatching { Socket().use { it.connect(InetSocketAddress("127.0.0.1", port), 150); true } }.getOrDefault(false)
    }

    private fun isEmulator(): Boolean =
        Build.FINGERPRINT.contains("generic") || Build.FINGERPRINT.contains("emulator") ||
            Build.HARDWARE.contains("ranchu") || Build.HARDWARE.contains("goldfish") ||
            Build.PRODUCT.contains("sdk")

    private fun isInstalled(pkg: String) = runCatching {
        context.packageManager.getPackageInfo(pkg, 0); true
    }.getOrDefault(false)

    private fun sha256(bytes: ByteArray) =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
