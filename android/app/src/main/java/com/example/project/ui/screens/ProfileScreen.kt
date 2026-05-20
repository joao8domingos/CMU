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
import androidx.compose.ui.platform.LocalContext
import com.example.project.ui.components.ProfileContent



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

    // ProfileScreen.kt — dentro do LaunchedEffect
    LaunchedEffect(userId) {
        profileViewModel.loadProfile(userId)
        if (!isOwnProfile && currentUserId != null) {
            profileViewModel.loadCanRate(userId, currentUserId)
        }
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
                    onAddVehicleClick = onAddVehicleClick
                )
            }

        }

    }

}