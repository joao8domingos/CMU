package com.example.project.ui.screens

import android.app.Application
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.project.data.local.AppDatabase
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack

class PendingOperationsViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    val pendingRides = db.rideDao().getPendingSyncRidesFlow()
    val pendingRequests = db.rideRequestDao().getPendingRequestsFlow()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingOperationsScreen(
    onBackClick: () -> Unit,
    viewModel: PendingOperationsViewModel = viewModel()
) {
    val rides by viewModel.pendingRides.collectAsState(initial = emptyList())
    val requests by viewModel.pendingRequests.collectAsState(initial = emptyList())

    val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Operações Pendentes (Offline)") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        //Icon(Icons.Default.ArrowBack, contentDescription = "Voltar")
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(
                    text = "A Aguardar Sincronização",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (rides.isEmpty() && requests.isEmpty()) {
                item {
                    Text(
                        text = "Não há operações pendentes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(rides) { ride ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("🚗 Oferta de Viagem", fontWeight = FontWeight.Bold)
                            Badge { Text("Pendente") }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("De: ${ride.departureAddress}")
                        Text("Para: ${ride.arrivalAddress}")
                        Text("Data Partida: ${ride.departureTime}")
                        Text(
                            text = "Criado offline a: ${sdf.format(Date(ride.clientCreatedAt))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(requests) { req ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("🧍 Pedido de Viagem", fontWeight = FontWeight.Bold)
                            Badge { Text("Pendente") }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("De: ${req.departureAddress}")
                        Text("Para: ${req.arrivalAddress}")
                        Text("Data: ${req.departureDate} às ${req.departureTime}")
                        Text(
                            text = "Criado offline a: ${sdf.format(Date(req.clientCreatedAt))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
