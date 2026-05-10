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


import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Person
import com.example.project.ui.components.MainMenuButton


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onAccountClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onOfferRideClick: () -> Unit,
    onSearchRideClick: () -> Unit,
    onMyRidesClick: () -> Unit,
    onUsersClick: () -> Unit,
    onCreateRideRequestClick: () -> Unit
) {

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },

                actions = {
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
                .padding(paddingValues)
                .padding(24.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            MainMenuButton(
                label = stringResource(R.string.main_create),
                onClick = onOfferRideClick
            )

            Spacer(modifier = Modifier.height(16.dp))

            MainMenuButton(
                label = stringResource(R.string.main_search),
                onClick = onSearchRideClick
            )

            Spacer(modifier = Modifier.height(16.dp))

            MainMenuButton(
                label = stringResource(R.string.main_create_request),
                onClick = onCreateRideRequestClick
            )

            Spacer(modifier = Modifier.height(16.dp))

            MainMenuButton(
                label = stringResource(R.string.main_see),
                onClick = onMyRidesClick
            )



            Spacer(modifier = Modifier.height(16.dp))

            MainMenuButton(
                label = stringResource(R.string.main_users),
                onClick = onUsersClick
            )


        }

    }

}