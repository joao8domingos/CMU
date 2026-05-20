package com.example.project.ui.components

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.project.R
import com.example.project.data.model.UserProfileResponse
import com.example.project.ui.viewmodel.ProfileViewModel
import com.example.project.utils.NetworkUtils

@Composable
fun ProfileContent(
    onAddVehicleClick: () -> Unit = {},
    profile: UserProfileResponse,
    isOwnProfile: Boolean,
    currentUserId: String?,
    context: Context,
    paddingValues: PaddingValues,
    viewModel: ProfileViewModel
) {
    val isWifi = remember { NetworkUtils.isOnWifi(context) }
    val canRate by viewModel.canRate.collectAsState()
    var showRatingDialogRole by remember { mutableStateOf<String?>(null) }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { viewModel.updatePhoto(profile.id ?: "", it, context) }
    }

    LazyColumn(
        modifier = Modifier
            .padding(paddingValues)
            .fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Foto e nome
        item {
            Spacer(modifier = Modifier.height(24.dp))
            ProfilePhotoComposable(
                photoBase64 = profile.photoBase64,
                isWifi = isWifi,
                onClick = { if (isOwnProfile) photoLauncher.launch("image/*") }
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                profile.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                "⭐ ${profile.averageRating} (${profile.totalRatings})",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(24.dp))
        }

        // Info básica
        item {
            ProfileSection(title = stringResource(R.string.profile_content_inf)) {
                ProfileInfoRow("📧", profile.email)
                Spacer(modifier = Modifier.height(8.dp))
                ProfileInfoRow("👤", "@${profile.username}")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Saldo
        item {
            BalanceSection(
                balance = profile.balance,
                isOwnProfile = isOwnProfile,
                onSetBalance = { newBalance ->
                    viewModel.setBalance(profile.id ?: "", newBalance)
                }
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Veículos
        item {
            ProfileSection(title = stringResource(R.string.profile_content_cars)) {
                if (profile.vehicles.isEmpty()) {
                    Text(
                        text = stringResource(R.string.profile_content_without_cars),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    profile.vehicles.forEach { vehicle ->
                        VehicleCard(vehicle = vehicle, isWifi)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
                if (isOwnProfile) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onAddVehicleClick,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(stringResource(R.string.profile_content_more_cars))
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Avaliações como Condutor
        item {
            ProfileSection(title = "🚗 Avaliações como Condutor") {
                (5 downTo 1).forEach { stars ->
                    val count = profile.ratingsAsDriver[stars.toString()] ?: 0
                    val total = profile.ratingsAsDriver.values.sum().takeIf { it > 0 } ?: 1
                    RatingBar(stars = stars, count = count, fraction = count.toFloat() / total)
                    Spacer(modifier = Modifier.height(6.dp))
                }
                if (!isOwnProfile && currentUserId != null && canRate.canRateAsPassenger) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showRatingDialogRole = "DRIVER" },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Avaliar como condutor")
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Avaliações como Passageiro
        item {
            ProfileSection(title = "🧍 Avaliações como Passageiro") {
                (5 downTo 1).forEach { stars ->
                    val count = profile.ratingsAsPassenger[stars.toString()] ?: 0
                    val total = profile.ratingsAsPassenger.values.sum().takeIf { it > 0 } ?: 1
                    RatingBar(stars = stars, count = count, fraction = count.toFloat() / total)
                    Spacer(modifier = Modifier.height(6.dp))
                }
                if (!isOwnProfile && currentUserId != null && canRate.canRateAsDriver) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showRatingDialogRole = "PASSENGER" },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Avaliar como passageiro")
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Comentários como Condutor
        item {
            ProfileSection(title = "💬 Comentários como Condutor") {
                if (profile.commentsAsDriver.isEmpty()) {
                    Text(
                        text = stringResource(R.string.profile_content_no_comments),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        items(profile.commentsAsDriver) { comment ->
            CommentCard(comment = comment)
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Comentários como Passageiro
        item {
            ProfileSection(title = "💬 Comentários como Passageiro") {
                if (profile.commentsAsPassenger.isEmpty()) {
                    Text(
                        text = stringResource(R.string.profile_content_no_comments),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        items(profile.commentsAsPassenger) { comment ->
            CommentCard(comment = comment)
            Spacer(modifier = Modifier.height(8.dp))
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    // Fora do LazyColumn
    showRatingDialogRole?.let { role ->
        RatingDialog(
            onDismiss = { showRatingDialogRole = null },
            onConfirm = { stars, comment ->
                viewModel.submitRating(profile.id ?: "", currentUserId!!, stars, comment, role)
                showRatingDialogRole = null
            }
        )
    }
}

@Composable
fun BalanceSection(
    balance: Double,
    isOwnProfile: Boolean,
    onSetBalance: (Double) -> Unit
) {
    var balanceInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ProfileSection(title = "💰 Saldo") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Saldo atual",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    "€${String.format("%.2f", balance)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }

        if (isOwnProfile) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "Definir novo saldo",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = balanceInput,
                    onValueChange = { balanceInput = it; errorMsg = null },
                    label = { Text("Valor em euros") },
                    placeholder = { Text("Ex: 50") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    prefix = { Text("€") },
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val amount = balanceInput.replace(",", ".").toDoubleOrNull()
                        when {
                            amount == null -> errorMsg = "Valor inválido"
                            amount < 0 -> errorMsg = "O saldo não pode ser negativo"
                            else -> {
                                onSetBalance(amount)
                                balanceInput = ""
                            }
                        }
                    },
                    enabled = balanceInput.isNotBlank()
                ) {
                    Text("Definir")
                }
            }
            errorMsg?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}