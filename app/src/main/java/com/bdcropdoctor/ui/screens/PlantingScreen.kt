package com.bdcropdoctor.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bdcropdoctor.R
import com.bdcropdoctor.data.PlantingGuide
import com.bdcropdoctor.data.SeasonInfo
import com.bdcropdoctor.ui.components.SeasonStatusBadge
import com.bdcropdoctor.ui.localizedString

/**
 * Step 1 of the Home planting flow: crops for the detected Bangladesh season.
 * This screen is completely independent of the leaf-scan Result screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantingScreen(
    guides: List<PlantingGuide>,
    season: SeasonInfo?,
    bengali: Boolean,
    onBack: () -> Unit,
    onOpenCrop: (String) -> Unit,
    onToggleLanguage: () -> Unit
) {
    var showAll by rememberSaveable { mutableStateOf(false) }

    val ranked = guides
        .map { guide -> guide to (guide.seasonFor(season?.key ?: "")?.status ?: "moderate") }
        .sortedWith(compareBy({ statusRank(it.second) }, { it.first.crop }))
    val recommended = ranked.filter { statusRank(it.second) <= 1 }
    val visible = if (showAll) ranked else recommended

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(localizedString(R.string.planting_screen_title)) },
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
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (season != null) {
                        Text(
                            text = localizedString(
                                R.string.current_month_season,
                                season.localizedMonth(bengali),
                                season.localizedName(bengali)
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = season.localizedAdvice(bengali),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        Text(
                            text = localizedString(R.string.planting_screen_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showAll,
                    onClick = { showAll = false },
                    label = { Text(localizedString(R.string.planting_recommended_tab)) }
                )
                FilterChip(
                    selected = showAll,
                    onClick = { showAll = true },
                    label = { Text(localizedString(R.string.planting_all_tab)) }
                )
            }

            Text(
                text = if (showAll) {
                    localizedString(R.string.planting_all_count, ranked.size)
                } else {
                    localizedString(R.string.planting_recommended_count, recommended.size)
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            if (visible.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = localizedString(R.string.planting_no_recommended),
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            visible.forEach { (guide, status) ->
                CropSeasonCard(
                    guide = guide,
                    status = status,
                    bengali = bengali,
                    onClick = { onOpenCrop(guide.crop) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = localizedString(R.string.planting_separate_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CropSeasonCard(
    guide: PlantingGuide,
    status: String,
    bengali: Boolean,
    onClick: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = guide.localizedCrop(bengali),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = localizedString(
                        R.string.best_season_chip,
                        guide.localizedBestSeason(bengali)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = localizedString(R.string.planting_crop_steps_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            SeasonStatusBadge(status = status)
        }
    }
}

private fun statusRank(status: String?): Int = when {
    status.equals("ideal", ignoreCase = true) -> 0
    status.equals("off", ignoreCase = true) -> 2
    else -> 1
}
