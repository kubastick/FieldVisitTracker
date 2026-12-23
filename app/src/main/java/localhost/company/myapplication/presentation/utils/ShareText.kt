package localhost.company.myapplication.presentation.utils

import android.content.Context
import android.content.Intent

/**
 * Android limits how much data can be passed to another app. On Android 16 the Share menu stopped
 * opening, without any error, somewhere between 159,000 and 209,000 characters.
 */
const val MAX_SHARED_TEXT_LENGTH = 100_000

/** Opens Android's Share menu with [text]. Returns false, doing nothing, if the text is too long. */
fun Context.shareText(text: String): Boolean {
    if (text.length > MAX_SHARED_TEXT_LENGTH) return false

    val intent = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(intent, null))
    return true
}
