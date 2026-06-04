package com.example.project.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.project.data.model.RideResponse

@Composable
fun DriverRideCard(
    ride: RideResponse,
    onCancelRide: (() -> Unit)? = null,
    onConfirmAttendance: (() -> Unit)? = null   // ← NOVO
) {
    var showConfirmDialog by remember { mutableStateOf(false) }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Cancelar viagem") },
            text = { Text("Tens a certeza que queres cancelar esta viagem? Os passageiros serão reembolsados.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmDialog = false
                        onCancelRide?.invoke()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) { Text("Cancelar viagem") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) { Text("Voltar") }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "${ride.departureAddress} → ${ride.arrivalAddress}",
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text("📅 ${ride.departureTime}", style = MaterialTheme.typography.bodySmall)

            if (ride.recurrence == "NONE") {
                Text(
                    "💶 ${ride.cost}€ · ${ride.availableSeats}/${ride.capacity} lugares",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            else {
                Text(
                    "💶 ${ride.cost}€",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (ride.recurrence != "NONE") {
                Text(
                    "🔁 ${ride.recurrence.lowercase().replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // ← NOVO: botão de confirmar presenças
            if (onConfirmAttendance != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onConfirmAttendance,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Confirmar Presenças")
                }
            }

            if (onCancelRide != null) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = { showConfirmDialog = true },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) { Text("Cancelar viagem") }
            }
        }
    }
}