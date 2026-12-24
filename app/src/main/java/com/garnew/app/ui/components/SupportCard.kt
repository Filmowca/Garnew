package com.garnew.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.garnew.app.R
import com.garnew.app.config.SupportLinks
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Gentle, voluntary Support Card dialog.
 * - First display: after >= 2 days of use (warm pastel card, NO "don't show again" checkbox).
 * - Subsequent displays: ~90 days later WITH "Don't show again" checkbox.
 * - 3-second close delay so it's never dismissed accidentally.
 * - Button order adapts to locale: Polish -> Suppi.pl first; English -> Ko-fi first.
 */
@Composable
fun VoluntarySupportDialog(
    showDontShowAgainCheckbox: Boolean,
    onDismiss: (dontShowAgain: Boolean) -> Unit
) {
    val context = LocalContext.current
    val isPolish = Locale.getDefault().language.equals("pl", ignoreCase = true)
    var secondsLeft by remember { mutableIntStateOf(3) }
    var dontShowAgain by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1_000L)
            secondsLeft--
        }
    }

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    Dialog(
        onDismissRequest = {
            if (secondsLeft == 0) onDismiss(dontShowAgain)
        },
        properties = DialogProperties(
            dismissOnBackPress = secondsLeft == 0,
            dismissOnClickOutside = secondsLeft == 0
        )
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.96f),
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.support_card_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.support_card_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f)
                )

                Spacer(modifier = Modifier.height(16.dp))
                SupportButtonsColumn(
                    isPolish = isPolish,
                    onOpenUrl = { url ->
                        openUrl(url)
                        onDismiss(dontShowAgain)
                    }
                )

                if (showDontShowAgainCheckbox) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = dontShowAgain,
                            onCheckedChange = { dontShowAgain = it }
                        )
                        Text(
                            text = stringResource(R.string.support_dont_show_again),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { onDismiss(dontShowAgain) },
                        enabled = secondsLeft == 0
                    ) {
                        Text(
                            text = if (secondsLeft > 0) {
                                stringResource(R.string.close_wait_format, secondsLeft)
                            } else {
                                stringResource(R.string.close)
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Permanent voluntary support card shown inside Settings -> About Garnew.
 */
@Composable
fun StaticSupportCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val isPolish = Locale.getDefault().language.equals("pl", ignoreCase = true)

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    GarnewCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.support_card_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.support_card_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))
        SupportButtonsColumn(isPolish = isPolish, onOpenUrl = ::openUrl)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.support_thanks_footer),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SupportButtonsColumn(
    isPolish: Boolean,
    onOpenUrl: (String) -> Unit
) {
    val firstLabel = if (isPolish) stringResource(R.string.support_suppi) else stringResource(R.string.support_kofi)
    val firstUrl = if (isPolish) SupportLinks.SUPPI_URL else SupportLinks.KOFI_URL
    val secondLabel = if (isPolish) stringResource(R.string.support_kofi) else stringResource(R.string.support_suppi)
    val secondUrl = if (isPolish) SupportLinks.KOFI_URL else SupportLinks.SUPPI_URL

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { onOpenUrl(firstUrl) },
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(firstLabel)
        }
        FilledTonalButton(
            onClick = { onOpenUrl(secondUrl) },
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(secondLabel)
        }
    }
}
