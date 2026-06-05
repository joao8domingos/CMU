package com.example.project.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.project.R
import com.example.project.ui.viewmodel.RideDetailViewModel
import com.example.project.ui.viewmodel.WeatherCondition
import com.example.project.utils.NetworkUtils
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import com.example.project.data.model.UserSession
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RideDetailScreen(
    rideId: String,
    initialDate: String = "",
    onBackClick: () -> Unit,
    onDriverClick: (userId: String) -> Unit,
    viewModel: RideDetailViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val isWifi = remember { NetworkUtils.isOnWifi(context) }

    LaunchedEffect(rideId) { viewModel.loadRide(rideId, initialDate) }
    //LaunchedEffect(rideId) { viewModel.loadRide(rideId) }

    state.successMessage?.let { msg ->
        LaunchedEffect(msg) {
            kotlinx.coroutines.delay(2500)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ride_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { paddingValues ->

        if (state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }
            return@Scaffold
        }

        val ride = state.ride ?: run {
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(R.string.ride_detail_not_found),
                    color = MaterialTheme.colorScheme.error
                )
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.padding(paddingValues).fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {

            // ===== MENSAGENS =====
            item {
                state.successMessage?.let {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    ) {
                        Text(it, modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
                state.errorMessage?.let {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    ) {
                        Text(it, modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }

            // ===== SECÇÃO: ROTA =====
            item {
                DetailSection(title = stringResource(R.string.ride_detail_section_route), icon = Icons.Default.Route) {
                    val cameraPos = rememberCameraPositionState {
                        val midLat = (ride.departureLat + ride.arrivalLat) / 2
                        val midLng = (ride.departureLng + ride.arrivalLng) / 2
                        position = CameraPosition.fromLatLngZoom(LatLng(midLat, midLng), 8f)
                    }
                    GoogleMap(
                        modifier = Modifier.fillMaxWidth().height(150.dp),
                        cameraPositionState = cameraPos,
                        uiSettings = MapUiSettings(
                            zoomControlsEnabled = false,
                            scrollGesturesEnabled = false,
                            zoomGesturesEnabled = false
                        )
                    ) {
                        Marker(
                            state = MarkerState(LatLng(ride.departureLat, ride.departureLng)),
                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN),
                            title = ride.departureAddress
                        )
                        Marker(
                            state = MarkerState(LatLng(ride.arrivalLat, ride.arrivalLng)),
                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED),
                            title = ride.arrivalAddress
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.TripOrigin, null, tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(ride.departureAddress, style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 2)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(ride.arrivalAddress, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f), maxLines = 2)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column {
                            Text(stringResource(R.string.ride_detail_departure_time),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val displayDepartureTime = if (ride.recurrence != "NONE" && state.selectedOccurrenceDate.isNotBlank()) {
                                "${state.selectedOccurrenceDate} ${ride.departureTime.substringAfter(" ").trim()}"
                            } else {
                                ride.departureTime
                            }
                            Text(displayDepartureTime, style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium)
                        }
                        Column {
                            Text(stringResource(R.string.ride_detail_arrival_time),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val displayArrivalTime = if (ride.recurrence != "NONE" && state.selectedOccurrenceDate.isNotBlank()) {
                                "${state.selectedOccurrenceDate} ${ride.estimatedArrivalTime.substringAfter(" ").trim()}"
                            } else {
                                ride.estimatedArrivalTime
                            }
                            Text(displayArrivalTime, style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium)
                        }
                    }

                    if (ride.recurrence != "NONE") {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                if (ride.recurrence == "DAILY") "🔁 Diária" else "🔁 Semanal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // ===== SECÇÃO: CONDUTOR =====
            item {
                DetailSection(title = stringResource(R.string.ride_detail_section_driver), icon = Icons.Default.Person) {
                    val driver = state.driverProfile
                    if (driver == null) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            DriverPhoto(photoBase64 = driver.photoBase64, isWifi = isWifi)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(driver.name, style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold)
                                Text("@${driver.username}", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("⭐ ${String.format("%.1f", driver.averageRating)} (${driver.totalRatings} avaliações)",
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = { onDriverClick(driver.id ?: "") }) {
                                Text(stringResource(R.string.ride_detail_view_profile))
                            }
                        }
                    }
                }
            }

            // ===== SECÇÃO: VEÍCULO =====
            item {
                DetailSection(title = stringResource(R.string.ride_detail_section_vehicle), icon = Icons.Default.DirectionsCar) {
                    Text("🚗 ${ride.vehiclePlate}", style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium)

                    if (ride.vehiclePhotosBase64.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(stringResource(R.string.ride_detail_vehicle_photos),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()).height(100.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ride.vehiclePhotosBase64.forEach { photo ->
                                WifiPhoto(
                                    photoBase64 = photo, isWifi = isWifi,
                                    modifier = Modifier.width(100.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }
                }
            }

            // ===== SECÇÃO: FOTOS DAS LOCALIZAÇÕES =====
            if (ride.departurePhotoBase64 != null || ride.arrivalPhotoBase64 != null) {
                item {
                    DetailSection(title = stringResource(R.string.ride_detail_section_photos), icon = Icons.Default.PhotoCamera) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ride.departurePhotoBase64?.let { photo ->
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.ride_detail_departure_photo),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    WifiPhoto(
                                        photoBase64 = photo, isWifi = isWifi,
                                        modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                }
                            }
                            ride.arrivalPhotoBase64?.let { photo ->
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.ride_detail_arrival_photo),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    WifiPhoto(
                                        photoBase64 = photo, isWifi = isWifi,
                                        modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ===== SECÇÃO: CONDIÇÕES =====
            item {
                DetailSection(title = stringResource(R.string.ride_detail_section_conditions), icon = Icons.Default.Info) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Text(stringResource(R.string.ride_detail_cost),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    "€${String.format("%.2f", ride.cost)}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Column {
                            Text(stringResource(R.string.ride_detail_seats),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${ride.availableSeats} / ${ride.capacity}",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Schedule, null, modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            stringResource(R.string.ride_detail_cancellation, ride.cancellationDeadlineHours),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    ride.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(stringResource(R.string.ride_detail_notes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(notes, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // ===== SECÇÃO: METEOROLOGIA =====
            item {
                DetailSection(title = stringResource(R.string.ride_detail_section_weather), icon = Icons.Default.Cloud) {
                    if (!state.weatherLoaded) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.ride_detail_weather_loading),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        val forecast = state.weatherForecast
                        if (forecast == null) {
                            Text(stringResource(R.string.ride_detail_weather_unavailable),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            val emoji = viewModel.getWeatherEmoji(forecast.weatherCode)
                            val desc = viewModel.getWeatherDescription(forecast.weatherCode)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(emoji, fontSize = 36.sp)
                                Column {
                                    Text(desc,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium)
                                    Text(
                                        "🌡️ ${String.format("%.1f", forecast.tempMin)}°C – ${String.format("%.1f", forecast.tempMax)}°C  |  🌧️ ${forecast.precipitationProbability}% chuva",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        stringResource(R.string.ride_detail_weather_date, forecast.date),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (state.conditionViolated) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Text(
                                state.conditionViolationMessage,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // Passageiros (Apenas Condutor)
            val isDriver = state.ride?.driverUserId == UserSession.userId
            if (isDriver) {
                item {
                    DetailSection(title = "Passageiros Reservados", icon = Icons.Default.Groups) {
                        val passengers = state.passengers
                        if (passengers == null) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        } else if (passengers.isEmpty()) {
                            Text(
                                "Ainda não há reservas para esta viagem.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                passengers.forEach { p ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onDriverClick(p.passengerId) } // Reusa a navegação de perfil
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.PersonOutline, null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(p.passengerName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text("ID: ${p.passengerId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (p != passengers.last()) {
                                        HorizontalDivider(modifier = Modifier.padding(start = 32.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }




            // ===== SECÇÃO: RESERVA =====
            item {
                DetailSection(
                    title = stringResource(R.string.ride_detail_section_reservation),
                    icon = Icons.Default.ConfirmationNumber
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ride_detail_balance),
                            style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "€${String.format("%.2f", state.userBalance)}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (state.userBalance >= ride.cost)
                                MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val hasReservation = state.userReservation != null
                    val isDriver = state.ride?.driverUserId == UserSession.userId

                    if (isDriver) {
                        // condutor não pode reservar a própria viagem
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "És o condutor desta viagem",
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    else if (!hasReservation) {
                        if (state.weatherLoaded) {
                            Text(stringResource(R.string.ride_detail_weather_condition),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                WeatherCondition.entries.forEach { condition ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.setSelectedCondition(condition) }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = state.selectedCondition == condition,
                                            onClick = { viewModel.setSelectedCondition(condition) }
                                        )
                                        Text(condition.label, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        val ride = state.ride
                        if (ride != null && ride.recurrence != "NONE" && state.availableOccurrences.isNotEmpty()) {
                            Text(
                                "Select occurrence date",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            var expanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = expanded,
                                onExpandedChange = { expanded = !expanded }
                            ) {
                                OutlinedTextField(
                                    value = state.selectedOccurrenceDate,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Date") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                                    modifier = Modifier
                                        .menuAnchor()
                                        .fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = expanded,
                                    onDismissRequest = { expanded = false }
                                ) {
                                    state.availableOccurrences.forEach { date ->
                                        DropdownMenuItem(
                                            text = { Text(date) },
                                            onClick = {
                                                viewModel.setOccurrenceDate(date)
                                                expanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }



                        val canReserve = ride != null && state.userBalance >= (ride.cost ?: 0.0) && (ride.availableSeats ?: 0) > 0
                        Button(
                            onClick = { viewModel.reserve() },
                            enabled = canReserve && !state.isReserving,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (state.isReserving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Default.ConfirmationNumber, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.ride_detail_reserve_button, ride?.cost ?: 0.0))
                            }
                        }

                        if (!canReserve && (ride?.availableSeats ?: 0) == 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(stringResource(R.string.ride_detail_no_seats),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error)
                        } else if (!canReserve && state.userBalance < (ride?.cost ?: 0.0)) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(stringResource(R.string.ride_detail_insufficient_balance),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error)
                        }

                    } else {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.ride_detail_reserved),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                val condLabel = WeatherCondition.entries
                                    .find { it.value == state.userReservation!!.weatherCondition }?.label
                                    ?: WeatherCondition.NONE.label
                                Text(
                                    "${stringResource(R.string.ride_detail_condition_label)}: $condLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    "${stringResource(R.string.ride_detail_paid)}: €${String.format("%.2f", state.userReservation!!.amountPaid)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = { viewModel.cancelReservation() },
                            enabled = !state.isCancelling,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            if (state.isCancelling) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Cancel, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.ride_detail_cancel_reservation))
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.ride_detail_cancellation_warning, ride.cancellationDeadlineHours),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// ===== COMPOSABLES PRIVADOS =====

@Composable
private fun DetailSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(title, style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) { content() }
        }
    }
}

@Composable
private fun DriverPhoto(photoBase64: String?, isWifi: Boolean) {
    var load by remember { mutableStateOf(isWifi) }
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable { load = true },
        contentAlignment = Alignment.Center
    ) {
        if (photoBase64 != null && load) {
            val bmp = remember(photoBase64) {
                val b = Base64.decode(photoBase64, Base64.DEFAULT)
                android.graphics.BitmapFactory.decodeByteArray(b, 0, b.size).asImageBitmap()
            }
            Image(bmp, null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(Icons.Default.Person, null, modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer)
            if (photoBase64 != null && !load) {
                Text("📷", modifier = Modifier.align(Alignment.BottomEnd), fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun WifiPhoto(photoBase64: String, isWifi: Boolean, modifier: Modifier) {
    var load by remember { mutableStateOf(isWifi) }
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { load = true },
        contentAlignment = Alignment.Center
    ) {
        if (load) {
            val bmp = remember(photoBase64) {
                val b = Base64.decode(photoBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(b, 0, b.size)?.asImageBitmap()
            }
            bmp?.let { Image(it, null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        } else {
            Icon(Icons.Default.PhotoCamera, null, modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}