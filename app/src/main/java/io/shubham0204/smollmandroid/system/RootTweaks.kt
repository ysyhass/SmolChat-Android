package io.shubham0204.smollmandroid.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.os.Process

/** Runs a shell command as root through `su`. Returns stdout, or null on failure or no root. */
object RootShell {
    fun run(cmd: String): String? = try {
        val p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        if (p.waitFor() == 0) out else null
    } catch (e: Exception) {
        null
    }

    fun isRootAvailable(): Boolean = run("id -u")?.trim() == "0"
}

/**
 * Makes only this app's process the last candidate for the low memory killer by setting its
 * oom_score_adj to -1000. The system LMK stays enabled; other apps are unaffected.
 * Note: the value resets when the process restarts, so it is re-applied at app start.
 */
object SelfProtection {
    fun apply(): Boolean {
        val pid = Process.myPid()
        if (TweakSettings.originalOomAdj == null) {
            val original = RootShell.run("cat /proc/$pid/oom_score_adj")?.trim()?.toIntOrNull()
                ?: return false
            TweakSettings.originalOomAdj = original
        }
        return RootShell.run("echo -1000 > /proc/$pid/oom_score_adj") != null
    }

    fun revert(): Boolean {
        val original = TweakSettings.originalOomAdj ?: return true
        val pid = Process.myPid()
        val ok = RootShell.run("echo $original > /proc/$pid/oom_score_adj") != null
        if (ok) TweakSettings.originalOomAdj = null
        return ok
    }
}

/**
 * Lists user-installed apps that are safe to force-stop, excluding system packages, the
 * launcher, the default keyboard, root managers, Termux, and SmolChat itself.
 */
object ProcessCleaner {
    private val PROTECTED_PREFIXES = listOf(
        "com.android.",
        "com.google.android.gms",
        "com.google.android.inputmethod",
        "com.google.android.apps.messaging",
        "com.google.android.dialer",
        "com.samsung.",
        "com.sec.",
        "com.termux",
        "com.topjohnwu.",
        "me.weishu.",
        "io.github.vvb2060.",
        "io.shubham0204.smollmandroid",
    )

    fun thirdPartyTargets(context: Context): List<String> {
        val installed = RootShell.run("pm list packages -3")
            ?.lines()
            ?.map { it.removePrefix("package:").trim() }
            ?.filter { it.isNotEmpty() }
            ?: return emptyList()
        val protectedPkgs = protectedPackages(context)
        return installed
            .filter { pkg -> PROTECTED_PREFIXES.none { pkg.startsWith(it) } && pkg !in protectedPkgs }
            .sorted()
    }

    private fun protectedPackages(context: Context): Set<String> {
        val set = mutableSetOf(context.packageName)
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        context.packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName?.let { set += it }
        Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            ?.substringBefore('/')?.let { set += it }
        return set
    }

    /** Force-stops each package. Returns how many commands succeeded. */
    fun forceStop(packages: List<String>): Int =
        packages.count { RootShell.run("am force-stop $it") != null }
}
