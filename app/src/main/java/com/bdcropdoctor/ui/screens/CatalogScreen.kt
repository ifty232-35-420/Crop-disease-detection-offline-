package com.bdcropdoctor.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.bdcropdoctor.R
import com.bdcropdoctor.data.SeedCatalog
import com.bdcropdoctor.data.SeedCrop
import com.bdcropdoctor.data.SeedVariant
import com.bdcropdoctor.ui.components.SeedImage
import com.bdcropdoctor.ui.components.copySeedOrderNumber
import com.bdcropdoctor.ui.components.dialSeedOrder
import com.bdcropdoctor.ui.components.formatBdt
import com.bdcropdoctor.ui.localizedString

/**
 * Step 2 of the Buy Seeds flow: the crop photo, every catalogued variety with
 * its brand, pack size, discounted price and MRP, plus the call-order card.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    crop: SeedCrop?,
    catalog: SeedCatalog,
    bengali: Boolean,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val context = LocalContext.current
    val copiedMessage = localizedString(R.string.seed_number_copied)
    val phoneDisplay = catalog.localizedPhone(bengali)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        crop?.localizedName(bengali)
                            ?: localizedString(R.string.seed_shop_title)
                    )
                },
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
        if (crop == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = localizedString(R.string.seed_no_variants),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SeedImage(
                path = crop.image,
                contentDescription = crop.localizedName(bengali),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(16.dp))
            )

            Text(
                text = localizedString(
                    R.string.seed_catalog_title,
                    crop.localizedName(bengali)
                ),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = localizedString(
                    R.string.seed_variants_available,
                    crop.variants.size
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            crop.variants.forEach { variant ->
                VariantCard(
                    variant = variant,
                    bengali = bengali,
                    onOrder = { dialSeedOrder(context) }
                )
            }

            OrderingCard(
                phoneDisplay = phoneDisplay,
                onCall = { dialSeedOrder(context) },
                onCopy = { copySeedOrderNumber(context, copiedMessage) }
            )

            Text(
                text = localizedString(R.string.seed_offline_note),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun VariantCard(
    variant: SeedVariant,
    bengali: Boolean,
    onOrder: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = variant.localizedName(bengali),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = localizedString(
                            R.string.seed_brand_label,
                            variant.localizedBrand(bengali)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Text(
                        text = variant.localizedWeight(bengali),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "৳" + formatBdt(variant.priceBdt, bengali),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                variant.originalPriceBdt?.let { mrp ->
                    Text(
                        text = "৳" + formatBdt(mrp, bengali),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = TextDecoration.LineThrough
                    )
                }
            }

            val note = variant.localizedNote(bengali)
            if (note.isNotBlank()) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            OutlinedButton(
                onClick = onOrder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(localizedString(R.string.seed_order_variant))
            }
        }
    }
}

@Composable
private fun OrderingCard(
    phoneDisplay: String,
    onCall: () -> Unit,
    onCopy: () -> Unit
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
                text = localizedString(R.string.seed_catalog_order_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = localizedString(R.string.seed_order_call_prefix, phoneDisplay),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = localizedString(R.string.seed_catalog_order_step_1),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = localizedString(R.string.seed_catalog_order_step_2),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = localizedString(R.string.seed_catalog_order_step_3),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = localizedString(R.string.seed_catalog_order_note),
                style = MaterialTheme.typography.bodySmall
            )
            Button(
                onClick = onCall,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(localizedString(R.string.seed_call_now))
            }
            OutlinedButton(
                onClick = onCopy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(localizedString(R.string.seed_copy_number))
            }
        }
    }
}
