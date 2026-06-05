package com.example.project.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.project.ui.viewmodel.PassengerUiState
import com.example.project.ui.viewmodel.RideAttendanceViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RideAttendanceScreen(
    rideId: String,
    onBackClick: () -> Unit,
    viewModel: RideAttendanceViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(rideId) { viewModel.loadPassengers(rideId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Confirmar Presenças") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { paddingValues ->

        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
            }

            state.errorMessage != null -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        state.errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            state.passengers.isEmpty() && state.occurrences.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Ainda não há passageiros com reserva ativa para esta viagem.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            else -> {
                if (state.isRecurring) {
                    // viagem recorrente — mostra por ocorrência
                    LazyColumn(
                        modifier = Modifier.padding(paddingValues).fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        state.occurrences.entries
                            .sortedBy { it.key }
                            .forEach { (date, passengers) ->
                                item {
                                    Text(
                                        text = "📅 $date",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                                if (passengers.isEmpty()) {
                                    item {
                                        Text(
                                            "No passengers for this date.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(start = 8.dp)
                                        )
                                    }
                                } else {
                                    items(passengers, key = { it.reservationId }) { passenger ->
                                        PassengerAttendanceCard(
                                            passenger = passenger,
                                            onPinChange = { viewModel.updatePin(passenger.reservationId, it) },
                                            onConfirm = { viewModel.confirmAttendance(rideId, passenger.reservationId) }
                                        )
                                    }
                                }
                            }
                    }
                } else {
                    // viagem singular — comportamento anterior
                    LazyColumn(
                        modifier = Modifier.padding(paddingValues).fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.passengers, key = { it.reservationId }) { passenger ->
                            PassengerAttendanceCard(
                                passenger = passenger,
                                onPinChange = { viewModel.updatePin(passenger.reservationId, it) },
                                onConfirm = { viewModel.confirmAttendance(rideId, passenger.reservationId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PassengerAttendanceCard(
    passenger: PassengerUiState,
    onPinChange: (String) -> Unit,
    onConfirm: () -> Unit
) {
    val isConfirmed = passenger.attended == true

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isConfirmed)
                MaterialTheme.colorScheme.tertiaryContainer
            else
                MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = passenger.passengerName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (isConfirmed) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            if (isConfirmed) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "✓ Presença confirmada",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            } else {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = passenger.pinInput,
                    onValueChange = { if (it.length <= 6) onPinChange(it) },
                    label = { Text("PIN de 6 dígitos") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = passenger.error != null,
                    supportingText = passenger.error?.let {
                        { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onConfirm,
                    enabled = passenger.pinInput.length == 6 && !passenger.isConfirming,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (passenger.isConfirming) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Confirmar Presença")
                    }
                }
            }
        }
    }
}