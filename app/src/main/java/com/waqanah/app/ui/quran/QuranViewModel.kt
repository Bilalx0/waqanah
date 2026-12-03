package com.waqanah.app.ui.quran

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.waqanah.app.WaqanahApplication
import com.waqanah.app.data.local.WaqanahPreferences
import com.waqanah.app.data.network.QuranApiService
import com.waqanah.app.data.repository.QuranRepositoryImpl
import com.waqanah.app.domain.model.AyahDetail
import com.waqanah.app.domain.model.Edition
import com.waqanah.app.domain.usecase.GetDailyAyahUseCase
import com.waqanah.app.domain.usecase.GetRecitersListUseCase
import com.waqanah.app.domain.usecase.GetTranslationsListUseCase
import com.waqanah.app.service.audio.AudioPlayerState
import com.waqanah.app.service.ayah.ShortAyah
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import kotlin.random.Random

data class QuranUiState(
    val isLoading: Boolean = true,
    val ayahDetail: AyahDetail? = null,
    val translations: List<Edition> = emptyList(),
    val reciters: List<Edition> = emptyList(),
    val selectedTranslationId: String = "en.sahih",
    val selectedReciterId: String = "ar.alafasy",
    val errorMessage: String? = null
)

class QuranViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as WaqanahApplication
    private val preferences = WaqanahPreferences(application)

    private val retrofit = Retrofit.Builder()
        .baseUrl(QuranApiService.BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val apiService = retrofit.create(QuranApiService::class.java)
    private val repository = QuranRepositoryImpl(apiService)

    private val getDailyAyahUseCase = GetDailyAyahUseCase(repository)
    private val getTranslationsListUseCase = GetTranslationsListUseCase(repository)
    private val getRecitersListUseCase = GetRecitersListUseCase(repository)

    val audioPlayer = app.audioController
    val audioPlayerState: StateFlow<AudioPlayerState> = audioPlayer.playerState

    private val _uiState = MutableStateFlow(QuranUiState())
    val uiState: StateFlow<QuranUiState> = _uiState.asStateFlow()

    private var currentSurah: Int = 2
    private var currentAyah: Int = 255
    private var currentShort: ShortAyah? = null
    private var displayJob: Job? = null

    init {
        loadMetadataAndInitialAyah()
    }

    fun loadCurrentAyah() {
        viewModelScope.launch {
            val currentDraw = app.ayahEngine.current()
            if (currentDraw != null) {
                if (currentDraw.ayah.surah == currentShort?.surah &&
                    currentDraw.ayah.ayah == currentShort?.ayah &&
                    _uiState.value.ayahDetail != null &&
                    _uiState.value.errorMessage == null
                ) {
                    return@launch
                }
                displayShortAyah(currentDraw.ayah)
            } else {
                _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
                fetchAyah(currentSurah, currentAyah)
            }
        }
    }

    private fun loadMetadataAndInitialAyah() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val savedTranslation = preferences.selectedTranslationFlow.first()
            val savedReciter = preferences.selectedReciterFlow.first()

            _uiState.value = _uiState.value.copy(
                selectedTranslationId = savedTranslation,
                selectedReciterId = savedReciter
            )

            getTranslationsListUseCase().collect { result ->
                result.onSuccess { translations ->
                    _uiState.value = _uiState.value.copy(translations = translations)
                }
            }

            getRecitersListUseCase().collect { result ->
                result.onSuccess { reciters ->
                    _uiState.value = _uiState.value.copy(reciters = reciters)
                }
            }

            loadCurrentAyah()
        }
    }

    fun fetchAyah(surah: Int, ayah: Int) {
        currentSurah = surah
        currentAyah = ayah
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val currentState = _uiState.value

            getDailyAyahUseCase(
                surahNumber = surah,
                ayahNumber = ayah,
                translationId = currentState.selectedTranslationId,
                reciterId = currentState.selectedReciterId
            ).collect { result ->
                result.onSuccess { detail ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        ayahDetail = detail,
                        errorMessage = null
                    )
                }.onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = error.localizedMessage ?: "Failed to load Ayah reflection"
                    )
                }
            }
        }
    }

    private fun showBundled(short: ShortAyah, translationText: String) {
        val detail = AyahDetail(
            number = 0,
            numberInSurah = short.ayah,
            surahNumber = short.surah,
            surahNameArabic = "",
            surahNameEnglish = "",
            arabicText = short.arabic,
            translationText = translationText,
            translationLanguage = "en",
            audioUrl = null
        )
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            ayahDetail = detail,
            errorMessage = null
        )
    }

    private fun enrich(short: ShortAyah) {
        displayJob?.cancel()
        val targetTranslation = _uiState.value.selectedTranslationId
        val targetReciter = _uiState.value.selectedReciterId

        displayJob = viewModelScope.launch {
            getDailyAyahUseCase(
                surahNumber = short.surah,
                ayahNumber = short.ayah,
                translationId = targetTranslation,
                reciterId = targetReciter
            ).collect { result ->
                result.onSuccess { networkDetail ->
                    if (currentShort?.surah == short.surah &&
                        currentShort?.ayah == short.ayah &&
                        _uiState.value.selectedTranslationId == targetTranslation &&
                        _uiState.value.selectedReciterId == targetReciter
                    ) {
                        val finalTranslation = if (targetTranslation == "en.sahih") short.english else networkDetail.translationText
                        val enriched = networkDetail.copy(
                            arabicText = short.arabic,
                            translationText = finalTranslation
                        )
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            ayahDetail = enriched,
                            errorMessage = null
                        )
                    }
                }.onFailure {
                    if (currentShort?.surah == short.surah &&
                        currentShort?.ayah == short.ayah &&
                        _uiState.value.selectedTranslationId == targetTranslation &&
                        _uiState.value.selectedReciterId == targetReciter
                    ) {
                        if (targetTranslation != "en.sahih") {
                            val currentDetail = _uiState.value.ayahDetail
                            if (currentDetail != null) {
                                _uiState.value = _uiState.value.copy(
                                    ayahDetail = currentDetail.copy(translationText = short.english)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun displayShortAyah(short: ShortAyah) {
        val previousShort = currentShort
        currentShort = short
        if (previousShort != null && (previousShort.surah != short.surah || previousShort.ayah != short.ayah)) {
            audioPlayer.stopAudio()
        }
        val initialTranslation = if (_uiState.value.selectedTranslationId == "en.sahih") short.english else ""
        showBundled(short, initialTranslation)
        enrich(short)
    }

    fun loadNextRandomAyah() {
        audioPlayer.stopAudio()
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val refreshed = app.ayahEngine.refresh()
            if (refreshed != null) {
                displayShortAyah(refreshed.ayah)
            } else {
                val popularSurahsAndAyahs = listOf(
                    Pair(1, 1), Pair(2, 255), Pair(2, 286), Pair(3, 190),
                    Pair(24, 35), Pair(36, 58), Pair(55, 13), Pair(67, 1), Pair(112, 1)
                )
                val nextPair = popularSurahsAndAyahs[Random.nextInt(popularSurahsAndAyahs.size)]
                fetchAyah(nextPair.first, nextPair.second)
            }
        }
    }

    fun selectTranslation(translationId: String) {
        _uiState.value = _uiState.value.copy(selectedTranslationId = translationId)
        viewModelScope.launch { preferences.updateTranslation(translationId) }
        val activeShort = currentShort
        if (activeShort != null) {
            displayShortAyah(activeShort)
        } else {
            fetchAyah(currentSurah, currentAyah)
        }
    }

    fun selectReciter(reciterId: String) {
        audioPlayer.stopAudio()
        _uiState.value = _uiState.value.copy(selectedReciterId = reciterId)
        viewModelScope.launch { preferences.updateReciter(reciterId) }
        val activeShort = currentShort
        if (activeShort != null) {
            displayShortAyah(activeShort)
        } else {
            fetchAyah(currentSurah, currentAyah)
        }
    }

    fun toggleAudioPlayback() {
        val currentAudioState = audioPlayerState.value
        val detail = _uiState.value.ayahDetail
        val audioUrl = detail?.audioUrl

        if (currentAudioState.isPlaying) {
            audioPlayer.pauseAudio()
        } else {
            if (audioUrl != null) {
                val title = app.getString(com.waqanah.app.R.string.surah_ref_format, detail.surahNumber, detail.numberInSurah)
                val artist = _uiState.value.reciters.find { it.identifier == _uiState.value.selectedReciterId }?.englishName
                audioPlayer.playAyah(audioUrl, title, artist)
            }
        }
    }
}
