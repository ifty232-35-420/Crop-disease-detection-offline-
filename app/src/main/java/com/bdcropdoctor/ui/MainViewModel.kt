package com.bdcropdoctor.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bdcropdoctor.CropDoctorApp
import com.bdcropdoctor.data.BriefTreatment
import com.bdcropdoctor.data.Disease
import com.bdcropdoctor.data.PlantingGuide
import com.bdcropdoctor.data.SeasonInfo
import com.bdcropdoctor.data.SeedCatalog
import com.bdcropdoctor.data.WeatherSnapshot
import com.bdcropdoctor.data.buildPlantingNarration
import com.bdcropdoctor.ml.CropDiseaseClassifier
import com.bdcropdoctor.ml.SpeechController
import com.bdcropdoctor.ml.SpeechState
import com.bdcropdoctor.util.BitmapUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Screen {
    data object Home : Screen
    data object Camera : Screen
    data object CropChoice : Screen
    data object Result : Screen
    data object Library : Screen
    data object Planting : Screen
    data class PlantingSetup(val crop: String) : Screen
    data object SeedShop : Screen
    data class SeedCrop(val crop: String) : Screen
    data class Detail(val id: String) : Screen
}

enum class UiError {
    IMAGE_LOAD_FAILED
}

data class PredictionUi(
    val label: String,
    val confidence: Float,
    val disease: Disease?
)

data class CropCandidateUi(
    val label: String,
    val confidence: Float
)

data class UiState(
    val screen: Screen = Screen.Home,
    val image: Bitmap? = null,
    val predictions: List<PredictionUi> = emptyList(),
    val analyzing: Boolean = false,
    val modelReady: Boolean = false,
    val isCrop: Boolean? = null,
    val cropCandidates: List<CropCandidateUi> = emptyList(),
    val selectedCrop: String? = null,
    val forcedCrop: Boolean = false,
    val bengali: Boolean = false,
    val briefTreatment: BriefTreatment? = null,
    val plantingGuide: PlantingGuide? = null,
    val season: SeasonInfo? = null,
    val weather: WeatherSnapshot? = null,
    val weatherLoading: Boolean = false,
    val speechState: SpeechState? = null,
    val error: UiError? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as CropDoctorApp
    private val repository = app.diseaseRepository
    private val guideRepository = app.cropGuideRepository
    private val weatherRepository = app.weatherRepository
    private val speech = SpeechController(application)

    private val detector = CropDiseaseClassifier(
        application,
        modelFile = "leaf_detector.tflite",
        labelsFile = "leaf_labels.txt",
        defaultSize = 160
    )
    private val cropClassifier = CropDiseaseClassifier(
        application,
        modelFile = "crop_classifier.tflite",
        labelsFile = "crop_labels.txt",
        defaultSize = 160
    )
    private val cropClassifiers = CROP_LABELS.associateWith { crop ->
        val ensemble = ENSEMBLE_MODELS[crop]
        CropDiseaseClassifier(
            application,
            modelFile = "${crop}_model.tflite",
            labelsFile = "${crop}_labels.txt",
            defaultSize = 192,
            extraModelFile = ensemble?.first,
            extraWeight = ensemble?.second ?: 0.5f
        )
    }
    private val allClassifiers = listOf(detector, cropClassifier) + cropClassifiers.values
    private val modelsReady = allClassifiers.all { it.isReady }
    private val prefs = application.getSharedPreferences("cropdoctor_prefs", android.content.Context.MODE_PRIVATE)
    private val _uiState = MutableStateFlow(
        UiState(
            modelReady = modelsReady,
            bengali = prefs.getBoolean(
                KEY_BENGALI,
                java.util.Locale.getDefault().language == "bn"
            ),
            season = weatherRepository.seasonForNow(),
            weather = weatherRepository.cached()
        )
    )
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        speech.setListener { state ->
            _uiState.update { it.copy(speechState = state) }
        }
    }

    fun openCamera() = _uiState.update { it.copy(screen = Screen.Camera, error = null) }

    fun openLibrary() = _uiState.update { it.copy(screen = Screen.Library, error = null) }

    /**
     * Home screen pre-planting flow. Refreshes the device season with
     * Calendar.getInstance() via WeatherRepository.seasonForNow() on entry and
     * never touches the post-scan diagnosis state.
     */
    fun openPlanting() {
        speech.stop()
        _uiState.update {
            it.copy(
                screen = Screen.Planting,
                season = weatherRepository.seasonForNow(),
                speechState = null,
                error = null
            )
        }
    }

    fun openPlantingSetup(crop: String) {
        speech.stop()
        _uiState.update {
            it.copy(screen = Screen.PlantingSetup(crop), speechState = null)
        }
    }

    /** Step 1 of the Buy Seeds flow: the seven-crop catalog. */
    fun openSeedShop() = _uiState.update { it.copy(screen = Screen.SeedShop, error = null) }

    /** Step 2 of the Buy Seeds flow: all variants for one crop. */
    fun openSeedCrop(crop: String) =
        _uiState.update { it.copy(screen = Screen.SeedCrop(crop), error = null) }

    fun seedCatalog(): SeedCatalog = app.seedRepository.catalog()

    fun openDetail(id: String) = _uiState.update { it.copy(screen = Screen.Detail(id)) }

    fun setBengali(bengali: Boolean) {
        prefs.edit().putBoolean(KEY_BENGALI, bengali).apply()
        _uiState.update { it.copy(bengali = bengali) }
    }

    fun back() {
        val current = _uiState.value.screen
        if (current == Screen.Planting || current is Screen.PlantingSetup) {
            speech.stop()
        }
        _uiState.update { state ->
            when (state.screen) {
                Screen.Home -> state
                Screen.Camera -> state.copy(screen = Screen.Home)
                Screen.CropChoice -> state.copy(screen = Screen.Home, image = null)
                Screen.Result -> state.copy(
                    screen = Screen.Home,
                    image = null,
                    predictions = emptyList(),
                    isCrop = null,
                    briefTreatment = null,
                    plantingGuide = null,
                    speechState = null
                )
                Screen.Library -> state.copy(screen = Screen.Home)
                Screen.Planting -> state.copy(
                    screen = Screen.Home,
                    season = weatherRepository.seasonForNow(),
                    speechState = null
                )
                is Screen.PlantingSetup -> state.copy(screen = Screen.Planting, speechState = null)
                Screen.SeedShop -> state.copy(screen = Screen.Home)
                is Screen.SeedCrop -> state.copy(screen = Screen.SeedShop)
                is Screen.Detail -> state.copy(screen = Screen.Library)
            }
        }
    }

    fun onPhotoTaken(bitmap: Bitmap) {
        _uiState.update {
            it.copy(
                screen = Screen.CropChoice,
                image = bitmap,
                predictions = emptyList(),
                analyzing = false,
                isCrop = null,
                cropCandidates = emptyList(),
                selectedCrop = null,
                forcedCrop = false,
                briefTreatment = null,
                plantingGuide = null,
                speechState = null,
                error = null
            )
        }
    }

    fun onGalleryImage(uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                BitmapUtils.decodeUri(getApplication<Application>(), uri)
            }
            if (bitmap == null) {
                _uiState.update { it.copy(error = UiError.IMAGE_LOAD_FAILED) }
            } else {
                onPhotoTaken(bitmap)
            }
        }
    }

    /** crop == null means Auto-Detect through the Stage-1 router. */
    fun chooseCrop(crop: String?) {
        val bitmap = _uiState.value.image ?: return
        if (crop != null && !cropClassifiers.containsKey(crop)) return
        _uiState.update {
            it.copy(
                screen = Screen.Result,
                analyzing = true,
                isCrop = null,
                selectedCrop = crop,
                forcedCrop = crop != null,
                predictions = emptyList(),
                briefTreatment = null,
                plantingGuide = null,
                speechState = null
            )
        }
        viewModelScope.launch {
            if (crop != null) {
                runDiseaseModel(bitmap, crop, emptyList(), forced = true)
            } else {
                analyzeAuto(bitmap)
            }
        }
    }

    private suspend fun analyzeAuto(bitmap: Bitmap) {
        val gate = withContext(Dispatchers.Default) {
            detector.classify(bitmap, topK = 2)
        }
        val cropConfidence = gate.firstOrNull { it.label == "crop" }?.confidence ?: 0f
        val notCropConfidence = gate.firstOrNull { it.label == "not_crop" }?.confidence ?: 0f
        // Stem photos (e.g. jute stem rot) and close phone shots can score low on
        // the leaf gate; only reject when the detector is confidently not a crop.
        if (cropConfidence < CROP_THRESHOLD && notCropConfidence > NOT_CROP_THRESHOLD) {
            _uiState.update {
                it.copy(
                    predictions = emptyList(),
                    analyzing = false,
                    isCrop = false,
                    modelReady = modelsReady
                )
            }
            return
        }
        val cropCandidates = withContext(Dispatchers.Default) {
            cropClassifier.classify(bitmap, topK = 3)
        }.filter { cropClassifiers.containsKey(it.label) }
            .map { CropCandidateUi(it.label, it.confidence) }

        val topCrop = cropCandidates.firstOrNull()
        if (topCrop == null) {
            _uiState.update {
                it.copy(
                    predictions = emptyList(),
                    analyzing = false,
                    isCrop = false,
                    cropCandidates = emptyList(),
                    selectedCrop = null,
                    modelReady = modelsReady
                )
            }
            return
        }
        val selected = withContext(Dispatchers.Default) {
            pickCropCandidate(bitmap, topCrop, cropCandidates.getOrNull(1))
        }
        runDiseaseModel(bitmap, selected, cropCandidates, forced = false)
    }

    private suspend fun runDiseaseModel(
        bitmap: Bitmap,
        crop: String,
        cropCandidates: List<CropCandidateUi>,
        forced: Boolean
    ) {
        val cropModel = cropClassifiers[crop] ?: run {
            _uiState.update {
                it.copy(
                    predictions = emptyList(),
                    analyzing = false,
                    isCrop = false,
                    cropCandidates = cropCandidates,
                    selectedCrop = null,
                    modelReady = modelsReady
                )
            }
            return
        }
        val predictions = withContext(Dispatchers.Default) {
            cropModel.classify(bitmap)
        }
        val mapped = predictions.map { prediction ->
            PredictionUi(
                label = prediction.label,
                confidence = prediction.confidence,
                disease = repository.findByLabel(prediction.label)
            )
        }
        val topDisease = mapped.firstOrNull()?.disease
        val treatment = topDisease?.let { guideRepository.treatment(it.id) }
        val cropName = topDisease?.crop ?: crop
        val planting = guideRepository.plantingFor(cropName)
        _uiState.update {
            it.copy(
                predictions = mapped,
                analyzing = false,
                isCrop = true,
                cropCandidates = cropCandidates,
                selectedCrop = crop,
                forcedCrop = forced,
                briefTreatment = treatment,
                plantingGuide = planting,
                season = weatherRepository.seasonForNow(),
                modelReady = modelsReady
            )
        }
    }

    fun setWeatherChip(kind: String) {
        val (desc, descBn, temp, humidity) = when (kind) {
            "sunny" -> Quad("Sunny", "রোদ", 32, 45)
            "cloudy" -> Quad("Cloudy", "মেঘলা", 28, 70)
            "rainy" -> Quad("Rainy", "বৃষ্টি", 26, 90)
            else -> return
        }
        _uiState.update {
            it.copy(
                weather = WeatherSnapshot(
                    temperatureC = temp,
                    humidity = humidity,
                    rainfallMm = if (kind == "rainy") 8.0 else 0.0,
                    description = desc,
                    descriptionBn = descBn,
                    isLive = false,
                    fetchedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun refreshWeather() {
        if (_uiState.value.weatherLoading) return
        _uiState.update { it.copy(weatherLoading = true) }
        viewModelScope.launch {
            val live = withContext(Dispatchers.IO) { weatherRepository.fetch() }
            _uiState.update {
                it.copy(
                    weather = live ?: weatherRepository.cached() ?: it.weather,
                    weatherLoading = false,
                    season = weatherRepository.seasonForNow()
                )
            }
        }
    }

    fun speakTreatment(bengali: Boolean) {
        val state = _uiState.value
        val treatment = state.briefTreatment
        val text = when {
            treatment != null -> treatment.localizedNarration(bengali)
            else -> {
                val disease = state.predictions.firstOrNull()?.disease ?: return
                com.bdcropdoctor.data.buildNarration(
                    bengali = bengali,
                    symptoms = disease.localizedSymptoms(bengali),
                    cause = disease.localizedCause(bengali),
                    cultural = disease.localizedCultural(bengali),
                    chemical = disease.localizedChemical(bengali),
                    prevention = disease.localizedPrevention(bengali)
                )
            }
        }
        if (text.isBlank()) return
        speech.speak(text, bengali)
    }

    fun stopSpeech() = speech.stop()

    fun clearSpeechState() = _uiState.update { it.copy(speechState = null) }

    fun plantingGuides(): List<PlantingGuide> = guideRepository.allPlanting()

    fun plantingFor(crop: String): PlantingGuide? = guideRepository.plantingFor(crop)

    /** Number of supported crops whose status is ideal or moderate this season. */
    fun recommendedPlantingCount(): Int {
        val season = _uiState.value.season ?: weatherRepository.seasonForNow()
        return guideRepository.allPlanting().count { guide ->
            guide.seasonFor(season.key)?.isOff() == false
        }
    }

    /** Speaks the five-step pre-planting setup, separate from disease-treatment TTS. */
    fun speakPlanting(crop: String, bengali: Boolean) {
        val guide = guideRepository.plantingFor(crop) ?: return
        val season = _uiState.value.season ?: weatherRepository.seasonForNow()
        val seasonGuide = guide.seasonFor(season.key)
        val setup = guide.setup
        val text = buildPlantingNarration(
            bengali = bengali,
            crop = guide.localizedCrop(bengali),
            land = setup?.localizedLand(bengali).orEmpty(),
            seed = setup?.localizedSeed(bengali).orEmpty(),
            window = seasonGuide?.localizedWindow(bengali).orEmpty(),
            water = setup?.localizedWater(bengali).orEmpty(),
            fertilizer = setup?.localizedFertilizer(bengali).orEmpty(),
            precautions = setup?.localizedPrecautions(bengali).orEmpty()
        )
        if (text.isBlank()) return
        speech.speak(text, bengali)
    }

    fun clearError() = _uiState.update { it.copy(error = null) }

    fun selectCrop(crop: String) {
        val bitmap = _uiState.value.image ?: return
        if (!cropClassifiers.containsKey(crop)) return
        _uiState.update { it.copy(analyzing = true, selectedCrop = crop, predictions = emptyList()) }
        viewModelScope.launch {
            runDiseaseModel(bitmap, crop, _uiState.value.cropCandidates, forced = true)
        }
    }

    fun diseases(): List<Disease> = repository.all()

    fun search(query: String): List<Disease> = repository.search(query)

    fun disease(id: String): Disease? = repository.find(id)

    private fun pickCropCandidate(
        bitmap: Bitmap,
        top: CropCandidateUi,
        second: CropCandidateUi?
    ): String {
        // If the router is unsure, prefer the stronger disease prediction among top-2 crops.
        val margin = top.confidence - (second?.confidence ?: 0f)
        if (second == null || top.confidence >= 0.75f || margin >= 0.20f) return top.label
        val topBest = bestDiseaseScore(bitmap, top.label)
        val secondBest = bestDiseaseScore(bitmap, second.label)
        return if (secondBest - topBest > 0.08f) second.label else top.label
    }

    private fun bestDiseaseScore(bitmap: Bitmap, crop: String): Float {
        val model = cropClassifiers[crop] ?: return -1f
        return model.classify(bitmap, topK = 1).firstOrNull()?.confidence ?: -1f
    }

    override fun onCleared() {
        speech.shutdown()
        allClassifiers.forEach { it.close() }
        super.onCleared()
    }

    companion object {
        private const val KEY_BENGALI = "bengali"
    }
}

val CROP_LABELS = listOf(
    "banana",
    "chili",
    "jute",
    "mango",
    "potato",
    "rice",
    "tomato"
)

fun cropDisplayName(crop: String, bengali: Boolean): String = when (crop) {
    "banana" -> if (bengali) "কলা" else "Banana"
    "chili" -> if (bengali) "মরিচ" else "Chili"
    "jute" -> if (bengali) "পাট" else "Jute"
    "mango" -> if (bengali) "আম" else "Mango"
    "potato" -> if (bengali) "আলু" else "Potato"
    "rice" -> if (bengali) "ধান" else "Rice"
    "tomato" -> if (bengali) "টমেটো" else "Tomato"
    else -> crop
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

private const val CROP_THRESHOLD = 0.35f
private const val NOT_CROP_THRESHOLD = 0.80f

/** Crops where averaging the shipped model with a retrain is a net win. */
private val ENSEMBLE_MODELS = mapOf(
    "banana" to ("banana_model_extra.tflite" to 0.5f),
    "chili" to ("chili_model_extra.tflite" to 0.7f),
    "potato" to ("potato_model_extra.tflite" to 0.5f)
)
