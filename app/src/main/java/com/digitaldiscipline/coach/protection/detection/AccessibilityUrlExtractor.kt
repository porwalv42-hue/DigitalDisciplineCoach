package com.digitaldiscipline.coach.protection.detection

import android.view.accessibility.AccessibilityNodeInfo
import com.digitaldiscipline.coach.domain.detection.BrowserProfile

/**
 * Extracted transient browser snapshot read strictly on-device from an active window node.
 */
data class ExtractedBrowserContext(
    val urlText: String,
    val titleHint: String? = null,
)

/**
 * On-device Android Accessibility node extractor that locates a browser's URL address bar
 * using fast known view-ID lookups with a strictly bounded fallback tree walk.
 */
object AccessibilityUrlExtractor {

    private const val MAX_TRAVERSAL_DEPTH: Int = 10
    private const val MAX_VISITED_NODES: Int = 120
    private const val MAX_EXTRACTED_URL_LENGTH: Int = 512

    fun extract(
        rootNode: AccessibilityNodeInfo?,
        browserProfile: BrowserProfile,
    ): ExtractedBrowserContext? {
        if (rootNode == null) return null

        // Strategy 1: Direct lookup using known browser address-bar view resource IDs
        for (viewId in browserProfile.urlBarViewIds) {
            val matches = runCatching {
                rootNode.findAccessibilityNodeInfosByViewId(viewId)
            }.getOrNull().orEmpty()

            for (node in matches) {
                val candidate = node.text?.toString()?.trim().orEmpty()
                if (looksLikeAddressBarValue(candidate)) {
                    return ExtractedBrowserContext(
                        urlText = candidate.take(MAX_EXTRACTED_URL_LENGTH),
                        titleHint = extractTitleHint(rootNode),
                    )
                }
            }
        }

        // Strategy 2: Bounded traversal fallback for updated browser view IDs
        val fallbackUrl = findUrlInBoundedTree(rootNode) ?: return null
        return ExtractedBrowserContext(
            urlText = fallbackUrl.take(MAX_EXTRACTED_URL_LENGTH),
            titleHint = extractTitleHint(rootNode),
        )
    }

    internal fun looksLikeAddressBarValue(text: String): Boolean {
        if (text.length < 4 || text.length > MAX_EXTRACTED_URL_LENGTH) return false
        if (text.contains('\n') || text.contains('\r')) return false
        val trimmed = text.trim()
        if (trimmed.contains(' ') && !trimmed.startsWith("http://", ignoreCase = true) && !trimmed.startsWith("https://", ignoreCase = true)) {
            return false
        }
        return trimmed.contains('.')
    }

    private fun findUrlInBoundedTree(rootNode: AccessibilityNodeInfo): String? {
        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        queue.add(rootNode to 0)
        var visited = 0

        while (queue.isNotEmpty() && visited < MAX_VISITED_NODES) {
            val (node, depth) = queue.removeFirst()
            visited++

            val className = node.className?.toString().orEmpty()
            val isEditableOrUrlView = node.isEditable ||
                className.endsWith("EditText") ||
                node.viewIdResourceName?.contains("url", ignoreCase = true) == true ||
                node.viewIdResourceName?.contains("omnibox", ignoreCase = true) == true ||
                node.viewIdResourceName?.contains("location_bar", ignoreCase = true) == true

            if (isEditableOrUrlView) {
                val text = node.text?.toString()?.trim().orEmpty()
                if (looksLikeAddressBarValue(text)) {
                    return text
                }
            }

            if (depth < MAX_TRAVERSAL_DEPTH) {
                val childCount = node.childCount
                for (index in 0 until childCount) {
                    val child = runCatching { node.getChild(index) }.getOrNull() ?: continue
                    queue.add(child to depth + 1)
                }
            }
        }
        return null
    }

    private fun extractTitleHint(rootNode: AccessibilityNodeInfo): String? {
        val contentDesc = rootNode.contentDescription?.toString()?.trim()
        return if (!contentDesc.isNullOrBlank() && contentDesc.length <= 160) {
            contentDesc
        } else {
            null
        }
    }
}
