package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class WorkspaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Önce Google hesabınızla giriş yapmalısınız.")

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(displayName: String): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().take(100).ifEmpty { "Kullanıcı" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "protonChecklistDone" to false,
                    "colabReady" to false,
                    "voicePitch" to 1.0,
                    "voiceRate" to 1.0,
                    "voicePreset" to VoicePreset.NORMAL.name,
                    "lockScreenReady" to false,
                    "autoSpeak" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(
        displayName: String? = null,
        protonChecklistDone: Boolean? = null,
        colabReady: Boolean? = null,
        voicePitch: Double? = null,
        voiceRate: Double? = null,
        voicePreset: VoicePreset? = null,
        lockScreenReady: Boolean? = null,
        autoSpeak: Boolean? = null,
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            displayName?.let { updates["displayName"] = it.trim().take(100) }
            protonChecklistDone?.let { updates["protonChecklistDone"] = it }
            colabReady?.let { updates["colabReady"] = it }
            voicePitch?.let { updates["voicePitch"] = it.coerceIn(0.5, 2.0) }
            voiceRate?.let { updates["voiceRate"] = it.coerceIn(0.5, 2.0) }
            voicePreset?.let { updates["voicePreset"] = it.name }
            lockScreenReady?.let { updates["lockScreenReady"] = it }
            autoSpeak?.let { updates["autoSpeak"] = it }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeSnippets(userId: String): Flow<List<CodeSnippet>> = flow {
        val path = "users/$userId/snippets"
        emitAll(
            db.collection("users").document(userId).collection("snippets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CodeSnippet::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveSnippet(
        title: String,
        language: String,
        kind: SnippetKind,
        prompt: String,
        code: String,
    ): Result<String> {
        var docPath = "users/unauthenticated/snippets"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120).ifEmpty { "$language Parçası" }
            val cleanLang = language.trim().take(30).ifEmpty { "Text" }
            val cleanPrompt = prompt.trim().take(2000)
            val cleanCode = code.trim().take(30000)
            require(cleanCode.isNotEmpty()) { "Kaydedilecek kod boş olamaz." }

            val docRef = db.collection("users").document(uid).collection("snippets").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "language" to cleanLang,
                "kind" to kind.name,
                "prompt" to cleanPrompt,
                "code" to cleanCode,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSnippet(
        snippetId: String,
        title: String,
        language: String,
        kind: SnippetKind,
        prompt: String,
        code: String,
    ): Result<Unit> {
        var docPath = "users/unauthenticated/snippets/$snippetId"
        return try {
            val uid = requireUserId()
            require(snippetId.isNotBlank()) { "Geçersiz kayıt kimliği." }
            val cleanTitle = title.trim().take(120).ifEmpty { "$language Parçası" }
            val cleanLang = language.trim().take(30).ifEmpty { "Text" }
            val cleanPrompt = prompt.trim().take(2000)
            val cleanCode = code.trim().take(30000)
            require(cleanCode.isNotEmpty()) { "Kod boş olamaz." }

            val docRef = db.collection("users").document(uid).collection("snippets").document(snippetId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "language" to cleanLang,
                    "kind" to kind.name,
                    "prompt" to cleanPrompt,
                    "code" to cleanCode,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSnippet(snippetId: String): Result<Unit> {
        var docPath = "users/unauthenticated/snippets/$snippetId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("snippets").document(snippetId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeServices(userId: String): Flow<List<CustomServiceSetting>> = flow {
        val path = "users/$userId/services"
        emitAll(
            db.collection("users").document(userId).collection("services")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomServiceSetting::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveService(
        name: String,
        category: ServiceCategory,
        endpointOrValue: String,
        notes: String,
        enabled: Boolean = true,
    ): Result<String> {
        var docPath = "users/unauthenticated/services"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Ayar adı boş olamaz." }
            val docRef = db.collection("users").document(uid).collection("services").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "category" to category.name,
                    "endpointOrValue" to endpointOrValue.trim().take(500),
                    "notes" to notes.trim().take(1000),
                    "enabled" to enabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateServiceEnabled(serviceId: String, enabled: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/services/$serviceId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("services").document(serviceId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteService(serviceId: String): Result<Unit> {
        var docPath = "users/unauthenticated/services/$serviceId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("services").document(serviceId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
