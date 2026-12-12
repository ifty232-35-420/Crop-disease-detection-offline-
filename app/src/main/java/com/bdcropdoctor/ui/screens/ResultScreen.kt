package com.bdcropdoctor.ui.screens

import com.bdcropdoctor.ui.localizedString

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bdcropdoctor.R
import com.bdcropdoctor.data.BriefTreatment
import com.bdcropdoctor.data.Disease
import com.bdcropdoctor.ui.PredictionUi
import com.bdcropdoctor.ui.UiState
import com.bdcropdoctor.ui.components.InfoBlock
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(
    state: UiState,
    bengali: Boolean,
    onBack: () -> Unit,
    onScanAgain: () -> Unit,
    onSelectCrop: (String) -> Unit,
    onSpeak: () -> Unit,
    onStopSpeech: () -> Unit,
    onClearSpeech: () -> Unit,
    onRefreshWeather: () -> Unit,
    onWeatherChip: (String) -> Unit,
    onToggleLanguage: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(localizedString(R.string.result_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(localizedString(R.string.action_back))
                    }
                },
                actions = {
                    TextButton(onClick = onToggleLanguage) {
                        Text(if (bengali) "English" else "বাংলা")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (state.analyzing) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(16.dp))
                Text(localizedString(R.string.analyzing))
            }
            return@Scaffold
        }

        val notCrop = state.isCrop == false

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            state.image?.let { bitmap ->
                Card(shape = MaterialTheme.shapes.large) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                    )
                }
            }

            if (!state.modelReady) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = localizedString(R.string.model_missing_title),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = localizedString(R.string.model_missing_message),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else if (notCrop) {
                NotCropCard()
            } else {
                val top = state.predictions.firstOrNull()
                if (top != null) {
                    val healthy = top.disease?.healthy == true || top.label.endsWith("_healthy")
                    val cropName = top.disease?.localizedCrop(bengali) ?: top.label
                    if (state.cropCandidates.size > 1) {
                        CropOverrideCard(
                            candidates = state.cropCandidates,
                            selectedCrop = state.selectedCrop,
                            onSelectCrop = onSelectCrop
                        )
                    }
                    HealthStatusCard(healthy = healthy, cropName = cropName)
                    Text(
                        text = localizedString(R.string.top_predictions),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    state.predictions.take(3).forEach { prediction ->
                        PredictionRow(prediction = prediction, bengali = bengali)
                    }
                    if (top.confidence < LOW_CONFIDENCE) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        ) {
                            Text(
                                text = localizedString(R.string.low_confidence_warning),
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    val disease = top.disease
                    if (disease != null || state.briefTreatment != null) {
                        DetailedTreatmentCard(
                            disease = disease,
                            treatment = state.briefTreatment,
                            bengali = bengali,
                            speaking = state.speechState == com.bdcropdoctor.ml.SpeechState.Speaking,
                            onSpeak = onSpeak,
                            onStop = onStopSpeech
                        )
                    } else {
                        Text(
                            text = localizedString(R.string.no_disease_matched),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    state.speechState?.let { speechState ->
                        if (speechState == com.bdcropdoctor.ml.SpeechState.BanglaVoiceMissing) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Text(
                                    text = localizedString(R.string.bangla_voice_missing),
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            TextButton(onClick = onClearSpeech) {
                                Text(localizedString(R.string.action_close))
                            }
                        } else if (speechState == com.bdcropdoctor.ml.SpeechState.Unavailable) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Text(
                                    text = localizedString(R.string.tts_unavailable),
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            TextButton(onClick = onClearSpeech) {
                                Text(localizedString(R.string.action_close))
                            }
                        }
                    }
                    PlantingWeatherCard(
                        guide = state.plantingGuide,
                        season = state.season,
                        weather = state.weather,
                        weatherLoading = state.weatherLoading,
                        bengali = bengali,
                        onRefreshWeather = onRefreshWeather,
                        onWeatherChip = onWeatherChip
                    )
                }
            }

            Button(
                onClick = onScanAgain,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    localizedString(
                        if (notCrop) R.string.action_click_again else R.string.action_scan_again
                    )
                )
            }

            Text(
                text = localizedString(R.string.disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HealthStatusCard(healthy: Boolean, cropName: String) {
    val container = if (healthy) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val content = if (healthy) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = container,
            contentColor = content
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = localizedString(
                    if (healthy) R.string.status_healthy else R.string.status_diseased
                ),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = localizedString(
                    if (healthy) R.string.status_healthy_message else R.string.status_diseased_message,
                    cropName
                ),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun NotCropCard() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = localizedString(R.string.not_crop_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = localizedString(R.string.not_crop_message),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun DetailedTreatmentCard(
    disease: Disease?,
    treatment: BriefTreatment?,
    bengali: Boolean,
    speaking: Boolean,
    onSpeak: () -> Unit,
    onStop: () -> Unit
) {
    val symptoms = treatment?.localizedSymptoms(bengali)
        ?: disease?.localizedSymptoms(bengali).orEmpty()
    val cause = treatment?.localizedCause(bengali)
        ?: disease?.localizedCause(bengali).orEmpty()
    val cultural = treatment?.localizedCultural(bengali)
        ?: disease?.localizedCultural(bengali).orEmpty()
    val chemical = treatment?.localizedChemical(bengali)
        ?: disease?.localizedChemical(bengali).orEmpty()
    val prevention = treatment?.localizedPrevention(bengali)
        ?: disease?.localizedPrevention(bengali).orEmpty()

    if (symptoms.isBlank() && cause.isBlank() && cultural.isBlank() &&
        chemical.isBlank() && prevention.isBlank()
    ) {
        return
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = localizedString(R.string.detailed_treatment_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = if (speaking) onStop else onSpeak) {
                    Text(
                        text = localizedString(
                            if (speaking) R.string.action_stop_voice else R.string.action_listen
                        )
                    )
                }
            }
            disease?.let {
                Text(
                    text = it.localizedName(bengali),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = localizedString(R.string.crop_label) + ": " + it.localizedCrop(bengali),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            if (symptoms.isNotBlank()) {
                InfoBlock(
                    title = localizedString(R.string.symptoms_title),
                    body = symptoms
                )
            }
            if (cause.isNotBlank()) {
                InfoBlock(
                    title = localizedString(R.string.cause_title),
                    body = cause
                )
            }
            if (cultural.isNotBlank()) {
                InfoBlock(
                    title = localizedString(R.string.cultural_title),
                    body = cultural
                )
            }
            if (chemical.isNotBlank()) {
                InfoBlock(
                    title = localizedString(R.string.chemical_title),
                    body = chemical
                )
            }
            if (prevention.isNotBlank()) {
                InfoBlock(
                    title = localizedString(R.string.prevention_next_title),
                    body = prevention
                )
            }
        }
    }
}

@Composable
private fun PlantingWeatherCard(
    guide: com.bdcropdoctor.data.PlantingGuide?,
    season: com.bdcropdoctor.data.SeasonInfo?,
    weather: com.bdcropdoctor.data.WeatherSnapshot?,
    weatherLoading: Boolean,
    bengali: Boolean,
    onRefreshWeather: () -> Unit,
    onWeatherChip: (String) -> Unit
) {
    if (guide == null && season == null) return
    val seasonGuide = guide?.let { g -> season?.let { s -> g.seasonFor(s.key) } }
    val bestSeason = guide?.localizedBestSeason(bengali).orEmpty()
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (guide != null) {
                    localizedString(R.string.season_for_crop_title, guide.localizedCrop(bengali))
                } else {
                    localizedString(R.string.planting_title)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (season != null) {
                Text(
                    text = localizedString(
                        R.string.current_month_season,
                        season.localizedMonth(bengali),
                        season.localizedName(bengali)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (seasonGuide != null) {
                SeasonBadges(
                    status = seasonGuide.status,
                    bestSeason = bestSeason,
                    bengali = bengali
                )
                if (seasonGuide.localizedCare(bengali).isNotBlank()) {
                    InfoBlock(
                        title = localizedString(R.string.seasonal_care_title),
                        body = seasonGuide.localizedCare(bengali)
                    )
                }
                if (seasonGuide.localizedWindow(bengali).isNotBlank()) {
                    InfoBlock(
                        title = localizedString(R.string.planting_window_title),
                        body = seasonGuide.localizedWindow(bengali)
                    )
                }
                if (seasonGuide.localizedRisk(bengali).isNotBlank()) {
                    InfoBlock(
                        title = localizedString(R.string.weather_risk_title),
                        body = seasonGuide.localizedRisk(bengali)
                    )
                }
            } else if (season != null) {
                InfoBlock(
                    title = localizedString(R.string.season_title),
                    body = season.localizedName(bengali)
                )
                Text(
                    text = season.localizedAdvice(bengali),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        weatherLoading -> localizedString(R.string.weather_loading)
                        weather != null && weather.isLive -> localizedString(
                            R.string.weather_live,
                            weather.temperatureC ?: 0,
                            weather.humidity ?: 0
                        )
                        weather != null && System.currentTimeMillis() - weather.fetchedAt < 60_000L ->
                            localizedString(
                                R.string.weather_manual,
                                weather.temperatureC ?: 0,
                                weather.humidity ?: 0
                            )
                        weather != null -> localizedString(R.string.weather_cached)
                        else -> localizedString(R.string.weather_offline)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onRefreshWeather, enabled = !weatherLoading) {
                    Text(localizedString(R.string.action_refresh_weather))
                }
            }
            val adviceId = when {
                weather == null -> null
                (weather.rainfallMm ?: 0.0) > 0.5 || weather.description.contains("Rain", true) ->
                    R.string.advice_rain
                (weather.humidity ?: 0) >= 80 -> R.string.advice_humid
                (weather.temperatureC ?: 0) >= 33 -> R.string.advice_hot
                else -> R.string.advice_clear
            }
            if (adviceId != null) {
                InfoBlock(
                    title = localizedString(R.string.today_advice_title),
                    body = localizedString(adviceId)
                )
            }
            Text(
                text = localizedString(R.string.weather_chips_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "sunny" to R.string.weather_chip_sunny,
                    "cloudy" to R.string.weather_chip_cloudy,
                    "rainy" to R.string.weather_chip_rainy
                ).forEach { (kind, id) ->
                    androidx.compose.material3.AssistChip(
                        onClick = { onWeatherChip(kind) },
                        label = { Text(localizedString(id)) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeasonBadges(status: String, bestSeason: String, bengali: Boolean) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SeasonStatusBadge(status = status, bengali = bengali)
        if (bestSeason.isNotBlank()) {
            BestSeasonBadge(bestSeason = bestSeason)
        }
    }
}

@Composable
private fun BestSeasonBadge(bestSeason: String) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Text(
            text = localizedString(R.string.best_season_chip, bestSeason),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SeasonStatusBadge(status: String, bengali: Boolean) {
    val ideal = status.equals("ideal", ignoreCase = true)
    val off = status.equals("off", ignoreCase = true)
    val container = when {
        ideal -> MaterialTheme.colorScheme.primaryContainer
        off -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val content = when {
        ideal -> MaterialTheme.colorScheme.onPrimaryContainer
        off -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onTertiaryContainer
    }
    val labelId = when {
        ideal -> R.string.status_ideal
        off -> R.string.status_off
        else -> R.string.status_moderate
    }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = container,
            contentColor = content
        )
    ) {
        Text(
            text = localizedString(labelId),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CropOverrideCard(
    candidates: List<com.bdcropdoctor.ui.CropCandidateUi>,
    selectedCrop: String?,
    onSelectCrop: (String) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = localizedString(R.string.detected_crop_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                candidates.take(3).forEach { c ->
                    val selected = c.label == selectedCrop
                    androidx.compose.material3.FilterChip(
                        selected = selected,
                        onClick = { onSelectCrop(c.label) },
                        label = { Text("${c.label} ${(c.confidence * 100).roundToInt()}%") }
                    )
                }
            }
        }
    }
}

@Composable
private fun PredictionRow(prediction: PredictionUi, bengali: Boolean) {
    val name = prediction.disease?.localizedName(bengali) ?: prediction.label
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${(prediction.confidence * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge
            )
        }
        LinearProgressIndicator(
            progress = { prediction.confidence.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private const val LOW_CONFIDENCE = 0.6f
