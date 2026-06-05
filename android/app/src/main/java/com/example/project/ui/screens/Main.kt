package com.example.project.ui.screens

import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.project.R
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight


import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Person
import com.example.project.ui.components.MainMenuButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.example.project.utils.NetworkUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onAccountClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onOfferRideClick: () -> Unit,
    onSearchRideClick: () -> Unit,
    onMyRidesClick: () -> Unit,
    onUsersClick: () -> Unit,
    onCreateRideRequestClick: () -> Unit,
    onPendingOperationsClick: () -> Unit
) {
    val context = LocalContext.current
    val isWifi by NetworkUtils.observeWifi(context).collectAsState(initial = NetworkUtils.isOnWifi(context))
    var showOfflineDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },

                actions = {
                    if (!isWifi) {
                        IconButton(onClick = { showOfflineDialog = true }) {
                            Icon(
                                Icons.Default.WifiOff,
                                contentDescription = "Modo Offline",
                                tint = Color.Red
                            )
                        }
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                    IconButton(onClick = onAccountClick) {
                        Icon(Icons.Default.Person, contentDescription = "Profile")
                    }
                }
            )
        }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize() // 👈 Colocado no topo para ocupar o ecrã inteiro primeiro
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── Condutor ──────────────────────────────────────
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = "🚗  Condutor",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                HorizontalDivider(modifier = Modifier.weight(1f))
            }

            MainMenuButton(
                label = stringResource(R.string.main_create),
                onClick = onOfferRideClick
            )

            Spacer(modifier = Modifier.height(24.dp))


            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f))
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = "🧍  Passageiro",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                HorizontalDivider(modifier = Modifier.weight(1f))
            }

            MainMenuButton(
                label = stringResource(R.string.main_search),
                onClick = onSearchRideClick
            )

            Spacer(modifier = Modifier.height(8.dp))

            MainMenuButton(
                label = stringResource(R.string.main_create_request),
                onClick = onCreateRideRequestClick
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                HorizontalDivider(modifier = Modifier.weight(2f))
            }


            MainMenuButton(
                label = stringResource(R.string.main_see),
                onClick = onMyRidesClick
            )

            Spacer(modifier = Modifier.height(8.dp))

            MainMenuButton(
                label = stringResource(R.string.main_users),
                onClick = onUsersClick
            )

            if (!isWifi) {
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(2f))
                }

                MainMenuButton(
                    label = "Operações Pendentes",
                    onClick = onPendingOperationsClick
                )
            }
        }

    }

    if (showOfflineDialog) {
        AlertDialog(
            onDismissRequest = { showOfflineDialog = false },
            title = {
                Text("Modo Offline", fontWeight = FontWeight.Bold)
            },
            text = {
                Text("Estás sem ligação à internet.\n\nAinda podes utilizar as seguintes funcionalidades:\n- Criar Ofertas de Viagem\n- Criar Pedidos de Viagem\n\nEstas operações serão guardadas no teu dispositivo e sincronizadas automaticamente assim que tiveres ligação.")
            },
            confirmButton = {
                TextButton(onClick = { showOfflineDialog = false }) {
                    Text("Entendido")
                }
            }
        )
    }
}