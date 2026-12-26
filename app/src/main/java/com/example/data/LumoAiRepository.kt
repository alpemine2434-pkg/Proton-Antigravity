package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "LumoAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val AGENT_SYSTEM_PROMPT = """
Sen 'Proton antigravity' uygulaması içindeki Lumo yapay zeka yazılım ajanısın.
Her zaman Türkçe, net, teknik olarak doğru ve doğrudan çalıştırılabilir yanıtlar ver.
HTML, CSS, JS, C, C++, C#, Python, Java, Node.js, Rust, Nginx, Docker, WireGuard ve sanal router yapılandırmalarında ustasın.
Kullanıcı yalnızca kod istediğinde, doğrudan temiz ve açıklamalı kodu tek bir kod bloğunda ver.
Kullanıcı Google Colab veya uzak hesaplama sorduğunda, doğrudan çalıştırılabilir hücre/komut üret.
Güvenlik: Hiçbir zaman sahte sertifika, zararlı kod veya yetkisiz erişim komutu üretme; yerel geliştirme için meşru OpenSSL/mkcert örnekleri ver.
"""

class LumoAiRepository {

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(AGENT_SYSTEM_PROMPT) },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency snappy.
        buildModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamCodeGeneration(
        language: String,
        userPrompt: String,
        onChunk: (String) -> Unit,
    ): String {
        val fullPrompt = buildString {
            append("Dil / Format: $language\n")
            append("Görev: $userPrompt\n")
            append("Kurallar:\n")
            if (language.equals("HTML", ignoreCase = true) ||
                language.equals("CSS", ignoreCase = true) ||
                language.equals("JS", ignoreCase = true)
            ) {
                append("- Eğer önizlenebilir bir arayüz isteniyorsa tek dosyalık eksiksiz HTML (+ gömülü <style> ve <script>) üret.\n")
            }
            append("- Temiz, çalıştırılabilir, üretim kalitesinde kod yaz ve kısa Türkçe açıklama ekle.")
        }
        return streamContent(content { text(fullPrompt) }, onChunk)
    }

    suspend fun streamInfraConfig(
        target: String,
        requirements: String,
        onChunk: (String) -> Unit,
    ): String {
        val fullPrompt = """
            Hedef Altyapı: $target
            İhtiyaç: $requirements
            Güvenli, iyi belgelenmiş, doğrudan kopyalanabilir sunucu veya sanal router yapılandırması ve yerel test komutlarını üret.
            Gerçek şifre veya gizli anahtar koyma; placeholder (örn. YOUR_DOMAIN, YOUR_KEY) kullan.
        """.trimIndent()
        return streamContent(content { text(fullPrompt) }, onChunk)
    }

    suspend fun streamColabBootstrap(
        language: String,
        existingCode: String,
        onChunk: (String) -> Unit,
    ): String {
        val prompt = """
            Aşağıdaki $language kodunu Google Colab üzerinde çalıştırmak için hazır bir Python notebook hücresi (.ipynb/hücre komutu) oluştur.
            Gerekli derleyici/paket kurulum komutlarını (`!apt-get` veya `!pip` veya Rust kurulum) ve %%writefile adımını ekle.
            Kod:
            ```$language
            ${existingCode.take(6000)}
            ```
        """.trimIndent()
        return streamContent(content { text(prompt) }, onChunk)
    }

    suspend fun streamLiveTurn(
        prompt: String,
        image: Bitmap?,
        onChunk: (String) -> Unit,
    ): String {
        val payload = content {
            if (image != null) {
                image(image)
            }
            text(
                buildString {
                    if (image != null) {
                        append("Kullanıcı sana canlı kamera/ekran görüntüsü paylaştı. Görüntüde ne gördüğünü analiz et ve sorusunu yanıtla.\n")
                    }
                    append("Sesli okumaya uygun, kısa ve doğal Türkçe yanıt ver.\n")
                    append("Kullanıcı sorusu: $prompt")
                }
            )
        }
        return streamContent(payload, onChunk)
    }

    private suspend fun streamContent(
        input: Content,
        onChunk: (String) -> Unit,
    ): String = runWithFallback { model ->
        val accumulated = StringBuilder()
        model.generateContentStream(input).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                accumulated.append(delta)
                onChunk(accumulated.toString())
            }
        }
        accumulated.toString()
    }
}
