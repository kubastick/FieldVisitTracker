package localhost.company.myapplication

import android.os.Bundle
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry

private const val TIMEOUT_MILLIS = 10_000L

/** Waits for a node with this text or content description on the real screen. */
fun find(text: String): AccessibilityNodeInfo =
    waitFor("\"$text\" is not on the screen") { nodeWith(text) }

/** Waits until no node has this text or content description, such as after leaving a screen. */
fun waitUntilGone(text: String) {
    waitFor("\"$text\" is still on the screen") { if (nodeWith(text) == null) Unit else null }
}

/** Waits until the node with this text or content description can be clicked, and clicks it. */
fun click(text: String) {
    waitFor("\"$text\" can't be clicked") {
        generateSequence(nodeWith(text)) { it.parent }
            .firstOrNull { it.isClickable && it.isEnabled }
            ?.takeIf { it.performAction(AccessibilityNodeInfo.ACTION_CLICK) }
    }
}

/** Fills in the only text field on the screen. */
fun enterText(text: String) {
    val arguments = Bundle().apply {
        putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
    }
    waitFor("There is no text field to fill in") {
        nodesOnScreen()
            .firstOrNull { it.isEditable }
            ?.takeIf { it.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments) }
    }
}

private fun nodeWith(text: String): AccessibilityNodeInfo? = nodesOnScreen()
    .firstOrNull { it.text?.toString() == text || it.contentDescription?.toString() == text }

private fun nodesOnScreen(): Sequence<AccessibilityNodeInfo> =
    InstrumentationRegistry.getInstrumentation().uiAutomation.rootInActiveWindow
        ?.withDescendants()
        .orEmpty()

/** Compose doesn't support finding nodes by text through the accessibility API. */
private fun AccessibilityNodeInfo.withDescendants(): Sequence<AccessibilityNodeInfo> = sequence {
    yield(this@withDescendants)
    for (index in 0 until childCount) {
        getChild(index)?.let { yieldAll(it.withDescendants()) }
    }
}

private fun <T : Any> waitFor(failureMessage: String, block: () -> T?): T {
    val deadline = SystemClock.uptimeMillis() + TIMEOUT_MILLIS
    while (SystemClock.uptimeMillis() < deadline) {
        block()?.let { return it }
        SystemClock.sleep(100)
    }
    throw AssertionError(failureMessage)
}
