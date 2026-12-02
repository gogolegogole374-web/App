package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ConceptRepository
import com.example.data.GeminiCreatorService
import com.example.model.ConceptStatus
import com.example.model.CreatorPresets
import com.example.model.DoctorAuditResult
import com.example.model.ThumbnailConcept
import com.example.model.TrendTopic
import com.example.model.ViralConcept
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "CreatorViewModel"

sealed interface AiUiState<out T> {
    data object Idle : AiUiState<Nothing>
    data object Loading : AiUiState<Nothing>
    data class Success<T>(val data: T) : AiUiState<T>
    data class Error(val message: String) : AiUiState<Nothing>
}

sealed interface ThumbnailGenState {
    data object Idle : ThumbnailGenState
    data object Loading : ThumbnailGenState
    data class Success(val bitmap: Bitmap) : ThumbnailGenState
    data class Error(val message: String) : ThumbnailGenState
}

sealed interface VaultUiState {
    data object Loading : VaultUiState
    data class Success(val concepts: List<ViralConcept>) : VaultUiState
    data class Error(val message: String) : VaultUiState
}

enum class CreatorTab(val route: String) {
    TRENDS("trends"),
    STUDIO("studio"),
    DOCTOR("doctor"),
    VAULT("vault")
}

class CreatorViewModel(
    private val repository: ConceptRepository,
    private val geminiService: GeminiCreatorService,
    private val currentUserId: String
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(CreatorTab.TRENDS)
    val selectedTab: StateFlow<CreatorTab> = _selectedTab.asStateFlow()

    // Trend Radar Inputs & State
    private val _trendNiche = MutableStateFlow(CreatorPresets.niches.first())
    val trendNiche: StateFlow<String> = _trendNiche.asStateFlow()

    private val _trendPlatform = MutableStateFlow(CreatorPresets.platforms.first())
    val trendPlatform: StateFlow<String> = _trendPlatform.asStateFlow()

    private val _trendSeed = MutableStateFlow("")
    val trendSeed: StateFlow<String> = _trendSeed.asStateFlow()

    private val _trendsState = MutableStateFlow<AiUiState<List<TrendTopic>>>(AiUiState.Idle)
    val trendsState: StateFlow<AiUiState<List<TrendTopic>>> = _trendsState.asStateFlow()

    // Concept Studio Inputs & State
    private val _studioTopic = MutableStateFlow("")
    val studioTopic: StateFlow<String> = _studioTopic.asStateFlow()

    private val _studioNiche = MutableStateFlow(CreatorPresets.niches.first())
    val studioNiche: StateFlow<String> = _studioNiche.asStateFlow()

    private val _studioPlatform = MutableStateFlow(CreatorPresets.platforms.first())
    val studioPlatform: StateFlow<String> = _studioPlatform.asStateFlow()

    private val _studioTone = MutableStateFlow(CreatorPresets.tones.first())
    val studioTone: StateFlow<String> = _studioTone.asStateFlow()

    private val _studioAudience = MutableStateFlow("")
    val studioAudience: StateFlow<String> = _studioAudience.asStateFlow()

    private val _conceptState = MutableStateFlow<AiUiState<ViralConcept>>(AiUiState.Idle)
    val conceptState: StateFlow<AiUiState<ViralConcept>> = _conceptState.asStateFlow()

    private val _isSavingConcept = MutableStateFlow(false)
    val isSavingConcept: StateFlow<Boolean> = _isSavingConcept.asStateFlow()

    private val _conceptSaved = MutableStateFlow(false)
    val conceptSaved: StateFlow<Boolean> = _conceptSaved.asStateFlow()

    private val _thumbnailPreviews = MutableStateFlow<Map<Int, ThumbnailGenState>>(emptyMap())
    val thumbnailPreviews: StateFlow<Map<Int, ThumbnailGenState>> = _thumbnailPreviews.asStateFlow()

    // Hook & Title Doctor Inputs & State
    private val _doctorHook = MutableStateFlow("")
    val doctorHook: StateFlow<String> = _doctorHook.asStateFlow()

    private val _doctorTitle = MutableStateFlow("")
    val doctorTitle: StateFlow<String> = _doctorTitle.asStateFlow()

    private val _doctorNiche = MutableStateFlow(CreatorPresets.niches.first())
    val doctorNiche: StateFlow<String> = _doctorNiche.asStateFlow()

    private val _doctorPlatform = MutableStateFlow(CreatorPresets.platforms.first())
    val doctorPlatform: StateFlow<String> = _doctorPlatform.asStateFlow()

    private val _doctorThumbnail = MutableStateFlow<Bitmap?>(null)
    val doctorThumbnail: StateFlow<Bitmap?> = _doctorThumbnail.asStateFlow()

    private val _doctorState = MutableStateFlow<AiUiState<DoctorAuditResult>>(AiUiState.Idle)
    val doctorState: StateFlow<AiUiState<DoctorAuditResult>> = _doctorState.asStateFlow()

    // Vault Realtime Firestore State
    val vaultState: StateFlow<VaultUiState> = repository.observeConcepts(currentUserId)
        .map<List<ViralConcept>, VaultUiState> { concepts ->
            val sorted = concepts.sortedByDescending { it.createdAt?.seconds ?: 0L }
            VaultUiState.Success(sorted)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing saved concepts", rootError)
            emit(VaultUiState.Error(rootError.localizedMessage ?: "Failed to load saved concepts."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = VaultUiState.Loading
        )

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    fun selectTab(tab: CreatorTab) {
        _selectedTab.value = tab
    }

    fun updateTrendNiche(niche: String) {
        _trendNiche.value = niche
    }

    fun updateTrendPlatform(platform: String) {
        _trendPlatform.value = platform
    }

    fun updateTrendSeed(seed: String) {
        _trendSeed.value = seed
    }

    fun analyzeTrends() {
        val niche = _trendNiche.value.trim().ifBlank { "Tech & AI" }
        val platform = _trendPlatform.value
        val seed = _trendSeed.value.trim()
        viewModelScope.launch {
            _trendsState.value = AiUiState.Loading
            try {
                val results = geminiService.analyzeTrendingTopics(niche, platform, seed)
                if (results.isEmpty()) {
                    _trendsState.value = AiUiState.Error("No trending angles returned. Try broadening your seed.")
                } else {
                    _trendsState.value = AiUiState.Success(results)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Trend analysis error", e)
                _trendsState.value = AiUiState.Error(e.localizedMessage ?: "Failed to analyze trends.")
            }
        }
    }

    fun sendTrendToStudio(trend: TrendTopic) {
        _studioTopic.value = trend.title.take(200)
        _studioNiche.value = _trendNiche.value
        _studioPlatform.value = _trendPlatform.value
        _studioAudience.value = "${trend.angle} (Trigger: ${trend.audienceTrigger})"
        _selectedTab.value = CreatorTab.STUDIO
    }

    fun updateStudioTopic(topic: String) {
        _studioTopic.value = topic.take(200)
    }

    fun updateStudioNiche(niche: String) {
        _studioNiche.value = niche.take(60)
    }

    fun updateStudioPlatform(platform: String) {
        _studioPlatform.value = platform.take(40)
    }

    fun updateStudioTone(tone: String) {
        _studioTone.value = tone.take(40)
    }

    fun updateStudioAudience(audience: String) {
        _studioAudience.value = audience.take(200)
    }

    fun generateViralConcept() {
        val topic = _studioTopic.value.trim()
        if (topic.isEmpty()) {
            _snackbarMessages.tryEmit("Enter a video topic or pick one from Trend Radar.")
            return
        }
        val niche = _studioNiche.value.trim().ifBlank { "General" }
        val platform = _studioPlatform.value
        val tone = _studioTone.value
        val audience = _studioAudience.value.trim()

        viewModelScope.launch {
            _conceptState.value = AiUiState.Loading
            _conceptSaved.value = false
            _thumbnailPreviews.value = emptyMap()
            try {
                val concept = geminiService.generateViralConcept(
                    topic = topic,
                    niche = niche,
                    platform = platform,
                    tone = tone,
                    audienceNotes = audience
                )
                _conceptState.value = AiUiState.Success(concept)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Concept generation error", e)
                _conceptState.value = AiUiState.Error(e.localizedMessage ?: "Failed to generate concept package.")
            }
        }
    }

    fun selectPrimaryHook(hookLine: String) {
        val current = (_conceptState.value as? AiUiState.Success)?.data ?: return
        _conceptState.value = AiUiState.Success(current.copy(selectedHook = hookLine.take(500)))
    }

    fun selectPrimaryTitle(titleText: String) {
        val current = (_conceptState.value as? AiUiState.Success)?.data ?: return
        _conceptState.value = AiUiState.Success(current.copy(selectedTitle = titleText.take(200)))
    }

    fun generateThumbnailPreview(index: Int, concept: ThumbnailConcept) {
        val currentPackage = (_conceptState.value as? AiUiState.Success)?.data ?: return
        viewModelScope.launch {
            _thumbnailPreviews.update { it + (index to ThumbnailGenState.Loading) }
            try {
                val bitmap = geminiService.generateThumbnailPreview(currentPackage.topic, concept)
                _thumbnailPreviews.update { it + (index to ThumbnailGenState.Success(bitmap)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Thumbnail image generation error", e)
                _thumbnailPreviews.update {
                    it + (index to ThumbnailGenState.Error(e.localizedMessage ?: "Thumbnail preview failed."))
                }
            }
        }
    }

    fun saveCurrentConceptToVault() {
        val currentPackage = (_conceptState.value as? AiUiState.Success)?.data ?: return
        if (_isSavingConcept.value) return
        viewModelScope.launch {
            _isSavingConcept.value = true
            val result = repository.saveConcept(currentPackage)
            _isSavingConcept.value = false
            result.onSuccess {
                _conceptSaved.value = true
                _snackbarMessages.tryEmit("Saved to your Creator Vault!")
            }.onFailure { error ->
                _snackbarMessages.tryEmit(error.localizedMessage ?: "Could not save concept.")
            }
        }
    }

    fun updateDoctorHook(hook: String) {
        _doctorHook.value = hook
    }

    fun updateDoctorTitle(title: String) {
        _doctorTitle.value = title
    }

    fun updateDoctorNiche(niche: String) {
        _doctorNiche.value = niche
    }

    fun updateDoctorPlatform(platform: String) {
        _doctorPlatform.value = platform
    }

    fun setDoctorThumbnail(bitmap: Bitmap?) {
        _doctorThumbnail.value = bitmap
    }

    fun runDoctorAudit() {
        val hook = _doctorHook.value.trim()
        val title = _doctorTitle.value.trim()
        val bitmap = _doctorThumbnail.value
        if (hook.isEmpty() && title.isEmpty() && bitmap == null) {
            _snackbarMessages.tryEmit("Add a draft hook, title, or thumbnail image to audit.")
            return
        }
        viewModelScope.launch {
            _doctorState.value = AiUiState.Loading
            try {
                val result = geminiService.auditDraft(
                    draftHook = hook,
                    draftTitle = title,
                    niche = _doctorNiche.value,
                    platform = _doctorPlatform.value,
                    thumbnailBitmap = bitmap
                )
                _doctorState.value = AiUiState.Success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Doctor audit error", e)
                _doctorState.value = AiUiState.Error(e.localizedMessage ?: "Audit failed.")
            }
        }
    }

    fun updateSavedConceptMeta(
        conceptId: String,
        status: ConceptStatus,
        notes: String,
        selectedHook: String,
        selectedTitle: String
    ) {
        viewModelScope.launch {
            val result = repository.updateConceptMeta(conceptId, status, notes, selectedHook, selectedTitle)
            result.onSuccess {
                _snackbarMessages.tryEmit("Updated concept pipeline.")
            }.onFailure { error ->
                _snackbarMessages.tryEmit(error.localizedMessage ?: "Failed to update concept.")
            }
        }
    }

    fun deleteSavedConcept(conceptId: String) {
        viewModelScope.launch {
            val result = repository.deleteConcept(conceptId)
            result.onSuccess {
                _snackbarMessages.tryEmit("Concept removed from Vault.")
            }.onFailure { error ->
                _snackbarMessages.tryEmit(error.localizedMessage ?: "Failed to delete concept.")
            }
        }
    }

    fun notifyMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }
}
