package com.example.project.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.project.R
import com.example.project.ui.viewmodel.CreateRideRequestViewModel
import com.example.project.ui.viewmodel.Recurrence
import com.example.project.ui.viewmodel.RequestWeatherCondition
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRideRequestScreen(
    onBackClick: () -> Unit,
    viewModel: CreateRideRequestViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val isWifi by com.example.project.utils.NetworkUtils.observeWifi(context).collectAsState(initial = com.example.project.utils.NetworkUtils.isOnWifi(context))

    var showDeparturePicker by remember { mutableStateOf(false) }
    var showArrivalPicker   by remember { mutableStateOf(false) }
    var showDatePicker      by remember { mutableStateOf(false) }
    var showTimePicker      by remember { mutableStateOf(false) }

    LaunchedEffect(state.isSuccess) {
        if (state.isSuccess) { viewModel.resetSuccess(); onBackClick() }
    }

    if (showDatePicker) {
        val dpState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let {
                        viewModel.setDepartureDate(
                            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(it))
                        )
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.create_ride_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.create_ride_cancel))
                }
            }
        ) { DatePicker(state = dpState) }
    }

    if (showTimePicker) {
        val tpState = rememberTimePickerState()
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.ride_request_time_picker_title)) },
            text = { TimePicker(state = tpState) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setDepartureTime(
                        String.format("%02d:%02d", tpState.hour, tpState.minute)
                    )
                    showTimePicker = false
                }) { Text(stringResource(R.string.create_ride_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.create_ride_cancel))
                }
            }
        )
    }

    if (showDeparturePicker) {
        SearchLocationPickerDialog(
            title = stringResource(R.string.ride_request_departure_picker_title),
            initialLat = state.departureLat,
            initialLng = state.departureLng,
            favoriteLocations = state.favoriteLocations,
            onLocationSelected = { lat, lng, addr ->
                viewModel.setDepartureLocation(addr, lat, lng)
                showDeparturePicker = false
            },
            onDismiss = { showDeparturePicker = false }
        )
    }

    if (showArrivalPicker) {
        SearchLocationPickerDialog(
            title = stringResource(R.string.ride_request_arrival_picker_title),
            initialLat = state.arrivalLat,
            initialLng = state.arrivalLng,
            favoriteLocations = state.favoriteLocations,
            onLocationSelected = { lat, lng, addr ->
                viewModel.setArrivalLocation(addr, lat, lng)
                showArrivalPicker = false
            },
            onDismiss = { showArrivalPicker = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ride_request_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.ride_request_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            state.errorMessage?.let {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(it, color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp))
                }
            }

            // ── Secção 1 — Rota ──────────────────────────────────────────

            RideRequestSectionHeader(
                stringResource(R.string.ride_request_section_route),
                Icons.Default.LocationOn
            )

            RequestLocationField(
                label = stringResource(R.string.ride_request_departure),
                address = state.departureAddress,
                onTap = { showDeparturePicker = true },
                isWifi = isWifi,
                onAddressChange = { viewModel.setDepartureLocation(it, 0.0, 0.0) }
            )
            Text(
                stringResource(R.string.ride_request_departure_radius, state.departureRadiusKm),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = state.departureRadiusKm.toFloat(),
                onValueChange = { viewModel.setDepartureRadius(it.toInt()) },
                valueRange = 1f..50f, steps = 48
            )

            Spacer(modifier = Modifier.height(2.dp))

            RequestLocationField(
                label = stringResource(R.string.ride_request_arrival),
                address = state.arrivalAddress,
                onTap = { showArrivalPicker = true },
                isWifi = isWifi,
                onAddressChange = { viewModel.setArrivalLocation(it, 0.0, 0.0) }
            )
            Text(
                stringResource(R.string.ride_request_arrival_radius, state.arrivalRadiusKm),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = state.arrivalRadiusKm.toFloat(),
                onValueChange = { viewModel.setArrivalRadius(it.toInt()) },
                valueRange = 1f..50f, steps = 48
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // ── Secção 2 — Horário ───────────────────────────────────────

            RideRequestSectionHeader(
                stringResource(R.string.ride_request_section_schedule),
                Icons.Default.Schedule
            )

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CalendarMonth, null, modifier = Modifier.padding(end = 8.dp))
                Text(
                    if (state.departureDate.isBlank())
                        stringResource(R.string.ride_request_select_date)
                    else state.departureDate
                )
            }

            OutlinedButton(
                onClick = { showTimePicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.AccessTime, null, modifier = Modifier.padding(end = 8.dp))
                Text(
                    if (state.departureTime.isBlank())
                        stringResource(R.string.ride_request_select_time)
                    else state.departureTime
                )
            }

            Text(
                stringResource(R.string.ride_request_tolerance_before, state.toleranceBeforeMin),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = state.toleranceBeforeMin.toFloat(),
                onValueChange = { viewModel.setToleranceBefore(it.toInt()) },
                valueRange = 0f..120f, steps = 23
            )

            Text(
                stringResource(R.string.ride_request_tolerance_after, state.toleranceAfterMin),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = state.toleranceAfterMin.toFloat(),
                onValueChange = { viewModel.setToleranceAfter(it.toInt()) },
                valueRange = 0f..120f, steps = 23
            )

            Text(
                stringResource(R.string.ride_request_recurrence),
                style = MaterialTheme.typography.labelLarge
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Recurrence.entries.forEach { r ->
                    FilterChip(
                        selected = state.recurrence == r,
                        onClick = { viewModel.setRecurrence(r) },
                        label = { Text(r.label) }
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // ── Secção 3 — Condições ─────────────────────────────────────

            RideRequestSectionHeader(
                stringResource(R.string.ride_request_section_conditions),
                Icons.Default.Euro
            )

            OutlinedTextField(
                value = state.maxCost,
                onValueChange = { viewModel.setMaxCost(it) },
                label = { Text(stringResource(R.string.ride_request_max_cost)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                stringResource(R.string.ride_request_weather_condition),
                style = MaterialTheme.typography.labelLarge
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                RequestWeatherCondition.entries.forEach { cond ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setWeatherCondition(cond) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = state.weatherCondition == cond,
                            onClick = { viewModel.setWeatherCondition(cond) }
                        )
                        Text(cond.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // ── Secção 4 — Notas ─────────────────────────────────────────

            RideRequestSectionHeader(
                stringResource(R.string.ride_request_section_notes),
                Icons.Default.Notes
            )

            OutlinedTextField(
                value = state.notes,
                onValueChange = { viewModel.setNotes(it) },
                label = { Text(stringResource(R.string.ride_request_notes_hint)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { viewModel.createRequest() },
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(stringResource(R.string.ride_request_button))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun RideRequestSectionHeader(title: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun RequestLocationField(
    label: String,
    address: String,
    onTap: () -> Unit,
    isWifi: Boolean = true,
    onAddressChange: (String) -> Unit = {}
) {
    if (isWifi) {
        OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { onTap() }) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(label, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        if (address.isBlank())
                            stringResource(R.string.ride_request_pick_location)
                        else address,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (address.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    } else {
        OutlinedTextField(
            value = address,
            onValueChange = onAddressChange,
            label = { Text("$label (ex: Rua x, Cidade)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}