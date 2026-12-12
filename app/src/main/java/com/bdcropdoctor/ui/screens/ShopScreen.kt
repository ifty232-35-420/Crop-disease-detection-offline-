package com.bdcropdoctor.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bdcropdoctor.R
import com.bdcropdoctor.data.SeasonInfo
import com.bdcropdoctor.data.SeedCatalog
import com.bdcropdoctor.data.SeedCrop
import com.bdcropdoctor.ui.components.SeedImage
import com.bdcropdoctor.ui.components.SeedOrderCard
import com.bdcropdoctor.ui.components.VariantCountBadge
import com.bdcropdoctor.ui.components.copySeedOrderNumber
import com.bdcropdoctor.ui.components.dialSeedOrder
import com.bdcropdoctor.ui.localizedString

/**
 * Step 1 of the Buy Seeds flow: a two-column grid of the seven supported crops,
 * a season recommendation banner, and the phone-order card. Everything reads
 * from the bundled asset catalog, so it works with no internet connection.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopScreen(
    catalog: SeedCatalog,
    season: SeasonInfo?,
    bengali: Boolean,
    onBack: () -> Unit,
    onOpenCrop: (String) -> Unit,
    onToggleLanguage: () -> Unit
) {
    val context = LocalContext.current
    val copiedMessage = localizedString(R.string.seed_number_copied)
    val phoneDisplay = catalog.localizedPhone(bengali)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(localizedString(R.string.seed_shop_title)) },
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = localizedString(R.string.seed_recommendation_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (season != null) {
                            localizedString(
                                R.string.seed_recommendation_body,
                                season.localizedName(bengali)
                            )
                        } else {
                            localizedString(R.string.seed_recommendation_body_no_season)
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            SeedOrderCard(
                phoneDisplay = phoneDisplay,
                explanation = localizedString(R.string.seed_shop_order_explainer),
                copyText = localizedString(R.string.seed_copy_number),
                onCall = { dialSeedOrder(context) },
                onCopy = { copySeedOrderNumber(context, copiedMessage) }
            )

            Text(
                text = localizedString(R.string.seed_choose_crop),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = localizedString(R.string.seed_choose_crop_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (catalog.crops.isEmpty()) {
                Text(
                    text = localizedString(R.string.seed_no_variants),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            catalog.crops.chunked(2).forEach { rowCrops ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowCrops.forEach { crop ->
                        SeedCropCard(
                            crop = crop,
                            bengali = bengali,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenCrop(crop.crop) }
                        )
                    }
                    if (rowCrops.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            Text(
                text = localizedString(R.string.seed_offline_note),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SeedCropCard(
    crop: SeedCrop,
    bengali: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.clickable(onClick = onClick)) {
            Box {
                SeedImage(
                    path = crop.image,
                    contentDescription = crop.localizedName(bengali),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                )
                VariantCountBadge(
                    count = crop.variants.size,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                )
            }
            Text(
                text = crop.localizedName(bengali),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
