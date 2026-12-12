package com.bdcropdoctor.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bdcropdoctor.R
import com.bdcropdoctor.ui.localizedString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/** Loads a bundled crop photo from assets; no network or Coil dependency. */
@Composable
fun SeedImage(
    path: String,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(path).use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant))
    }
}

@Composable
fun VariantCountBadge(count: Int, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        ),
        modifier = modifier
    ) {
        Text(
            text = if (count == 1) {
                localizedString(R.string.seed_variant_one)
            } else {
                localizedString(R.string.seed_variant_count, count)
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Order card shown on both Buy Seeds screens. Stacked full-width buttons keep
 * the phone number readable on narrow devices.
 */
@Composable
fun SeedOrderCard(
    phoneDisplay: String,
    explanation: String?,
    copyText: String,
    onCall: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = localizedString(R.string.seed_order_card_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = localizedString(R.string.seed_order_call_prefix, phoneDisplay),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            if (!explanation.isNullOrBlank()) {
                Text(
                    text = explanation,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Button(
                onClick = onCall,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = localizedString(R.string.seed_call_now),
                    style = MaterialTheme.typography.titleSmall
                )
            }
            OutlinedButton(
                onClick = onCopy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(copyText)
            }
        }
    }
}

/** Formats BDT with thousands separators and optional Bengali digits. */
fun formatBdt(value: Int, bengali: Boolean): String {
    val grouped = String.format(Locale.US, "%,d", value)
    if (!bengali) return grouped
    val digits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    return buildString {
        grouped.forEach { c ->
            append(if (c in '0'..'9') digits[c - '0'] else c)
        }
    }
}

/** Canonical order hotline; always dialled in ASCII digits. */
const val SEED_ORDER_PHONE = "01608868376"

/** Opens the phone dialer pre-filled with the order hotline. */
fun dialSeedOrder(context: Context) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$SEED_ORDER_PHONE"))
    runCatching { context.startActivity(intent) }
}

/** Copies the order hotline as plain ASCII so it can be pasted into any dialer. */
fun copySeedOrderNumber(context: Context, copiedMessage: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        ?: return
    clipboard.setPrimaryClip(
        ClipData.newPlainText("Crop Doctor BD order hotline", SEED_ORDER_PHONE)
    )
    Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
}
