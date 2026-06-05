package com.example.project.ui.screens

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
import com.example.project.ui.components.DriverRidesList
import com.example.project.ui.components.PassengerReservationsList
import com.example.project.ui.components.RequestReservationList
import com.example.project.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyRidesScreen(
    userId: String,
    onBackClick: () -> Unit,
    myRidesViewModel: MyRidesViewModel = viewModel(),
    onConfirmAttendance: (rideId: String) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("🚗 Condutor", "🧍 Passageiro", "⏳ Pedidos")

    val driverRides by myRidesViewModel.driverRides.collectAsState()
    val driverLoading by myRidesViewModel.driverLoading.collectAsState()
    val driverHasMore by myRidesViewModel.driverHasMore.collectAsState()

    val passengerReservations by myRidesViewModel.passengerReservations.collectAsState()
    val passengerLoading by myRidesViewModel.passengerLoading.collectAsState()
    val passengerHasMore by myRidesViewModel.passengerHasMore.collectAsState()

    val rideRequests by myRidesViewModel.requestsRides.collectAsState()
    val requestLoading by myRidesViewModel.requestLoading.collectAsState()
    val requestHasMore by myRidesViewModel.requestHasMore.collectAsState()

    val error_conductor by myRidesViewModel.error_conductor.collectAsState()
    val error_passanger by myRidesViewModel.error_passanger.collectAsState()
    val error_request by myRidesViewModel.error_request.collectAsState()

    val cancelError by myRidesViewModel.cancelError.collectAsState()
    val cancelSuccess by myRidesViewModel.cancelSuccess.collectAsState()
    val rideInfoMap by myRidesViewModel.rideInfoMap.collectAsState()

    // carrega a primeira vez
    LaunchedEffect(userId) {
        myRidesViewModel.loadDriverRides(userId, reset = true)
        myRidesViewModel.loadPassengerReservations(userId, reset = true)
        myRidesViewModel.loadRideRequests(userId, reset = true)
    }

    cancelError?.let {
        LaunchedEffect(it) {
            myRidesViewModel.clearCancelMessages()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.my_ride_my)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            // Tabs
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            if (selectedTab == 0) {
                cancelSuccess?.let {
                    Text(it, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(16.dp))
                }
                cancelError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp))
                }
                error_conductor?.let {
                    Text(it, color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp))
                }
            }
            else if (selectedTab == 1){
                error_passanger?.let {
                    Text(
                        it, color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            else {
                error_request?.let {
                    Text(
                        it, color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }



            when (selectedTab) {
                0 -> DriverRidesList(
                    rides = driverRides,
                    isLoading = driverLoading,
                    hasMore = driverHasMore,
                    onLoadMore = { myRidesViewModel.loadDriverRides(userId) },
                    onCancelRide = { rideId ->
                        myRidesViewModel.cancelRide(rideId, userId)
                    },
                    onConfirmAttendance = onConfirmAttendance
                )
                /*
                1 -> PassengerReservationsList(
                    reservations = passengerReservations,
                    isLoading = passengerLoading,
                    hasMore = passengerHasMore,
                    onLoadMore = { myRidesViewModel.loadPassengerReservations(userId) },
                    onCancel = { rideId, reservationId ->
                        myRidesViewModel.cancelReservation(rideId, reservationId, userId)
                    }
                )
                */
                /*
                1 -> PassengerReservationsList(
                    reservations = passengerReservations,
                    isLoading = passengerLoading,
                    hasMore = passengerHasMore,
                    onLoadMore = { myRidesViewModel.loadPassengerReservations(userId) },
                    onCancel = { rideId, reservationId, weatherCondition ->
                        myRidesViewModel.cancelReservation(rideId, reservationId, userId, weatherCondition)
                    }
                )
                */
                1 -> PassengerReservationsList(
                    reservations = passengerReservations,
                    isLoading = passengerLoading,
                    hasMore = passengerHasMore,
                    onLoadMore = { myRidesViewModel.loadPassengerReservations(userId) },
                    rideInfoMap = rideInfoMap,
                    onCancel = { rideId, reservationId, weatherCondition ->
                        myRidesViewModel.cancelReservation(rideId, reservationId, userId, weatherCondition)
                    }
                )
                2 -> RequestReservationList(
                    requests = rideRequests,
                    isLoading = requestLoading,
                    hasMore = requestHasMore,
                    onLoadMore = { myRidesViewModel.loadRideRequests(userId) },
                    onCancel = { requestId ->
                        myRidesViewModel.cancelRideRequest(requestId, userId)
                    }
                )
            }
        }
    }
}