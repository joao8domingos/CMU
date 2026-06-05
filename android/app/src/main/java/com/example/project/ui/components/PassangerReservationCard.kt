package com.example.project.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.data.model.ReservationResponse

/*
@Composable
fun PassengerReservationCard(
    reservation: ReservationResponse,
    onCancel: () -> Unit
) {
    // ← NOVO: controla a visibilidade do diálogo do PIN
    var showPinDialog by remember { mutableStateOf(false) }

    // ← NOVO: diálogo que mostra o PIN ao passageiro
    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("O teu PIN de confirmação") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = reservation.confirmationPin,
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        letterSpacing = 8.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Mostra este código ao condutor no início da viagem.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Fechar") }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Reserva #${reservation.id.take(8)}",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text("💶 ${reservation.amountPaid}€", style = MaterialTheme.typography.bodySmall)
                    Text("📅 ${reservation.createdAt}", style = MaterialTheme.typography.bodySmall)

                    if (reservation.occurrenceDate.isNotBlank()) {
                        Text("🗓 Occurrence: ${reservation.occurrenceDate}",
                            style = MaterialTheme.typography.bodySmall)
                    }

                    Text(
                        text = when (reservation.status) {
                            "ACTIVE" -> "● Ativa"
                            "CANCELLED" -> "● Cancelada"
                            else -> reservation.status
                        },
                        color = when (reservation.status) {
                            "ACTIVE" -> MaterialTheme.colorScheme.primary
                            "CANCELLED" -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        style = MaterialTheme.typography.bodySmall
                    )

                    // ← NOVO: mostra estado de presença
                    when (reservation.attended) {
                        true -> {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "Presença confirmada",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                        false -> {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "● Não compareceu",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        null -> {}
                    }
                }

                if (reservation.status == "ACTIVE") {
                    TextButton(
                        onClick = onCancel,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) { Text("Cancelar") }
                }
            }

            // ← NOVO: botão "Ver PIN" apenas para reservas ativas com PIN disponível
            if (reservation.status == "ACTIVE" && reservation.confirmationPin.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showPinDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver PIN de confirmação")
                }
            }
        }
    }
}
*/

@Composable
fun PassengerReservationCard(
    reservation: ReservationResponse,
    rideInfo: com.example.project.data.model.RideResponse? = null,
    onCancel: () -> Unit
) {
    var showPinDialog by remember { mutableStateOf(false) }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("O teu PIN de confirmação") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = reservation.confirmationPin,
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        letterSpacing = 8.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Mostra este código ao condutor no início da viagem.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Fechar") }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // Rota da viagem (se disponível)
            if (rideInfo != null) {
                Text(
                    text = "${rideInfo.departureAddress} → ${rideInfo.arrivalAddress}",
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "🕐 ${rideInfo.departureTime}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Reserva #${reservation.id.take(8)}",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text("💶 ${reservation.amountPaid}€", style = MaterialTheme.typography.bodySmall)
                    Text("📅 ${reservation.createdAt}", style = MaterialTheme.typography.bodySmall)

                    if (reservation.occurrenceDate.isNotBlank()) {
                        Text("🗓 Ocorrência: ${reservation.occurrenceDate}",
                            style = MaterialTheme.typography.bodySmall)
                    }

                    if (reservation.weatherCondition != "NONE") {
                        val weatherText = when (reservation.weatherCondition) {
                            "ONLY_IF_RAIN" -> "🌧 Só se chover"
                            "ONLY_IF_NO_RAIN" -> "☀️ Só se não chover"
                            else -> reservation.weatherCondition
                        }
                        Text(
                            text = weatherText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = when (reservation.status) {
                            "ACTIVE" -> "● Ativa"
                            "CANCELLED" -> "● Cancelada"
                            else -> reservation.status
                        },
                        color = when (reservation.status) {
                            "ACTIVE" -> MaterialTheme.colorScheme.primary
                            "CANCELLED" -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        style = MaterialTheme.typography.bodySmall
                    )

                    when (reservation.attended) {
                        true -> {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "Presença confirmada",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                        false -> {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "● Não compareceu",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        null -> {}
                    }
                }

                if (reservation.status == "ACTIVE") {
                    TextButton(
                        onClick = onCancel,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) { Text("Cancelar") }
                }
            }

            if (reservation.status == "ACTIVE" && reservation.confirmationPin.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showPinDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver PIN de confirmação")
                }
            }
        }
    }
}