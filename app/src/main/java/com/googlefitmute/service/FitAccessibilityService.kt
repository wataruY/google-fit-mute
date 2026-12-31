package com.googlefitmute.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.googlefitmute.domain.FitScreenSnapshot
import com.googlefitmute.domain.GOOGLE_FIT_PACKAGE

class FitAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) {
            return
        }
        val pkg = event.packageName?.toString() ?: return
        if (pkg != GOOGLE_FIT_PACKAGE) {
            return
        }
        val root = rootInActiveWindow ?: return
        val texts = ArrayList<String>(32)
        val viewIds = ArrayList<String>(32)
        collectNodes(root, texts, viewIds, remaining = intArrayOf(MAX_NODES))
        FitWorkoutCoordinator.onScreenObserved(
            context = this,
            snapshot = FitScreenSnapshot(
                packageName = pkg,
                nodeTexts = texts,
                viewIds = viewIds,
            ),
        )
    }

    override fun onInterrupt() = Unit

    private fun collectNodes(
        node: AccessibilityNodeInfo?,
        texts: MutableList<String>,
        viewIds: MutableList<String>,
        remaining: IntArray,
    ) {
        if (node == null || remaining[0] <= 0) {
            return
        }
        remaining[0] -= 1

        node.text?.toString()?.takeIf { it.isNotBlank() }?.let(texts::add)
        node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let(texts::add)
        node.viewIdResourceName?.takeIf { it.isNotBlank() }?.let(viewIds::add)

        for (i in 0 until node.childCount) {
            if (remaining[0] <= 0) {
                break
            }
            val child = node.getChild(i)
            collectNodes(child, texts, viewIds, remaining)
        }
    }

    private companion object {
        const val MAX_NODES = 200
    }
}
