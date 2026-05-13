package com.example.project.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.project.data.model.ReservationResponse
import com.example.project.data.model.RideResponse
import com.example.project.ui.viewmodel.MyRidesViewModel
import com.example.project.R

@Composable
fun PassengerReservationCard(
    reservation: ReservationResponse,
    onCancel: () -> Unit
) {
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

                    Text(
                        "💶 ${reservation.amountPaid}€",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "📅 ${reservation.createdAt}",
                        style = MaterialTheme.typography.bodySmall
                    )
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
                }

                if (reservation.status == "ACTIVE") {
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