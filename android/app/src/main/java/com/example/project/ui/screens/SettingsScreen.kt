package com.example.project.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// --- ViewModel ---

data class SettingsState(
    val darkTheme: Boolean = false,
    val defaultSearchRadiusKm: Int = 5,
    val showRecurringOnly: Boolean = false,
    val currency: Currency = Currency.EUR
)

enum class Currency(val label: String) {
    EUR("Euro (€)"),
    USD("Dólar ($)"),
    GBP("Libra (£)")
}

class SettingsViewModel : ViewModel() {
    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    fun setDarkTheme(enabled: Boolean) {
        _state.value = _state.value.copy(darkTheme = enabled)
    }
    fun setDefaultSearchRadius(km: Int) {
        _state.value = _state.value.copy(defaultSearchRadiusKm = km)
    }
    fun setShowRecurringOnly(enabled: Boolean) {
        _state.value = _state.value.copy(showRecurringOnly = enabled)
    }
    fun setCurrency(currency: Currency) {
        _state.value = _state.value.copy(currency = currency)
    }
}

// --- UI ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    viewModel: SettingsViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Definições") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {

            // --- APARÊNCIA ---
            SettingsSectionHeader(title = "Aparência", icon = Icons.Default.Palette)

            SettingsToggleRow(
                label = "Tema escuro",
                description = "Usar tema escuro na app",
                checked = state.darkTheme,
                onCheckedChange = { viewModel.setDarkTheme(it) }
            )

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

            // --- PESQUISA ---
            SettingsSectionHeader(title = "Pesquisa", icon = Icons.Default.Search)

            SettingsToggleRow(
                label = "Mostrar apenas viagens recorrentes",
                description = "Filtra resultados para viagens diárias ou semanais",
                checked = state.showRecurringOnly,
                onCheckedChange = { viewModel.setShowRecurringOnly(it) }
            )

            SettingsSliderRow(
                label = "Raio de pesquisa padrão",
                description = "Usado ao procurar viagens próximas: ${state.defaultSearchRadiusKm} km",
                value = state.defaultSearchRadiusKm.toFloat(),
                valueRange = 1f..50f,
                onValueChange = { viewModel.setDefaultSearchRadius(it.toInt()) }
            )

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

            // --- PAGAMENTOS ---
            SettingsSectionHeader(title = "Pagamentos", icon = Icons.Default.Euro)

            SettingsDropdownRow(
                label = "Moeda",
                description = "Moeda usada para mostrar custos das viagens",
                selectedOption = state.currency,
                options = Currency.entries,
                displayLabel = { it.label },
                onOptionSelected = { viewModel.setCurrency(it) }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// --- Componentes auxiliares ---

@Composable
private fun SettingsSectionHeader(title: String, icon: ImageVector) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsSliderRow(
    label: String,
    description: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = (valueRange.endInclusive - valueRange.start).toInt() - 1
        )
    }
}

@Composable
private fun <T> SettingsDropdownRow(
    label: String,
    description: String,
    selectedOption: T,
    options: List<T>,
    displayLabel: (T) -> String,
    onOptionSelected: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box {
            TextButton(onClick = { expanded = true }) {
                Text(displayLabel(selectedOption))
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(displayLabel(option)) },
                        onClick = {
                            onOptionSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}