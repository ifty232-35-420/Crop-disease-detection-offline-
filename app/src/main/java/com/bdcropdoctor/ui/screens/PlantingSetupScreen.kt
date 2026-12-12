package com.bdcropdoctor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bdcropdoctor.R
import com.bdcropdoctor.data.PlantingGuide
import com.bdcropdoctor.data.SeasonInfo
import com.bdcropdoctor.ui.components.SeasonBadgeRow
import com.bdcropdoctor.ui.localizedString

private data class PlantingStep(val titleId: Int, val body: String)

/**
 * Step 2 of the Home planting flow: a five-step, season-aware planting setup
 * for one crop. Free of any post-scan disease or treatment content.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantingSetupScreen(
    guide: PlantingGuide?,
    season: SeasonInfo?,
    bengali: Boolean,
    speaking: Boolean,
    onBack: () -> Unit,
    onSpeak: () -> Unit,
    onStopSpeech: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(localizedString(R.string.planting_setup_title)) },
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
        if (guide == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = localizedString(R.string.planting_no_data),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            return@Scaffold
        }

        val seasonGuide = season?.let { guide.seasonFor(it.key) }
        val setup = guide.setup
        val status = seasonGuide?.status ?: "moderate"
        val waterLabel = localizedString(R.string.planting_water_label)
        val fertilizerLabel = localizedString(R.string.planting_fertilizer_label)
        val riskLabel = localizedString(R.string.weather_risk_title)

        val water = setup?.localizedWater(bengali).orEmpty()
        val fertilizer = setup?.localizedFertilizer(bengali).orEmpty()
        val wateringBody = listOfNotNull(
            water.takeIf { it.isNotBlank() }?.let { "$waterLabel: $it" },
            fertilizer.takeIf { it.isNotBlank() }?.let { "$fertilizerLabel: $it" }
        ).joinToString("\n\n")

        val precautions = setup?.localizedPrecautions(bengali).orEmpty()
        val risk = seasonGuide?.localizedRisk(bengali).orEmpty()
        val precautionsBody = listOfNotNull(
            precautions.takeIf { it.isNotBlank() },
            risk.takeIf { it.isNotBlank() }?.let { "$riskLabel: $it" }
        ).joinToString("\n\n")

        val steps = listOf(
            PlantingStep(
                R.string.planting_step_land,
                setup?.localizedLand(bengali).orEmpty()
            ),
            PlantingStep(
                R.string.planting_step_seed,
                setup?.localizedSeed(bengali).orEmpty()
            ),
            PlantingStep(
                R.string.planting_step_window,
                seasonGuide?.localizedWindow(bengali).orEmpty()
            ),
            PlantingStep(
                R.string.planting_step_water,
                wateringBody
            ),
            PlantingStep(
                R.string.planting_step_precautions,
                precautionsBody
            )
        ).filter { it.body.isNotBlank() }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = guide.localizedCrop(bengali),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    SeasonBadgeRow(
                        status = status,
                        bestSeason = guide.localizedBestSeason(bengali)
                    )
                    if (season != null) {
                        Text(
                            text = localizedString(
                                R.string.current_month_season,
                                season.localizedMonth(bengali),
                                season.localizedName(bengali)
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = localizedString(R.string.planting_steps_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = if (speaking) onStopSpeech else onSpeak) {
                    Text(
                        text = localizedString(
                            if (speaking) R.string.action_stop_voice else R.string.action_listen
                        )
                    )
                }
            }

            steps.forEachIndexed { index, step ->
                PlantingStepCard(
                    number = index + 1,
                    title = localizedString(step.titleId),
                    body = step.body
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = localizedString(R.string.planting_separate_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PlantingStepCard(number: Int, title: String, body: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = number.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
            Spacer(modifier = Modifier.width(2.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
