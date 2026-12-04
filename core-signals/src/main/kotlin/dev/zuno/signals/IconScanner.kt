package dev.zuno.signals

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityNodeInfo
import dev.zuno.brain.Block

/**
 * Zuno Block mode only: checks which app is in front and, when it is the launcher (home screen, folders,
 * app list), publishes where its icons are. Reads only the rectangles of tappable items, never their
 * names, and keeps nothing.
 */
class IconScanner(private val service: AccessibilityService) {
    private val handler = Handler(Looper.getMainLooper())
    private var home: String? = null
    private var trackedOnly: Array<String>? = null
    private var watching = false
    private var blind = 0

    private val tick = object : Runnable {
        override fun run() {
            watch(BlockBus.wanted)
            if (watching) scan()
            handler.postDelayed(this, PERIOD_MS)
        }
    }

    fun start() {
        trackedOnly = service.serviceInfo?.packageNames
        handler.post(tick)
    }

    fun stop() {
        handler.removeCallbacks(tick)
        BlockBus.blocks.value = emptyList()
    }

    /** The service config lists only the tracked apps; the launcher is added just while blocks are wanted. */
    private fun watch(on: Boolean) {
        val apps = trackedOnly ?: return
        if (on == watching) return
        watching = on
        // Looked up each time the mode starts, so a newly chosen launcher is picked up.
        if (on) home = defaultLauncher()
        val h = home
        service.serviceInfo = service.serviceInfo?.apply { packageNames = if (on && h != null) apps + h else apps }
        if (!on) publish(emptyList())
    }

    private fun defaultLauncher(): String? {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return service.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
    }

    private fun scan() {
        val root = service.rootInActiveWindow
        if (root == null) {
            // Apps we are not allowed to read show up as nothing at all. One empty tick can be a blink.
            if (++blind >= 2) publish(emptyList())
            return
        }
        blind = 0
        val screen = service.resources.displayMetrics
        val pkg = root.packageName?.toString()
        if (pkg == service.packageName) {
            // The pet's own small window turns active while he is touched, and so does the power editor: keep what we had.
            if (BlockBus.editing) return
            val r = Rect().also { root.getBoundsInScreen(it) }
            if (r.width() >= screen.widthPixels) publish(emptyList())
            return
        }
        if (pkg != home) {
            publish(emptyList())
            return
        }
        val out = ArrayList<Block>()
        collect(root, out, screen.density, screen.widthPixels, screen.heightPixels)
        publish(out)
    }

    private fun collect(n: AccessibilityNodeInfo, out: MutableList<Block>, dp: Float, sw: Int, sh: Int) {
        if (!n.isVisibleToUser) return
        if (n.isClickable || n.isLongClickable) {
            val r = Rect().also { n.getBoundsInScreen(it) }
            val iconSized = r.width() >= MIN_DP * dp && r.height() >= MIN_DP * dp && r.width() <= sw * 0.95f && r.height() <= sh * 0.3f
            if (iconSized && r.left >= 0 && r.right <= sw) {
                out.add(blockFor(r, dp, sw))
                return
            }
        }
        for (i in 0 until n.childCount) n.getChild(i)?.let { collect(it, out, dp, sw, sh) }
    }

    /** A launcher cell is bigger than its picture (padding, label): narrow it to roughly the icon. Widgets stay whole. */
    private fun blockFor(r: Rect, dp: Float, sw: Int): Block {
        if (r.width() > sw * 0.35f) return Block(r.left.toFloat(), r.top.toFloat(), r.right.toFloat(), r.bottom.toFloat())
        val art = minOf(ICON_DP * dp, r.width().toFloat(), r.height().toFloat())
        val left = r.exactCenterX() - art / 2f
        val top = r.top + minOf((r.height() - art) / 2f, ICON_TOP_DP * dp)
        return Block(left, top, left + art, top + art)
    }

    private fun publish(next: List<Block>) {
        BlockBus.blocks.value = next
    }

    private companion object {
        const val PERIOD_MS = 600L
        const val MIN_DP = 40
        const val ICON_DP = 59
        const val ICON_TOP_DP = 18
    }
}
