package dev.zuno.signals

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import dev.zuno.brain.ScrollCounter
import dev.zuno.brain.ScrollDelta
import dev.zuno.brain.ScrollSurfaces

/**
 * Counts swipes and reels in a fixed list of social apps. Reads only the package name, scroll
 * direction, list position and the scrolled view's id. Never reads text. In Zuno Block mode [IconScanner] also reads the launcher's icon rectangles.
 */
class ScrollTrackerService : AccessibilityService() {
    private val counter = ScrollCounter()
    private val delta = ScrollDelta()
    private lateinit var store: ScrollStore

    private val icons = IconScanner(this)

    override fun onServiceConnected() {
        store = ScrollStore(this)
        store.prune()
        icons.start()
    }

    override fun onDestroy() {
        icons.stop()
        super.onDestroy()
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        if (e.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED || !ScrollConsentStore.given(this)) return
        val pkg = e.packageName?.toString() ?: return
        val src = e.source
        val viewId = src?.viewIdResourceName
        @Suppress("DEPRECATION") src?.recycle()
        val surface = ScrollSurfaces.classify(pkg, viewId) ?: return
        val dy = if (Build.VERSION.SDK_INT >= 28) e.scrollDeltaY else delta.of("$pkg|$viewId|${e.className}", e.scrollY, e.fromIndex)
        val o = counter.onScroll(pkg, surface, dy, e.fromIndex, System.currentTimeMillis())
        o.dir?.let { ScrollBus.emit(it, o.newSwipe) }
        if (o.newSwipe || o.reelAdvance) store.add(pkg, if (o.newSwipe) 1 else 0, if (o.reelAdvance) 1 else 0)
    }

    override fun onInterrupt() {}
}
