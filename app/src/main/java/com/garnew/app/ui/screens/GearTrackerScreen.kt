package com.garnew.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.model.GearCategory
import com.garnew.app.domain.model.GearStatus
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.WavyProgressBar
import com.garnew.app.ui.theme.GarnewThemeExtras
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GearTrackerScreen(
    gearStatuses: List<GearStatus>,
    resolveText: (String) -> String,
    onAddGear: (name: String, category: GearCategory, defaultActivityType: String, maxKm: Double) -> Unit,
    onDeleteGear: (String) -> Unit,
    onBack: () -> Unit
) {
    val semantic = GarnewThemeExtras.semantic
    var newName by remember { mutableStateOf("") }
    var newLimitText by remember { mutableStateOf("600") }
    var selectedCategory by remember { mutableStateOf(GearCategory.SHOES) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.sport_gear_title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(gearStatuses, key = { it.item.id }) { status ->
                val accent = when {
                    status.isOverLimit -> semantic.alert
                    status.isNearLimit -> semantic.caution
                    else -> semantic.good
                }
                val icon = when (status.item.category) {
                    GearCategory.SHOES -> Icons.AutoMirrored.Rounded.DirectionsRun
                    GearCategory.BIKE -> Icons.AutoMirrored.Rounded.DirectionsBike
                    GearCategory.OTHER -> Icons.Rounded.FitnessCenter
                }
                GarnewCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(icon, contentDescription = null, tint = accent)
                            Column {
                                Text(
                                    text = resolveText(status.item.name),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(
                                        R.string.gear_usage_format,
                                        status.totalDistanceKm.roundToInt(),
                                        status.item.maxDistanceKm.roundToInt()
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (status.isOverLimit || status.isNearLimit) {
                            Surface(shape = CircleShape, color = accent.copy(alpha = 0.16f)) {
                                Text(
                                    text = stringResource(if (status.isOverLimit) R.string.gear_over_limit else R.string.gear_near_limit),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteGear(status.item.id) }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    WavyProgressBar(
                        progress = status.wearFraction.coerceIn(0f, 1f),
                        activeColor = accent,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                GarnewCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    Text(
                        text = stringResource(R.string.gear_add_btn),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            GearCategory.SHOES to R.string.gear_cat_shoes,
                            GearCategory.BIKE to R.string.gear_cat_bike,
                            GearCategory.OTHER to R.string.gear_cat_other
                        ).forEach { (cat, res) ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    selectedCategory = cat
                                    newLimitText = when (cat) {
                                        GearCategory.SHOES -> "600"
                                        GearCategory.BIKE -> "3000"
                                        GearCategory.OTHER -> "500"
                                    }
                                },
                                label = { Text(stringResource(res)) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(stringResource(R.string.gear_name_label)) },
                        placeholder = { Text(stringResource(R.string.gear_name_placeholder)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newLimitText,
                        onValueChange = { newLimitText = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.gear_limit_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val maxKm = newLimitText.toDoubleOrNull()?.coerceAtLeast(50.0) ?: 600.0
                            val actType = when (selectedCategory) {
                                GearCategory.SHOES -> CanonicalTags.ACT_TYPE_RUNNING
                                GearCategory.BIKE -> CanonicalTags.ACT_TYPE_CYCLING
                                GearCategory.OTHER -> CanonicalTags.ACT_TYPE_WALKING
                            }
                            if (newName.isNotBlank()) {
                                onAddGear(newName.trim(), selectedCategory, actType, maxKm)
                                newName = ""
                            }
                        },
                        enabled = newName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Text("  " + stringResource(R.string.gear_add_btn))
                    }
                }
            }
        }
    }
}
