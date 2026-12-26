package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Streaming(val text: String) : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class VoicePreset(val labelTr: String, val pitch: Float, val rate: Float) {
    NORMAL("Normal", 1.0f, 1.0f),
    DEEP("Derin", 0.72f, 0.92f),
    FAST("Hızlı", 1.05f, 1.38f),
    CALM("Sakin", 0.92f, 0.84f),
    ROBOT("Sentetik", 0.65f, 1.15f);

    companion object {
        fun fromRaw(raw: String?): VoicePreset =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class SnippetKind(val labelTr: String) {
    CODE("Kod"),
    SERVER("Sunucu"),
    ROUTER("Router"),
    COLAB("Colab");

    companion object {
        fun fromRaw(raw: String?): SnippetKind =
            entries.firstOrNull { it.name == raw } ?: CODE
    }
}

enum class ServiceCategory(val labelTr: String) {
    SERVICE("Hizmet"),
    ACTIVITY("Etkinlik"),
    SERVER("Sunucu"),
    ROUTER("Router"),
    CERT("Sertifika"),
    OTHER("Diğer");

    companion object {
        fun fromRaw(raw: String?): ServiceCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

val SUPPORTED_CODE_LANGUAGES = listOf(
    "HTML",
    "CSS",
    "JS",
    "C",
    "C++",
    "C#",
    "Python",
    "Java",
    "Node.js",
    "Rust",
)

val SUPPORTED_INFRA_TARGETS = listOf(
    "Nginx Reverse Proxy",
    "Docker Compose",
    "Node.js Express",
    "Python FastAPI",
    "Rust Axum",
    "WireGuard Config",
    "Sanal Router YAML",
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val protonChecklistDone: Boolean = false,
    val colabReady: Boolean = false,
    val voicePitch: Double = 1.0,
    val voiceRate: Double = 1.0,
    val voicePreset: String = VoicePreset.NORMAL.name,
    val lockScreenReady: Boolean = false,
    val autoSpeak: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CodeSnippet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val language: String = "Python",
    val kind: String = SnippetKind.CODE.name,
    val prompt: String = "",
    val code: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CustomServiceSetting(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = ServiceCategory.SERVICE.name,
    val endpointOrValue: String = "",
    val notes: String = "",
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class LiveMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val hasImage: Boolean = false,
)
