package com.example.core

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R

object SystemUtils {
    const val COLAB_URL = "https://colab.research.google.com/"
    const val PROTON_ACCOUNT_URL = "https://account.proton.me/"
    const val PROTON_HOME_URL = "https://proton.me/"
    private const val LOCK_CHANNEL_ID = "lumo_voice_status"

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, context.getString(R.string.copy_success), Toast.LENGTH_SHORT).show()
    }

    fun openExternalUrl(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Bağlantı açılamadı.", Toast.LENGTH_SHORT).show()
        }
    }

    fun openSystemSettings(context: Context, action: String) {
        try {
            val intent = Intent(action).apply {
                if (action == Settings.ACTION_APP_NOTIFICATION_SETTINGS) {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
                Toast.makeText(context, "Sistem ayarı açılamadı.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun showLockScreenStatusNotification(context: Context, title: String, body: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java)
                val channel = NotificationChannel(
                    LOCK_CHANNEL_ID,
                    "Lumo Kilit Ekranı Durumu",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Lumo ses ve ajan hazır bildirimleri"
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }
                manager?.createNotificationChannel(channel)
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                101,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, LOCK_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            NotificationManagerCompat.from(context).notify(1001, notification)
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int = 1024): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun extractCodeBlock(markdown: String): String {
        val regex = Regex("```[a-zA-Z0-9#+._-]*\\s*\\n([\\s\\S]*?)```")
        val match = regex.find(markdown)
        return match?.groupValues?.getOrNull(1)?.trim() ?: markdown.trim()
    }

    fun fileExtensionFor(language: String): String = when (language.lowercase()) {
        "html" -> "html"
        "css" -> "css"
        "js", "javascript", "node.js" -> "js"
        "c" -> "c"
        "c++" -> "cpp"
        "c#" -> "cs"
        "python" -> "py"
        "java" -> "java"
        "rust" -> "rs"
        "nginx", "nginx reverse proxy" -> "conf"
        "docker", "docker compose", "sanal router yaml", "yaml" -> "yml"
        "wireguard config" -> "conf"
        else -> "txt"
    }

    fun buildPreviewHtml(rawContent: String, language: String): String {
        val extracted = extractCodeBlock(rawContent)
        if (extracted.contains("<html", ignoreCase = true) || extracted.contains("<!doctype", ignoreCase = true)) {
            return extracted
        }
        return when (language.lowercase()) {
            "css" -> """
                <!DOCTYPE html>
                <html><head><meta name="viewport" content="width=device-width,initial-scale=1"/>
                <style>body{background:#0b0e11;color:#f0f4f8;font-family:sans-serif;padding:16px;} $extracted</style>
                </head><body><div class="preview-box"><h2>CSS Önizleme</h2><p>Oluşturulan stil canlı olarak uygulanıyor.</p><button>Aksiyon</button></div></body></html>
            """.trimIndent()
            "js", "javascript", "node.js" -> """
                <!DOCTYPE html>
                <html><head><meta name="viewport" content="width=device-width,initial-scale=1"/>
                <style>body{background:#0b0e11;color:#22e58b;font-family:monospace;padding:16px;white-space:pre-wrap;}</style>
                </head><body><div id="out">Çıktı bekleniyor...</div>
                <script>
                const out = document.getElementById('out');
                const logs = [];
                console.log = (...a) => { logs.push(a.map(x => typeof x === 'object' ? JSON.stringify(x,null,2) : String(x)).join(' ')); out.textContent = logs.join('\n'); };
                try { $extracted } catch(e) { out.style.color='#ff5c6c'; out.textContent = 'Hata: ' + e.message; }
                </script></body></html>
            """.trimIndent()
            else -> {
                val escaped = extracted
                    .replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                if (language.equals("HTML", ignoreCase = true)) {
                    """
                    <!DOCTYPE html>
                    <html><head><meta name="viewport" content="width=device-width,initial-scale=1"/>
                    <style>body{background:#0b0e11;color:#f0f4f8;font-family:sans-serif;padding:12px;}</style>
                    </head><body>$extracted</body></html>
                    """.trimIndent()
                } else {
                    """
                    <!DOCTYPE html>
                    <html><head><meta name="viewport" content="width=device-width,initial-scale=1"/>
                    <style>body{background:#0b0e11;color:#f0f4f8;font-family:monospace;padding:14px;font-size:13px;line-height:1.5;} pre{white-space:pre-wrap;word-break:break-word;}</style>
                    </head><body><pre>$escaped</pre></body></html>
                    """.trimIndent()
                }
            }
        }
    }
}
