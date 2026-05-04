package com.example.project.ui.screens

import android.Manifest
import android.graphics.BitmapFactory
import android.location.Geocoder
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.project.R
import com.example.project.data.model.FavoriteLocationResponse
import com.example.project.data.model.RideResponse
import com.example.project.ui.viewmodel.SearchRideViewModel
import com.example.project.utils.NetworkUtils
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchRideScreen(
    onBackClick: () -> Unit,
    viewModel: SearchRideViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isWifi = remember { NetworkUtils.isOnWifi(context) }

    var filtersExpanded by remember { mutableStateOf(true) }
    var showDeparturePicker by remember { mutableStateOf(false) }
    var showArrivalPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimeFromPicker by remember { mutableStateOf(false) }
    var showTimeToPicker by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    // Paginação automática ao chegar ao fim da lista
    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 3
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore && !state.isLoadingMore && state.hasMore) {
            viewModel.loadMore()
        }
    }

    // Câmara do mapa
    val lisbon = LatLng(38.7223, -9.1393)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(lisbon, 10f)
    }

    // Centrar mapa no ponto de partida quando é escolhido
    LaunchedEffect(state.departureLat, state.departureLng) {
        if (state.departureLat != 0.0) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(state.departureLat, state.departureLng), 12f
                )
            )
        }
    }

    // GPS — permission + centrar mapa na localização atual
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val locationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                    location?.let {
                        scope.launch {
                            cameraPositionState.animate(
                                CameraUpdateFactory.newLatLngZoom(
                                    LatLng(it.latitude, it.longitude), 13f
                                )
                            )
                        }
                    }
                }
            } catch (_: SecurityException) {}
        }
    }

    // Dialogs de data/hora
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        viewModel.setDate(
                            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(millis))
                        )
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.create_ride_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.create_ride_cancel))
                }
            }
        ) { DatePicker(state = datePickerState) }
    }

    if (showTimeFromPicker) {
        val timeState = rememberTimePickerState()
        SearchTimePickerDialog(
            title = stringResource(R.string.search_ride_time_from),
            timePickerState = timeState,
            onConfirm = {
                viewModel.setTimeFrom(String.format("%02d:%02d", timeState.hour, timeState.minute))
                showTimeFromPicker = false
            },
            onDismiss = { showTimeFromPicker = false }
        )
    }

    if (showTimeToPicker) {
        val timeState = rememberTimePickerState()
        SearchTimePickerDialog(
            title = stringResource(R.string.search_ride_time_to),
            timePickerState = timeState,
            onConfirm = {
                viewModel.setTimeTo(String.format("%02d:%02d", timeState.hour, timeState.minute))
                showTimeToPicker = false
            },
            onDismiss = { showTimeToPicker = false }
        )
    }

    if (showDeparturePicker) {
        SearchLocationPickerDialog(
            title = stringResource(R.string.search_ride_departure),
            initialLat = state.departureLat,
            initialLng = state.departureLng,
            favoriteLocations = state.favoriteLocations,
            onLocationSelected = { lat, lng, address ->
                viewModel.setDepartureLocation(address, lat, lng)
                showDeparturePicker = false
            },
            onDismiss = { showDeparturePicker = false }
        )
    }

    if (showArrivalPicker) {
        SearchLocationPickerDialog(
            title = stringResource(R.string.search_ride_arrival),
            initialLat = state.arrivalLat,
            initialLng = state.arrivalLng,
            favoriteLocations = state.favoriteLocations,
            onLocationSelected = { lat, lng, address ->
                viewModel.setArrivalLocation(address, lat, lng)
                showArrivalPicker = false
            },
            onDismiss = { showArrivalPicker = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.search_ride_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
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

            // ========== FILTROS ==========
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {

                    // Cabeçalho colapsável
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { filtersExpanded = !filtersExpanded },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.search_ride_filters),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (filtersExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null
                        )
                    }

                    if (filtersExpanded) {
                        Spacer(modifier = Modifier.height(10.dp))

                        // --- Ponto de partida ---
                        SearchLocationField(
                            label = stringResource(R.string.search_ride_departure),
                            address = state.departureAddress,
                            placeholder = stringResource(R.string.search_ride_pick_location),
                            isRequired = true,
                            onClear = null,
                            onTap = { showDeparturePicker = true }
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Raio de partida
                        Text(
                            text = stringResource(R.string.search_ride_departure_radius, state.departureRadiusKm),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = state.departureRadiusKm.toFloat(),
                            onValueChange = { viewModel.setDepartureRadius(it.toInt()) },
                            valueRange = 1f..50f,
                            steps = 48
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // --- Ponto de chegada ---
                        SearchLocationField(
                            label = stringResource(R.string.search_ride_arrival),
                            address = state.arrivalAddress,
                            placeholder = stringResource(R.string.search_ride_optional),
                            isRequired = false,
                            onClear = if (state.arrivalAddress.isNotBlank()) ({ viewModel.clearArrival() }) else null,
                            onTap = { showArrivalPicker = true }
                        )

                        // Raio de chegada (só aparece se chegada estiver preenchida)
                        if (state.arrivalAddress.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.search_ride_arrival_radius, state.arrivalRadiusKm),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = state.arrivalRadiusKm.toFloat(),
                                onValueChange = { viewModel.setArrivalRadius(it.toInt()) },
                                valueRange = 1f..50f,
                                steps = 48
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(8.dp))

                        // --- Data ---
                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDatePicker = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.search_ride_date),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (state.date.isBlank()) stringResource(R.string.search_ride_optional)
                                        else state.date,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (state.date.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (state.date.isNotBlank()) {
                                    IconButton(
                                        onClick = { viewModel.clearDate() },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // --- Janela horária (só aparece se data estiver preenchida) ---
                        if (state.date.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // A partir das
                                OutlinedCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { showTimeFromPicker = true }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = stringResource(R.string.search_ride_time_from),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (state.timeFrom.isBlank()) "--:--" else state.timeFrom,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (state.timeFrom.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                                            else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                // Hora de partida limite
                                OutlinedCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { showTimeToPicker = true }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = stringResource(R.string.search_ride_time_to),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (state.timeTo.isBlank()) "--:--" else state.timeTo,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (state.timeTo.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                                            else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }

                        state.errorMessage?.let {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                filtersExpanded = false
                                viewModel.search()
                            },
                            enabled = !state.isLoading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.search_ride_button))
                            }
                        }
                    }
                }
            }

            // ========== MAPA ==========
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false)
                ) {
                    state.rides.forEach { ride ->
                        Marker(
                            state = MarkerState(position = LatLng(ride.departureLat, ride.departureLng)),
                            icon = BitmapDescriptorFactory.defaultMarker(
                                if (ride.isFavoriteDeparture) BitmapDescriptorFactory.HUE_YELLOW
                                else BitmapDescriptorFactory.HUE_AZURE
                            ),
                            title = ride.departureAddress,
                            snippet = "${ride.arrivalAddress} · €${String.format("%.2f", ride.cost)}"
                        )
                    }
                }

                // Botão GPS
                FloatingActionButton(
                    onClick = {
                        locationPermLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .size(40.dp),
                    containerColor = MaterialTheme.colorScheme.surface,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp)
                ) {
                    Icon(
                        Icons.Default.MyLocation,
                        contentDescription = stringResource(R.string.search_ride_my_location),
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // ========== RESULTADOS ==========
            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator() }
                }

                state.hasSearched && state.rides.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.search_ride_no_results),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                state.rides.isNotEmpty() -> {
                    Text(
                        text = stringResource(R.string.search_ride_results_count, state.rides.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(state.rides) { _, ride ->
                            RideResultCard(ride = ride, isWifi = isWifi)
                        }

                        if (state.isLoadingMore) {
                            item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) { CircularProgressIndicator(modifier = Modifier.size(28.dp)) }
                            }
                        }

                        if (!state.hasMore && state.rides.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.search_ride_end_of_results),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                        .wrapContentWidth(Alignment.CenterHorizontally)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ========== COMPOSABLES PRIVADOS ==========

@Composable
private fun SearchLocationField(
    label: String,
    address: String,
    placeholder: String,
    isRequired: Boolean,
    onClear: (() -> Unit)?,
    onTap: () -> Unit
) {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onTap() }
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isRequired) Icons.Default.TripOrigin else Icons.Default.LocationOn,
                contentDescription = null,
                tint = if (isRequired) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (address.isBlank()) placeholder else address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (address.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onClear != null) {
                IconButton(onClick = onClear, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun RideResultCard(ride: RideResponse, isWifi: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {

            // Partida → Chegada
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Default.TripOrigin,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = ride.departureAddress,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.padding(horizontal = 4.dp).size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = ride.arrivalAddress,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Data e hora
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = ride.departureTime,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Chips: custo, lugares, recorrência, favorito + foto de localização
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "€${String.format("%.2f", ride.cost)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "${ride.capacity}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (ride.recurrence != "NONE") {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = if (ride.recurrence == "DAILY") "Diária" else "Semanal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (ride.isFavoriteDeparture) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Foto do local de partida com lógica WiFi/dados
                ride.departurePhotoBase64?.let { photo ->
                    RidePhotoThumbnail(photoBase64 = photo, isWifi = isWifi)
                }
            }
        }
    }
}

@Composable
private fun RidePhotoThumbnail(photoBase64: String, isWifi: Boolean) {
    var loadPhoto by remember { mutableStateOf(isWifi) }

    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { loadPhoto = true },
        contentAlignment = Alignment.Center
    ) {
        if (loadPhoto) {
            val bitmap = remember(photoBase64) {
                val bytes = Base64.decode(photoBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }
            bitmap?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        } else {
            Icon(
                Icons.Default.PhotoCamera,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchTimePickerDialog(
    title: String,
    timePickerState: TimePickerState,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = timePickerState) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.create_ride_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.create_ride_cancel)) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchLocationPickerDialog(
    title: String,
    initialLat: Double,
    initialLng: Double,
    favoriteLocations: List<FavoriteLocationResponse>,
    onLocationSelected: (lat: Double, lng: Double, address: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lisbon = LatLng(38.7223, -9.1393)

    var markerPosition by remember {
        mutableStateOf(
            if (initialLat != 0.0 && initialLng != 0.0) LatLng(initialLat, initialLng) else null
        )
    }
    var selectedAddress by remember { mutableStateOf("") }
    var searchText by remember { mutableStateOf("") }
    var showFavorites by remember { mutableStateOf(false) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            markerPosition ?: lisbon,
            if (markerPosition != null) 15f else 10f
        )
    }

    LaunchedEffect(markerPosition) {
        markerPosition?.let { pos ->
            try {
                @Suppress("DEPRECATION")
                val addresses = Geocoder(context, Locale.getDefault())
                    .getFromLocation(pos.latitude, pos.longitude, 1)
                selectedAddress = addresses?.firstOrNull()?.getAddressLine(0)
                    ?: "${String.format("%.5f", pos.latitude)}, ${String.format("%.5f", pos.longitude)}"
            } catch (_: Exception) {
                selectedAddress = "${String.format("%.5f", pos.latitude)}, ${String.format("%.5f", pos.longitude)}"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.9f),
            shape = MaterialTheme.shapes.large
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        label = { Text(stringResource(R.string.create_ride_search_address)) },
                        trailingIcon = {
                            IconButton(onClick = {
                                scope.launch {
                                    try {
                                        @Suppress("DEPRECATION")
                                        val addresses = Geocoder(context, Locale.getDefault())
                                            .getFromLocationName(searchText, 1)
                                        addresses?.firstOrNull()?.let { addr ->
                                            val pos = LatLng(addr.latitude, addr.longitude)
                                            markerPosition = pos
                                            cameraPositionState.animate(
                                                CameraUpdateFactory.newLatLngZoom(pos, 15f)
                                            )
                                        }
                                    } catch (_: Exception) {}
                                }
                            }) {
                                Icon(Icons.Default.Search, contentDescription = null)
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (favoriteLocations.isNotEmpty()) {
                        IconButton(onClick = { showFavorites = !showFavorites }) {
                            Icon(
                                imageVector = if (showFavorites) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = null,
                                tint = if (showFavorites) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (showFavorites && favoriteLocations.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column {
                            Text(
                                text = stringResource(R.string.create_ride_favorites_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                            favoriteLocations.forEach { fav ->
                                ListItem(
                                    headlineContent = {
                                        Text(fav.address, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                    },
                                    leadingContent = {
                                        Icon(Icons.Default.LocationOn, contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier.clickable {
                                        val pos = LatLng(fav.lat, fav.lng)
                                        markerPosition = pos
                                        selectedAddress = fav.address
                                        showFavorites = false
                                        scope.launch {
                                            cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(pos, 15f))
                                        }
                                    }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                GoogleMap(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    cameraPositionState = cameraPositionState,
                    onMapClick = { latLng -> markerPosition = latLng }
                ) {
                    markerPosition?.let { pos ->
                        Marker(state = MarkerState(position = pos), title = selectedAddress)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (selectedAddress.isNotBlank()) {
                    Text(
                        text = "📍 $selectedAddress",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.create_ride_cancel)) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            markerPosition?.let { pos ->
                                onLocationSelected(pos.latitude, pos.longitude, selectedAddress)
                            }
                        },
                        enabled = markerPosition != null
                    ) { Text(stringResource(R.string.create_ride_confirm)) }
                }
            }
        }
    }
}