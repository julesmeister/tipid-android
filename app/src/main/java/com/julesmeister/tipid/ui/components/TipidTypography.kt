package com.julesmeister.tipid.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.julesmeister.tipid.ui.theme.TipidThemeTokens
import java.util.Locale

/**
 * Small editorial label used for dates, categories, and section context.
 *
 * Callers supply normal title case. The component owns capitalization,
 * tracking, typography, and muted color.
 */
@Composable
fun TipidEyebrow(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(Locale.US),
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 1.4.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Shared page-title hierarchy for Discover, Calendar, Pantry, Profile,
 * authentication, and onboarding.
 */
@Composable
fun TipidPageHeader(
    title: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    eyebrow: String? = null,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(
            TipidThemeTokens.spacing.small
        ),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(
                TipidThemeTokens.spacing.extraSmall
            )
        ) {
            if (!eyebrow.isNullOrBlank()) {
                TipidEyebrow(text = eyebrow)
            }

            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (!supportingText.isNullOrBlank()) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        action?.invoke()
    }
}

/**
 * Shared semantic section title. This removes per-screen decisions about
 * uppercase text, tracking, typography, and color.
 */
@Composable
fun TipidSectionTitle(
    text: String,
    modifier: Modifier = Modifier
) {
    TipidEyebrow(
        text = text,
        modifier = modifier
    )
}

/**
 * Shared secondary metadata treatment for quantities, dates, prices,
 * descriptions, and supporting values.
 */
@Composable
fun TipidMetadata(
    text: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}
