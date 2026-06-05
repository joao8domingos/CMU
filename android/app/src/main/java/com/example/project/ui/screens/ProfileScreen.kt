package com.example.project.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import com.example.project.R
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.ui.text.font.FontWeight
import com.example.project.ui.viewmodel.ProfileViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.project.ui.viewmodel.ProfileState
import com.example.project.ui.viewmodel.ActionState
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import com.example.project.ui.components.ProfileContent
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.RadioButton
import com.example.project.data.model.ReportReason

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userId: String,
    currentUserId: String? = null,
    onBackClick: () -> Unit,
    onLogOutClick: () -> Unit,
    onSettingsClick: () -> Unit,
    isOwnProfile: Boolean = true,
    profileViewModel: ProfileViewModel = viewModel(),
    onAddVehicleClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val profileState by profileViewModel.profileState.collectAsState()

    val reportedReasons by profileViewModel.reportedReasons.collectAsState()
    val hasPendingWarning by profileViewModel.hasPendingWarning.collectAsState()
    val reportSuccess by profileViewModel.reportSuccess.collectAsState()

    var showReportDialog by remember { mutableStateOf(false) }
    var selectedReason by remember { mutableStateOf<ReportReason?>(null) }

    val canReport by profileViewModel.canReport.collectAsState()

    LaunchedEffect(userId) {
        profileViewModel.loadProfile(userId)
        if (!isOwnProfile && currentUserId != null) {
            profileViewModel.loadCanRate(userId, currentUserId)
        }
        if (currentUserId != null) {
            profileViewModel.loadReportStatus(currentUserId, userId)
        }
    }

    LaunchedEffect(reportSuccess) {
        if (reportSuccess) profileViewModel.resetReportSuccess()
    }

    // Diálogo de denúncia — overlay, fora do Scaffold
    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false; selectedReason = null },
            title = { Text("Reportar utilizador") },
            text = {
                Column {
                    Text(
                        "Seleciona a razão da denúncia:",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    ReportReason.entries
                        .filter { it.name !in reportedReasons }
                        .forEach { reason ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedReason = reason }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedReason == reason,
                                    onClick = { selectedReason = reason }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(reason.displayName)
                            }
                        }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedReason?.let {
                            profileViewModel.submitReport(currentUserId!!, userId, it.name)
                        }
                        showReportDialog = false
                        selectedReason = null
                    },
                    enabled = selectedReason != null
                ) { Text("Denunciar") }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false; selectedReason = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.profile_profile)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    if (isOwnProfile) {
                        TextButton(onClick = onLogOutClick) { Text(stringResource(R.string.profile_out)) }
                    }
                }
            )
        }
    ) { paddingValues ->

        when (val state = profileState) {
            is ProfileState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is ProfileState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                }
            }

            is ProfileState.Success -> {
                ProfileContent(
                    profile = state.profile,
                    isOwnProfile = isOwnProfile,
                    currentUserId = currentUserId,
                    context = context,
                    paddingValues = paddingValues,
                    viewModel = profileViewModel,
                    onAddVehicleClick = onAddVehicleClick,
                    reportedReasons = reportedReasons,
                    hasPendingWarning = hasPendingWarning,
                    canReport = canReport,
                    onReportClick = { showReportDialog = true }
                )
            }
        }
    }
}