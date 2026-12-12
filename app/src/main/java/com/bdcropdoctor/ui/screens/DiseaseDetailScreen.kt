package com.bdcropdoctor.ui.screens

import com.bdcropdoctor.ui.localizedString

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bdcropdoctor.R
import com.bdcropdoctor.data.Disease
import com.bdcropdoctor.ui.components.InfoBlock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiseaseDetailScreen(
    disease: Disease?,
    bengali: Boolean,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = disease?.localizedName(bengali)
                            ?: localizedString(R.string.library_title)
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(localizedString(R.string.action_back))
                    }
                }
            )
        }
    ) { innerPadding ->
        if (disease == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(localizedString(R.string.library_empty))
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = disease.localizedName(bengali),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = localizedString(R.string.crop_label) + ": " + disease.localizedCrop(bengali),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InfoBlock(
                        title = localizedString(R.string.symptoms_title),
                        body = disease.localizedSymptoms(bengali)
                    )
                    if (disease.localizedCause(bengali).isNotBlank()) {
                        HorizontalDivider()
                        InfoBlock(
                            title = localizedString(R.string.cause_title),
                            body = disease.localizedCause(bengali)
                        )
                    }
                    if (disease.localizedCultural(bengali).isNotBlank()) {
                        HorizontalDivider()
                        InfoBlock(
                            title = localizedString(R.string.cultural_title),
                            body = disease.localizedCultural(bengali)
                        )
                    }
                    if (disease.localizedChemical(bengali).isNotBlank()) {
                        HorizontalDivider()
                        InfoBlock(
                            title = localizedString(R.string.chemical_title),
                            body = disease.localizedChemical(bengali)
                        )
                    }
                    HorizontalDivider()
                    InfoBlock(
                        title = localizedString(R.string.prevention_title),
                        body = disease.localizedPrevention(bengali)
                    )
                }
            }

            Text(
                text = localizedString(R.string.disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
