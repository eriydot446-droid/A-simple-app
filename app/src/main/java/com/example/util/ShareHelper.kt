package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.MediaItemEntity

object ShareHelper {
    fun shareMediaItem(context: Context, item: MediaItemEntity): Boolean {
        return runCatching {
            val uri = Uri.parse(item.uri)
            val mimeType = if (item.isVideo) "video/*" else "audio/*"
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, item.title)
                putExtra(Intent.EXTRA_TEXT, "${item.title} — ${item.artist}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, "Share ${item.title}")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        }.getOrDefault(false)
    }
}
