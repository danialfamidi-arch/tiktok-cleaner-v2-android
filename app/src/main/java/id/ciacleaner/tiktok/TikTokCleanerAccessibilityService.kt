package id.ciacleaner.tiktok

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class TikTokCleanerAccessibilityService : AccessibilityService() {
    companion object {
        const val PREFS = "tiktok_cleaner_prefs"
        const val KEY_MODE = "mode"
        const val KEY_PENDING = "pending"
        const val KEY_STATUS = "status"
        const val KEY_COUNT = "count"
        private const val TIKTOK_PACKAGE = "com.zhiliaoapp.musically"
    }
    private val prefs by lazy { getSharedPreferences(PREFS, MODE_PRIVATE) }
    private var lastAttemptAt = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || !prefs.getBoolean(KEY_PENDING, false)) return
        if (event.packageName?.toString() != TIKTOK_PACKAGE) return
        val now = System.currentTimeMillis()
        if (now - lastAttemptAt < 900) return
        lastAttemptAt = now
        val root = rootInActiveWindow ?: return
        val mode = prefs.getString(KEY_MODE, "UNFOLLOW") ?: "UNFOLLOW"
        val candidate = findCandidate(root, mode)
        if (candidate == null) {
            prefs.edit().putBoolean(KEY_PENDING, false).putString(KEY_STATUS, "Tombol cocok tidak ditemukan. Tidak ada tindakan.").apply()
            return
        }
        val label = describe(candidate)
        val clicked = candidate.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        prefs.edit().putBoolean(KEY_PENDING, false)
            .putString(KEY_STATUS, if (clicked) "Klik dikirim ke '$label'. Periksa hasil di TikTok; konfirmasi dialog sendiri." else "Klik gagal; tidak ada pengulangan.")
            .putInt(KEY_COUNT, prefs.getInt(KEY_COUNT, 0) + if (clicked) 1 else 0).apply()
    }

    private fun findCandidate(root: AccessibilityNodeInfo, mode: String): AccessibilityNodeInfo? {
        val matches = mutableListOf<AccessibilityNodeInfo>()
        collect(root, matches, mode)
        val h = resources.displayMetrics.heightPixels
        return matches.filter {
            val r = Rect(); it.getBoundsInScreen(r)
            r.width() > 0 && r.height() > 0 && r.centerY() > h * 0.18
        }.minByOrNull {
            val r = Rect(); it.getBoundsInScreen(r); r.centerY()
        }
    }
    private fun collect(node: AccessibilityNodeInfo, out: MutableList<AccessibilityNodeInfo>, mode: String) {
        val label = describe(node).lowercase()
        val selected = node.isSelected || node.isChecked
        val clickable = node.isClickable || node.actionList.any { it.id == AccessibilityNodeInfo.ACTION_CLICK }
        if (clickable && isSafeTarget(label, selected, mode)) out.add(node)
        for (i in 0 until node.childCount) node.getChild(i)?.let { collect(it, out, mode) }
    }
    private fun isSafeTarget(label: String, selected: Boolean, mode: String): Boolean = when (mode) {
        "UNFOLLOW" -> label.trim() in setOf("following", "mengikuti")
        "UNLIKE" -> label.contains("unlike") || label.contains("batal suka") || label.contains("hapus suka") || ((label == "like" || label == "suka") && selected)
        "UNSAVE" -> label.contains("remove from favorites") || label.contains("remove from favourite") || label.contains("hapus dari favorit") || label.contains("hapus dari koleksi") || ((label.contains("favorite") || label.contains("favorit") || label.contains("saved") || label.contains("disimpan")) && selected)
        else -> false
    }
    private fun describe(node: AccessibilityNodeInfo): String {
        val t = node.text?.toString()?.trim().orEmpty()
        val d = node.contentDescription?.toString()?.trim().orEmpty()
        return when { t.isNotEmpty() && d.isNotEmpty() -> "$t $d"; t.isNotEmpty() -> t; else -> d }
    }
    override fun onInterrupt() {
        prefs.edit().putBoolean(KEY_PENDING, false).putString(KEY_STATUS, "Accessibility terputus; tindakan dibatalkan.").apply()
    }
}
