package com.fortunenote.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast

fun Context.copyTextToClipboard(
    label: String,
    text: String?,
    toastMessage: String,
    toastLength: Int = Toast.LENGTH_SHORT
) {
    if (text.isNullOrEmpty()) return
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(this, toastMessage, toastLength).show()
}
