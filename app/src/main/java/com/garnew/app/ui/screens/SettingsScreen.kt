package com.garnew.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.garnew.app.domain.model.DataSourceMode
import com.garnew.app.domain.model.Gender
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.viewmodel.GarnewUiState
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: GarnewUiState,
    onUpdateProfile: (LocalDate, Gender, Double) -> Unit,
    onSetDataSourceMode: (DataSourceMode) -> Unit,
    onSaveApiToken: (String) -> Unit,
    onTestAndSyncApi: () -> Unit,
    onRegenerateDemo: () -> Unit,
    onUpdateNotificationSettings: (Boolean, Int, Int, Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onAddCustomTag: (String, TagCategory) -> Unit,
    onSetTagHidden: (String, Boolean) -> Unit,
    onDeleteCustomTag: (String) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences

    var birthDateText by remember(prefs.profile.birthDate) {
        mutableStateOf(prefs.profile.birthDate.toString())
    }
    var birthDateError by remember { mutableStateOf(false) }
    var selectedGender by remember(prefs.profile.gender) { mutableStateOf(prefs.profile.gender) }
    var sleepGoalHours by remember(prefs.profile.sleepGoalHours) {
        mutableDoubleStateOf(prefs.profile.sleepGoalHours)
    }

    var tokenInput by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }

    var morningEnabled by remember(prefs.morningSummaryEnabled) { mutableStateOf(prefs.morningSummaryEnabled) }
    var morningHour by remember(prefs.morningSummaryHour) { mutableIntStateOf(prefs.morningSummaryHour) }
    var morningMinute by remember(prefs.morningSummaryMinute) { mutableIntStateOf(prefs.morningSummaryMinute) }
    var radarAlertsEnabled by remember(prefs.healthRadarAlertsEnabled) { mutableStateOf(prefs.healthRadarAlertsEnabled) }

    var showAddTagDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Profil użytkownika
        item {
            GarnewCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Profil użytkownika", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = birthDateText,
                    onValueChange = {
                        birthDateText = it
                        birthDateError = runCatching { LocalDate.parse(it) }.isFailure
                    },
                    label = { Text("Data urodzenia (RRRR-MM-DD)") },
                    supportingText = {
                        Text(
                            if (birthDateError) "Użyj formatu RRRR-MM-DD, np. 1994-05-15"
                            else "Używana lokalnie do obliczania Wieku Sprawnościowego"
                        )
                    },
                    isError = birthDateError,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("Płeć", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Gender.entries.forEach { g ->
                        FilterChip(
                            selected = selectedGender == g,
                            onClick = { selectedGender = g },
                            label = { Text(g.displayNamePl) },
                            shape = CircleShape
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Osobisty cel snu", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${String.format(Locale("pl", "PL"), "%.1f", sleepGoalHours)} godz.",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = sleepGoalHours.toFloat(),
                    onValueChange = { raw ->
                        sleepGoalHours = (raw * 2f).roundToInt() / 2.0
                    },
                    valueRange = 5.5f..10.0f,
                    steps = 8
                )

                Button(
                    onClick = {
                        val parsed = runCatching { LocalDate.parse(birthDateText) }.getOrNull()
                        if (parsed != null) {
                            onUpdateProfile(parsed, selectedGender, sleepGoalHours)
                        } else {
                            birthDateError = true
                        }
                    },
                    enabled = !birthDateError,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Zapisz profil")
                }
            }
        }

        // 2. Źródło danych: Tryb Demo / Garmin Personal API
        item {
            GarnewCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Źródło danych Garmin", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(12.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        DataSourceMode.DEMO to "Tryb Demo",
                        DataSourceMode.GARMIN_API to "Garmin API"
                    ).forEachIndexed { idx, (mode, label) ->
                        SegmentedButton(
                            selected = prefs.dataSourceMode == mode,
                            onClick = { onSetDataSourceMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                        ) {
                            Text(label)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (prefs.dataSourceMode == DataSourceMode.DEMO) {
                    Text(
                        text = "Tryb Demo generuje 45 dni spójnych danych (z korelacjami nawyków, symulowaną infekcją oraz alertem Radaru Zdrowia).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = onRegenerateDemo,
                        enabled = !state.isSyncing,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Wygeneruj ponownie dane demo")
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Jak zdobyć klucz w 3 krokach:",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "1. Zaloguj się na connect.garmin.com w przeglądarce.\n" +
                                    "2. Otwórz Ustawienia -> Personal API Token (connect.garmin.com/app/settings/personalApiToken).\n" +
                                    "3. Wygeneruj token i wklej go poniżej (zostanie zaszyfrowany w Android Keystore).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = {
                            Text(
                                if (prefs.hasApiToken) "Nowy klucz API (klucz jest już zapisany)"
                                else "Klucz Garmin Personal API"
                            )
                        },
                        placeholder = { Text("Wklej token Bearer...") },
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showToken = !showToken }) {
                                Icon(
                                    imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showToken) "Ukryj klucz" else "Pokaż klucz"
                                )
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSaveApiToken(tokenInput)
                                tokenInput = ""
                            },
                            enabled = tokenInput.isNotBlank(),
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Zapisz klucz")
                        }
                        Button(
                            onClick = onTestAndSyncApi,
                            enabled = !state.isSyncing,
                            shape = CircleShape,
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Text("Testuj i synchronizuj teraz")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Status: ${prefs.lastSyncStatusPl}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 3. Powiadomienia (zoptymalizowane pod zegarek Garmin Instinct 3)
        item {
            GarnewCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Powiadomienia (telefon + zegarek)", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Poranny skrót", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Zwięzły podgląd Gotowości i Wieku Sprawnościowego",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = morningEnabled,
                        onCheckedChange = {
                            morningEnabled = it
                            onUpdateNotificationSettings(it, morningHour, morningMinute, radarAlertsEnabled)
                        }
                    )
                }

                if (morningEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Godzina wysyłki: %02d:%02d".format(morningHour, morningMinute),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    val total = (morningHour * 60 + morningMinute - 30 + 1440) % 1440
                                    morningHour = total / 60
                                    morningMinute = total % 60
                                    onUpdateNotificationSettings(morningEnabled, morningHour, morningMinute, radarAlertsEnabled)
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) { Text("-30m") }
                            FilledTonalButton(
                                onClick = {
                                    val total = (morningHour * 60 + morningMinute + 30) % 1440
                                    morningHour = total / 60
                                    morningMinute = total % 60
                                    onUpdateNotificationSettings(morningEnabled, morningHour, morningMinute, radarAlertsEnabled)
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) { Text("+30m") }
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Alerty Radaru Zdrowia", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Interaktywne przyciski akcji działające także z zegarka Garmin",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = radarAlertsEnabled,
                        onCheckedChange = {
                            radarAlertsEnabled = it
                            onUpdateNotificationSettings(morningEnabled, morningHour, morningMinute, it)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onSendTestNotification,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Wyślij testowe powiadomienie")
                }
            }
        }

        // 4. Zarządzanie tagami Dziennika
        item {
            GarnewCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Tag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tagi Dziennika", style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(onClick = { showAddTagDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Dodaj")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Ukryj tagi, których nie używasz, lub dodaj własne nawyki.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                state.customTags.forEachIndexed { idx, tag ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tag.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (tag.isHidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tag.category.displayNamePl + if (tag.isHidden) " • ukryty" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!tag.isDefault) {
                                IconButton(onClick = { onDeleteCustomTag(tag.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Usuń tag",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            Switch(
                                checked = !tag.isHidden,
                                onCheckedChange = { visible -> onSetTagHidden(tag.id, !visible) }
                            )
                        }
                    }
                    if (idx != state.customTags.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                    }
                }
            }
        }

        // 5. Kopia zapasowa JSON (Android Storage Access Framework)
        item {
            GarnewCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Kopia zapasowa (JSON)", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Eksportuj lub przywróć całą lokalną bazę (historię, dziennik, objawy, profil i własne tagi) bez wysyłania danych w chmurę.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            val fileName = "garnew-kopia-${LocalDate.now()}.json"
                            exportLauncher.launch(fileName)
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Eksportuj")
                    }
                    OutlinedButton(
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "text/plain"))
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Importuj")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showAddTagDialog) {
        AddCustomTagDialog(
            onDismiss = { showAddTagDialog = false },
            onConfirm = { label, category ->
                onAddCustomTag(label, category)
                showAddTagDialog = false
            }
        )
    }
}
