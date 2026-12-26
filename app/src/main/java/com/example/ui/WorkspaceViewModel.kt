package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CodeSnippet
import com.example.data.CustomServiceSetting
import com.example.data.LiveMessage
import com.example.data.LumoAiRepository
import com.example.data.ServiceCategory
import com.example.data.SnippetKind
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VoicePreset
import com.example.data.WorkspaceRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "WorkspaceVM"
private const val STOP_TIMEOUT_MS = 5_000L

class WorkspaceViewModel(
    private val workspaceRepo: WorkspaceRepository,
    private val aiRepo: LumoAiRepository,
    val currentUserId: String,
    initialDisplayName: String,
) : ViewModel() {

    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    init {
        viewModelScope.launch {
            workspaceRepo.ensureProfileExists(initialDisplayName).onFailure { err ->
                Log.w(TAG, "Profile initialization notice: ${err.message}")
            }
        }
    }

    val profileState: StateFlow<UiState<UserProfile?>> = workspaceRepo.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Profile observe failed", root)
            emit(UiState.Error(root.message ?: "Profil yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val snippetsState: StateFlow<UiState<List<CodeSnippet>>> = workspaceRepo.observeSnippets(currentUserId)
        .map<List<CodeSnippet>, UiState<List<CodeSnippet>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Snippets observe failed", root)
            emit(UiState.Error(root.message ?: "Kod arşivi yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val servicesState: StateFlow<UiState<List<CustomServiceSetting>>> = workspaceRepo.observeServices(currentUserId)
        .map<List<CustomServiceSetting>, UiState<List<CustomServiceSetting>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Services observe failed", root)
            emit(UiState.Error(root.message ?: "Özel ayarlar yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    // --- Agent Code Generation ---
    private val _agentState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val agentState: StateFlow<UiState<String>> = _agentState.asStateFlow()

    private val _lastAgentPrompt = MutableStateFlow("")
    val lastAgentPrompt: StateFlow<String> = _lastAgentPrompt.asStateFlow()

    private val _lastAgentLanguage = MutableStateFlow("Python")
    val lastAgentLanguage: StateFlow<String> = _lastAgentLanguage.asStateFlow()

    fun generateCode(language: String, prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) {
            _toastEvent.tryEmit("Lütfen ne üretileceğini yazın.")
            return
        }
        _lastAgentLanguage.value = language
        _lastAgentPrompt.value = clean
        viewModelScope.launch {
            _agentState.value = UiState.Loading
            try {
                val result = aiRepo.streamCodeGeneration(language, clean) { partial ->
                    _agentState.value = UiState.Streaming(partial)
                }
                if (result.isNotBlank()) {
                    _agentState.value = UiState.Success(result)
                } else {
                    _agentState.value = UiState.Error("Yapay zeka boş yanıt döndürdü.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Code generation timed out", e)
                _agentState.value = UiState.Error("Zaman aşımı oluştu. Lütfen tekrar deneyin.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Code generation failed", e)
                _agentState.value = UiState.Error(e.localizedMessage ?: "Kod üretimi başarısız oldu.")
            }
        }
    }

    fun generateColabNotebookCell(language: String, code: String) {
        if (code.isBlank()) {
            _toastEvent.tryEmit("Önce Colab'a gönderilecek bir kod üretin.")
            return
        }
        _lastAgentLanguage.value = "Python"
        viewModelScope.launch {
            _infraState.value = UiState.Loading
            try {
                val result = aiRepo.streamColabBootstrap(language, code) { partial ->
                    _infraState.value = UiState.Streaming(partial)
                }
                if (result.isNotBlank()) {
                    _infraState.value = UiState.Success(result)
                    _toastEvent.tryEmit("Colab hücresi Altyapı sekmesinde hazır.")
                } else {
                    _infraState.value = UiState.Error("Colab hücresi oluşturulamadı.")
                }
            } catch (e: TimeoutCancellationException) {
                _infraState.value = UiState.Error("Zaman aşımı oluştu. Lütfen tekrar deneyin.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Colab cell generation failed", e)
                _infraState.value = UiState.Error(e.localizedMessage ?: "Colab hücresi oluşturulamadı.")
            }
        }
    }

    // --- Infrastructure (Server / Virtual Router) ---
    private val _infraState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val infraState: StateFlow<UiState<String>> = _infraState.asStateFlow()

    private val _lastInfraTarget = MutableStateFlow("Nginx Reverse Proxy")
    val lastInfraTarget: StateFlow<String> = _lastInfraTarget.asStateFlow()

    private val _lastInfraPrompt = MutableStateFlow("")
    val lastInfraPrompt: StateFlow<String> = _lastInfraPrompt.asStateFlow()

    fun generateInfraConfig(target: String, requirements: String) {
        val clean = requirements.trim()
        if (clean.isEmpty()) {
            _toastEvent.tryEmit("Lütfen sunucu veya router ihtiyacını yazın.")
            return
        }
        _lastInfraTarget.value = target
        _lastInfraPrompt.value = clean
        viewModelScope.launch {
            _infraState.value = UiState.Loading
            try {
                val result = aiRepo.streamInfraConfig(target, clean) { partial ->
                    _infraState.value = UiState.Streaming(partial)
                }
                if (result.isNotBlank()) {
                    _infraState.value = UiState.Success(result)
                } else {
                    _infraState.value = UiState.Error("Boş yapılandırma döndü.")
                }
            } catch (e: TimeoutCancellationException) {
                _infraState.value = UiState.Error("Zaman aşımı oluştu. Lütfen tekrar deneyin.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Infra config generation failed", e)
                _infraState.value = UiState.Error(e.localizedMessage ?: "Yapılandırma oluşturulamadı.")
            }
        }
    }

    // --- Live Voice & Vision Studio ---
    private val _liveMessages = MutableStateFlow<List<LiveMessage>>(
        listOf(
            LiveMessage(
                id = "welcome",
                fromUser = false,
                text = "Lumo Canlı Stüdyo hazır. Mikrofonla konuşabilir, kamera veya galeriden görüntü paylaşıp canlı analiz alabilirsin."
            )
        )
    )
    val liveMessages: StateFlow<List<LiveMessage>> = _liveMessages.asStateFlow()

    private val _liveAiState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val liveAiState: StateFlow<UiState<String>> = _liveAiState.asStateFlow()

    fun sendLiveTurn(prompt: String, image: Bitmap?, onFinishedSpeak: (String) -> Unit) {
        val clean = prompt.trim().ifEmpty {
            if (image != null) "Bu görüntüde ne var? Kısa ve teknik olarak analiz et." else ""
        }
        if (clean.isEmpty()) {
            _toastEvent.tryEmit("Bir mesaj yazın, konuşun veya görüntü seçin.")
            return
        }
        val userMsg = LiveMessage(
            id = UUID.randomUUID().toString(),
            fromUser = true,
            text = clean,
            hasImage = image != null
        )
        _liveMessages.value = _liveMessages.value + userMsg

        viewModelScope.launch {
            _liveAiState.value = UiState.Loading
            try {
                val reply = aiRepo.streamLiveTurn(clean, image) { partial ->
                    _liveAiState.value = UiState.Streaming(partial)
                }
                if (reply.isNotBlank()) {
                    _liveAiState.value = UiState.Success(reply)
                    _liveMessages.value = _liveMessages.value + LiveMessage(
                        id = UUID.randomUUID().toString(),
                        fromUser = false,
                        text = reply
                    )
                    onFinishedSpeak(reply)
                } else {
                    _liveAiState.value = UiState.Error("Canlı yanıt boş döndü.")
                }
            } catch (e: TimeoutCancellationException) {
                _liveAiState.value = UiState.Error("Canlı yanıt zaman aşımına uğradı.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live turn failed", e)
                _liveAiState.value = UiState.Error(e.localizedMessage ?: "Canlı analiz başarısız oldu.")
            }
        }
    }

    // --- Firestore CRUD ---
    fun saveSnippet(
        title: String,
        language: String,
        kind: SnippetKind,
        prompt: String,
        code: String,
    ) {
        viewModelScope.launch {
            workspaceRepo.saveSnippet(title, language, kind, prompt, code)
                .onSuccess { _toastEvent.tryEmit("Bulut arşive kaydedildi.") }
                .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Kayıt başarısız.") }
        }
    }

    fun deleteSnippet(snippetId: String) {
        viewModelScope.launch {
            workspaceRepo.deleteSnippet(snippetId)
                .onSuccess { _toastEvent.tryEmit("Kayıt silindi.") }
                .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Silinemedi.") }
        }
    }

    fun saveService(
        name: String,
        category: ServiceCategory,
        endpointOrValue: String,
        notes: String,
    ) {
        viewModelScope.launch {
            workspaceRepo.saveService(name, category, endpointOrValue, notes, enabled = true)
                .onSuccess { _toastEvent.tryEmit("Ayar kaydedildi.") }
                .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Kaydedilemedi.") }
        }
    }

    fun toggleService(serviceId: String, enabled: Boolean) {
        viewModelScope.launch {
            workspaceRepo.updateServiceEnabled(serviceId, enabled)
                .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Güncellenemedi.") }
        }
    }

    fun deleteService(serviceId: String) {
        viewModelScope.launch {
            workspaceRepo.deleteService(serviceId)
                .onSuccess { _toastEvent.tryEmit("Ayar silindi.") }
                .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Silinemedi.") }
        }
    }

    fun updateProfile(
        protonChecklistDone: Boolean? = null,
        colabReady: Boolean? = null,
        voicePitch: Double? = null,
        voiceRate: Double? = null,
        voicePreset: VoicePreset? = null,
        lockScreenReady: Boolean? = null,
        autoSpeak: Boolean? = null,
    ) {
        viewModelScope.launch {
            workspaceRepo.updateProfileFields(
                protonChecklistDone = protonChecklistDone,
                colabReady = colabReady,
                voicePitch = voicePitch,
                voiceRate = voiceRate,
                voicePreset = voicePreset,
                lockScreenReady = lockScreenReady,
                autoSpeak = autoSpeak,
            ).onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Ayar güncellenemedi.") }
        }
    }

    fun notify(message: String) {
        _toastEvent.tryEmit(message)
    }
}
