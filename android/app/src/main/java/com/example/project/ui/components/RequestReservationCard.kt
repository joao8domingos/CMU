package com.example.project.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.project.R
import com.example.project.data.model.RideRequestResponse

@Composable
fun RequestReservationCard(
    request: RideRequestResponse,
    onCancel: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Rota
            Text(
                text = "${request.departureAddress} → ${request.arrivalAddress}",
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyLarge
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Data e hora
            Text(
                text = "📅 ${request.departureDate} · ${request.departureTime}",
                style = MaterialTheme.typography.bodySmall
            )

            // Tolerância
            if (request.toleranceBeforeMin > 0 || request.toleranceAfterMin > 0) {
                Text(
                    text = "⏱ ±${request.toleranceBeforeMin}min antes / ${request.toleranceAfterMin}min depois",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Raios
            Text(
                text = "📍 Partida: ${request.departureRadiusKm}km · Chegada: ${request.arrivalRadiusKm}km",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Custo máximo
            request.maxCost?.let {
                Text(
                    text = "💶 Máx. ${it}€",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Recorrência
            if (request.recurrence != "NONE") {
                Text(
                    text = "🔁 ${request.recurrence.lowercase().replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Condição meteorológica
            if (request.weatherCondition != "NONE") {
                val weatherText = when (request.weatherCondition) {
                    "ONLY_IF_RAIN" -> "🌧 Só se chover"
                    "ONLY_IF_NO_RAIN" -> "☀️ Só se não chover"
                    else -> request.weatherCondition
                }
                Text(
                    text = weatherText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Notas
            request.notes?.let {
                Text(
                    text = "📝 $it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Status e botão cancelar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (request.status) {
                        "ACTIVE" -> "● Ativo"
                        "CANCELLED" -> "● Cancelado"
                        "MATCHED" -> "● Correspondido"
                        else -> request.status
                    },
                    color = when (request.status) {
                        "ACTIVE" -> MaterialTheme.colorScheme.primary
                        "CANCELLED" -> MaterialTheme.colorScheme.error
                        "MATCHED" -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )

                if (request.status == "ACTIVE") {
                    TextButton(
                        onClick = onCancel,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(stringResource(R.string.create_ride_cancel))
                    }
                }
            }
        }
    }
}