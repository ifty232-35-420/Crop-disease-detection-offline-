package com.bdcropdoctor.ui.screens

import com.bdcropdoctor.ui.localizedString

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bdcropdoctor.R
import com.bdcropdoctor.data.SeasonInfo

@Composable
fun HomeScreen(
    modelReady: Boolean,
    diseaseCount: Int,
    season: SeasonInfo?,
    recommendedPlantingCount: Int,
    seedCropCount: Int,
    seedVariantCount: Int,
    seedHotline: String,
    bengali: Boolean,
    onToggleLanguage: () -> Unit,
    onScan: () -> Unit,
    onGallery: () -> Unit,
    onLibrary: () -> Unit,
    onPlanting: () -> Unit,
    onBuySeeds: () -> Unit
) {
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_leaf),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
                Column {
                    Text(
                        text = localizedString(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = localizedString(R.string.app_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                LanguageToggle(bengali = bengali, onToggle = onToggleLanguage)
            }

            Text(
                text = localizedString(R.string.home_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = localizedString(R.string.home_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onScan,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = MaterialTheme.shapes.large
            ) {
                Text(
                    text = localizedString(R.string.action_take_photo),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            OutlinedButton(
                onClick = onGallery,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = MaterialTheme.shapes.large
            ) {
                Text(
                    text = localizedString(R.string.action_choose_gallery),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            OutlinedButton(
                onClick = onLibrary,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = MaterialTheme.shapes.large
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = localizedString(R.string.action_open_library),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = localizedString(R.string.disease_count, diseaseCount),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            // Pre-planting entry point, kept separate from the leaf-scan flow.
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onPlanting)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = localizedString(R.string.planting_entry_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = localizedString(R.string.planting_entry_subtitle),
                        style = MaterialTheme.typography.bodySmall
                    )
                    season?.let {
                        Text(
                            text = localizedString(
                                R.string.current_month_season,
                                it.localizedMonth(bengali),
                                it.localizedName(bengali)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = localizedString(
                            R.string.planting_recommended_count,
                            recommendedPlantingCount
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Offline seed catalog with phone ordering, independent of scanning.
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onBuySeeds)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = localizedString(R.string.seed_home_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = localizedString(R.string.seed_home_subtitle),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = localizedString(
                            R.string.seed_home_meta,
                            seedCropCount,
                            seedVariantCount,
                            seedHotline
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (modelReady) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = localizedString(
                            if (modelReady) R.string.model_ready_title
                            else R.string.model_missing_title
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = localizedString(
                            if (modelReady) R.string.model_ready_message
                            else R.string.model_missing_message
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Text(
                text = localizedString(R.string.offline_note),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = localizedString(R.string.disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LanguageToggle(bengali: Boolean, onToggle: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = !bengali,
            onClick = { if (bengali) onToggle() },
            label = { Text("English") }
        )
        FilterChip(
            selected = bengali,
            onClick = { if (!bengali) onToggle() },
            label = { Text("বাংলা") }
        )
    }
}
