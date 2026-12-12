package com.bdcropdoctor.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bdcropdoctor.R
import com.bdcropdoctor.ui.localizedString

/**
 * Badges shared by the Home screen planting flow. The scan Result screen keeps
 * its own private badges so the post-scan layout stays untouched.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeasonBadgeRow(status: String, bestSeason: String) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SeasonStatusBadge(status = status)
        if (bestSeason.isNotBlank()) {
            BestSeasonBadge(bestSeason = bestSeason)
        }
    }
}

@Composable
fun SeasonStatusBadge(status: String) {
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
fun BestSeasonBadge(bestSeason: String) {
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
