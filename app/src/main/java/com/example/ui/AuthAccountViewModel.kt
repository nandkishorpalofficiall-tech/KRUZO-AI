package com.example.ui

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.firebase.AccountUiState
import com.example.firebase.CloudAiResult
import com.example.firebase.CloudVoiceAssistantRepository
import com.example.firebase.EmailOtpAuthHelper
import com.example.firebase.RemoteAppConfig
import com.example.firebase.TranscriptItem
import com.example.firebase.UserProfile
import com.example.firebase.UserRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Per-user ViewModel keyed by Firebase UID. Manages Firestore profile sync,
 * voice selection, opt-in transcript saving, daily 50-request quota, problem reports,
 * data export, account deletion, and cloud AI assistant queries.
 */
class AuthAccountViewModel(
    application: Application,
    val userId: String
) : AndroidViewModel(application) {

    val userRepository = UserRepository(application)
    val cloudAssistant = CloudVoiceAssistantRepository(application, userRepository)

    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    private val _todayUsage = MutableStateFlow(0L)
    val todayUsage: StateFlow<Long> = _todayUsage.asStateFlow()

    private val _transcripts = MutableStateFlow<List<TranscriptItem>>(emptyList())
    val transcripts: StateFlow<List<TranscriptItem>> = _transcripts.asStateFlow()

    private val _actionState = MutableStateFlow<AccountUiState>(AccountUiState.Idle)
    val actionState: StateFlow<AccountUiState> = _actionState.asStateFlow()

    private val _assistantState = MutableStateFlow<CloudAiResult?>(null)
    val assistantState: StateFlow<CloudAiResult?> = _assistantState.asStateFlow()

    private val _assistantLoading = MutableStateFlow(false)
    val assistantLoading: StateFlow<Boolean> = _assistantLoading.asStateFlow()

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    init {
        viewModelScope.launch {
            userRepository.observeProfile(userId).collect { _profile.value = it }
        }
        viewModelScope.launch {
            userRepository.observeTodayUsage(userId).collect { _todayUsage.value = it }
        }
        viewModelScope.launch {
            userRepository.observeTranscripts(userId).collect { _transcripts.value = it }
        }
    }

    fun selectCloudVoice(voice: String, availableVoices: List<String> = emptyList()) {
        val allowed = availableVoices.ifEmpty { listOf("Kore", "Puck", "Zephyr", "Charon", "Aoede") }
        val chosen = if (voice in allowed) voice else allowed.first()
        viewModelScope.launch {
            _actionState.value = AccountUiState.Loading
            try {
                userRepository.updatePreferredVoice(chosen)
                _actionState.value = AccountUiState.Success("Voice changed to $chosen.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AuthAccountVM", "selectCloudVoice failed")
                _actionState.value = AccountUiState.Error("Couldn't save voice choice. Check your connection.")
            }
        }
    }

    fun setSaveHistoryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            _actionState.value = AccountUiState.Loading
            try {
                userRepository.updateSaveHistoryEnabled(enabled)
                val msg = if (enabled) {
                    "Text transcript history enabled."
                } else {
                    "History turned off. New messages won't be saved."
                }
                _actionState.value = AccountUiState.Success(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AuthAccountVM", "setSaveHistoryEnabled failed", e)
                _actionState.value = AccountUiState.Error("Couldn't update history preference.")
            }
        }
    }

    fun clearSavedTranscripts() {
        viewModelScope.launch {
            _actionState.value = AccountUiState.Loading
            try {
                userRepository.clearAllTranscripts()
                _actionState.value = AccountUiState.Success("Saved transcripts cleared.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AuthAccountVM", "clearSavedTranscripts failed", e)
                _actionState.value = AccountUiState.Error("Couldn't clear transcripts right now.")
            }
        }
    }

    fun askCloudAssistant(
        prompt: String,
        remoteConfig: RemoteAppConfig = RemoteAppConfig.DEFAULT,
        onReply: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            _assistantLoading.value = true
            _assistantState.value = null
            try {
                val safeCfg = remoteConfig.sanitized()
                val saveOptIn = _profile.value?.saveHistoryEnabled == true
                val voiceUsed = _profile.value?.preferredVoice
                    ?.takeIf { it in safeCfg.availableVoices }
                    ?: safeCfg.defaultVoice
                if (saveOptIn) {
                    try {
                        userRepository.addTranscriptIfOptedIn("user", prompt, null, true)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w("AuthAccountVM", "Saving user transcript failed")
                    }
                }
                val result = cloudAssistant.ask(prompt, safeCfg)
                _assistantState.value = result
                if (result is CloudAiResult.Success) {
                    if (saveOptIn) {
                        try {
                            userRepository.addTranscriptIfOptedIn(
                                "assistant",
                                result.text,
                                voiceUsed,
                                true
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.w("AuthAccountVM", "Saving assistant transcript failed", e)
                        }
                    }
                    onReply?.invoke(result.text)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AuthAccountVM", "askCloudAssistant failed", e)
                _assistantState.value = CloudAiResult.Error("AI request failed right now. Please try again.")
            } finally {
                _assistantLoading.value = false
            }
        }
    }

    fun submitProblemReport(category: String, message: String) {
        viewModelScope.launch {
            _actionState.value = AccountUiState.Loading
            try {
                userRepository.submitProblemReport(category, message)
                _actionState.value = AccountUiState.Success("Thanks! Your report was saved.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                _actionState.value = AccountUiState.Error(e.message ?: "Please enter more details.")
            } catch (e: Exception) {
                Log.e("AuthAccountVM", "submitProblemReport failed", e)
                _actionState.value = AccountUiState.Error("Couldn't submit report. Check your connection.")
            }
        }
    }

    fun exportMyData() {
        viewModelScope.launch {
            _actionState.value = AccountUiState.Loading
            try {
                val json = userRepository.exportUserDataJson()
                _exportedJson.value = json
                _actionState.value = AccountUiState.Success("Data export ready to share.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AuthAccountVM", "exportMyData failed", e)
                _actionState.value = AccountUiState.Error("Couldn't export your data right now.")
            }
        }
    }

    fun consumeExportedJson() {
        _exportedJson.value = null
    }

    fun clearActionState() {
        _actionState.value = AccountUiState.Idle
    }

    fun signOut(context: Context, onComplete: () -> Unit) {
        viewModelScope.launch {
            EmailOtpAuthHelper.signOut()
            onComplete()
        }
    }

    fun deleteAccount(context: Context, onDeleted: () -> Unit) {
        viewModelScope.launch {
            _actionState.value = AccountUiState.Loading
            val result = userRepository.deleteAllUserDataAndAccount(context)
            result.fold(
                onSuccess = {
                    _actionState.value = AccountUiState.Success("Account, cloud data, and local data deleted.")
                    onDeleted()
                },
                onFailure = { err ->
                    val needsRelogin = err is FirebaseAuthRecentLoginRequiredException ||
                        err.message?.contains("recent", ignoreCase = true) == true
                    val msg = if (needsRelogin) {
                        "For security, please log out, sign back in with your email OTP, and tap delete again."
                    } else {
                        "Couldn't finish account deletion. Check your connection and try again."
                    }
                    _actionState.value = AccountUiState.Error(msg)
                }
            )
        }
    }

    companion object {
        fun factory(application: Application, userId: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AuthAccountViewModel(application, userId) as T
                }
            }
    }
}

fun currentFirebaseUid(): String? = Firebase.auth.currentUser?.uid
