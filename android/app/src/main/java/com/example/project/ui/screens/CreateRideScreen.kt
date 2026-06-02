package com.example.project.ui.screens

import android.graphics.BitmapFactory
import android.location.Geocoder
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.project.R
import com.example.project.data.model.FavoriteLocationResponse
import com.example.project.ui.viewmodel.CreateRideViewModel
import com.example.project.ui.viewmodel.Recurrence
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRideScreen(
    onBackClick: () -> Unit,
    viewModel: CreateRideViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val isWifi by com.example.project.utils.NetworkUtils.observeWifi(context).collectAsState(initial = com.example.project.utils.NetworkUtils.isOnWifi(context))

    var showDeparturePicker by remember { mutableStateOf(false) }
    var showArrivalPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDepartureTimePicker by remember { mutableStateOf(false) }
    var showArrivalTimePicker by remember { mutableStateOf(false) }

    var showArrivalDatePicker by remember { mutableStateOf(false) }

    val departurePL = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> uri?.let { viewModel.setDeparturePhoto(context, it) } }

    val arrivalPL = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> uri?.let { viewModel.setArrivalPhoto(context, it) } }

    val vehiclePL = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> uri?.let { viewModel.addVehiclePhoto(context, it) } }

    LaunchedEffect(state.isSuccess) {
        if (state.isSuccess) {
            viewModel.resetSuccess()
            onBackClick()
        }
    }

    if (showDeparturePicker) {
        LocationPickerDialog(
            title = stringResource(R.string.create_ride_departure_picker_title),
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
        LocationPickerDialog(
            title = stringResource(R.string.create_ride_arrival_picker_title),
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

    if (showArrivalDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showArrivalDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        viewModel.setArrivalDate(
                            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(millis))
                        )
                    }
                    showArrivalDatePicker = false
                }) { Text(stringResource(R.string.create_ride_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showArrivalDatePicker = false }) {
                    Text(stringResource(R.string.create_ride_cancel))
                }
            }
        ) { DatePicker(state = datePickerState) }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        viewModel.setDepartureDate(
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

    if (showDepartureTimePicker) {
        val timeState = rememberTimePickerState()
        TimePickerAlertDialog(
            title = stringResource(R.string.create_ride_departure_time_picker_title),
            timePickerState = timeState,
            onConfirm = {
                viewModel.setDepartureTime(
                    String.format("%02d:%02d", timeState.hour, timeState.minute)
                )
                showDepartureTimePicker = false
            },
            onDismiss = { showDepartureTimePicker = false }
        )
    }

    if (showArrivalTimePicker) {
        val timeState = rememberTimePickerState()
        TimePickerAlertDialog(
            title = stringResource(R.string.create_ride_arrival_time_picker_title),
            timePickerState = timeState,
            onConfirm = {
                viewModel.setEstimatedArrivalTime(
                    String.format("%02d:%02d", timeState.hour, timeState.minute)
                )
                showArrivalTimePicker = false
            },
            onDismiss = { showArrivalTimePicker = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.create_ride_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.create_ride_back)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            state.errorMessage?.let { errorMsg ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMsg,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // ========== SECÇÃO 1: ROTA ==========
            SectionHeader(
                title = stringResource(R.string.create_ride_section_route),
                icon = Icons.Default.LocationOn
            )

            LocationField(
                label = stringResource(R.string.create_ride_departure),
                address = state.departureAddress,
                isFavorite = state.isFavoriteDeparture,
                showFavorite = true,
                onFavoriteToggle = { viewModel.setFavoriteDeparture(it) },
                onPickLocation = { showDeparturePicker = true },
                photo = state.departurePhotoBase64,
                onAddPhoto = { departurePL.launch("image/*") },
                onRemovePhoto = { viewModel.removeDeparturePhoto() },
                isWifi = isWifi,
                onAddressChange = { viewModel.setDepartureLocation(it, 0.0, 0.0) }
            )

            Spacer(modifier = Modifier.height(4.dp))

            LocationField(
                label = stringResource(R.string.create_ride_arrival),
                address = state.arrivalAddress,
                showFavorite = false,
                onPickLocation = { showArrivalPicker = true },
                photo = state.arrivalPhotoBase64,
                onAddPhoto = { arrivalPL.launch("image/*") },
                onRemovePhoto = { viewModel.removeArrivalPhoto() },
                isWifi = isWifi,
                onAddressChange = { viewModel.setArrivalLocation(it, 0.0, 0.0) }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // ========== SECÇÃO 2: HORÁRIO ==========
            SectionHeader(
                title = stringResource(R.string.create_ride_section_schedule),
                icon = Icons.Default.Schedule
            )

            // — Partida —
            Text(
                "Partida",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CalendarMonth, null, modifier = Modifier.padding(end = 4.dp))
                    Text(
                        if (state.departureDate.isBlank())
                            stringResource(R.string.create_ride_select_date)
                        else state.departureDate
                    )
                }
                OutlinedButton(
                    onClick = { showDepartureTimePicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (state.departureTime.isBlank())
                            stringResource(R.string.create_ride_departure_time)
                        else state.departureTime
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // — Chegada —
            Text(
                "Chegada estimada",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showArrivalDatePicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CalendarMonth, null, modifier = Modifier.padding(end = 4.dp))
                    Text(
                        if (state.arrivalDate.isBlank())
                            stringResource(R.string.create_ride_select_date)
                        else state.arrivalDate
                    )
                }
                OutlinedButton(
                    onClick = { showArrivalTimePicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (state.estimatedArrivalTime.isBlank())
                            stringResource(R.string.create_ride_arrival_time)
                        else state.estimatedArrivalTime
                    )
                }
            }

            Text(
                stringResource(R.string.create_ride_recurrence),
                style = MaterialTheme.typography.labelLarge
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Recurrence.entries.forEach { recurrence ->
                    FilterChip(
                        selected = state.recurrence == recurrence,
                        onClick = { viewModel.setRecurrence(recurrence) },
                        label = { Text(recurrence.label) }
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // ========== SECÇÃO 3: VEÍCULO ==========
            SectionHeader(
                title = stringResource(R.string.create_ride_section_vehicle),
                icon = Icons.Default.DirectionsCar
            )

            OutlinedTextField(
                value = state.vehiclePlate,
                onValueChange = { viewModel.setVehiclePlate(it.uppercase()) },
                label = { Text(stringResource(R.string.create_ride_plate)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = stringResource(R.string.create_ride_vehicle_photos),
                style = MaterialTheme.typography.labelLarge
            )
            PhotoRow(
                photos = state.vehiclePhotosBase64,
                onAddPhoto = { vehiclePL.launch("image/*") },
                onRemovePhoto = { viewModel.removeVehiclePhoto(it) },
                maxPhotos = 5
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // ========== SECÇÃO 4: CONDIÇÕES ==========
            SectionHeader(
                title = stringResource(R.string.create_ride_section_conditions),
                icon = Icons.Default.Euro
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.cost,
                    onValueChange = { viewModel.setCost(it) },
                    label = { Text(stringResource(R.string.create_ride_cost)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.capacity,
                    onValueChange = { viewModel.setCapacity(it) },
                    label = { Text(stringResource(R.string.create_ride_capacity)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = stringResource(
                    R.string.create_ride_cancellation,
                    state.cancellationDeadlineHours.toInt()
                ),
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = state.cancellationDeadlineHours,
                onValueChange = { viewModel.setCancellationDeadline(it) },
                valueRange = 0f..72f,
                steps = 71
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // ========== SECÇÃO 5: EXTRAS ==========
            SectionHeader(
                title = stringResource(R.string.create_ride_section_notes),
                icon = Icons.Default.Notes
            )

            OutlinedTextField(
                value = state.notes,
                onValueChange = { viewModel.setNotes(it) },
                label = { Text(stringResource(R.string.create_ride_notes_hint)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { viewModel.createRide() },
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(stringResource(R.string.create_ride_button))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ===== COMPOSABLES PRIVADOS =====

@Composable
private fun SectionHeader(title: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun LocationField(
    label: String,
    address: String,
    isFavorite: Boolean = false,
    showFavorite: Boolean = false,
    onFavoriteToggle: (Boolean) -> Unit = {},
    onPickLocation: () -> Unit,
    photo: String?,
    onAddPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    isWifi: Boolean = true,
    onAddressChange: (String) -> Unit = {}
) {
    Column {
        if (isWifi) {
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPickLocation() }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (address.isBlank())
                                stringResource(R.string.create_ride_pick_location)
                            else address,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (address.isBlank())
                                MaterialTheme.colorScheme.onSurfaceVariant
                            else
                                MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (showFavorite) {
                        IconToggleButton(
                            checked = isFavorite,
                            onCheckedChange = onFavoriteToggle
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = stringResource(R.string.create_ride_favorite),
                                tint = if (isFavorite)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = address,
                onValueChange = onAddressChange,
                label = { Text("$label (ex: Rua x, Cidade)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (photo != null) {
            Box {
                val bitmap = remember(photo) {
                    val bytes = Base64.decode(photo, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }
                bitmap?.let {
                    Image(
                        bitmap = it,
                        contentDescription = null,
                        modifier = Modifier
                            .height(120.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                IconButton(
                    onClick = onRemovePhoto,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.create_ride_remove_photo),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        } else {
            OutlinedButton(
                onClick = onAddPhoto,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.AddPhotoAlternate,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 4.dp)
                )
                Text(stringResource(R.string.create_ride_add_location_photo))
            }
        }
    }
}

@Composable
private fun PhotoRow(
    photos: List<String>,
    onAddPhoto: () -> Unit,
    onRemovePhoto: (Int) -> Unit,
    maxPhotos: Int = 5
) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .height(100.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        photos.forEachIndexed { index, photoBase64 ->
            Box {
                val bitmap = remember(photoBase64) {
                    val bytes = Base64.decode(photoBase64, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }
                bitmap?.let {
                    Image(
                        bitmap = it,
                        contentDescription = null,
                        modifier = Modifier
                            .size(100.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                IconButton(
                    onClick = { onRemovePhoto(index) },
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.create_ride_remove_photo),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        if (photos.size < maxPhotos) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    .clickable { onAddPhoto() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AddPhotoAlternate,
                    contentDescription = stringResource(R.string.create_ride_add_vehicle_photo)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerAlertDialog(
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
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.create_ride_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.create_ride_cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocationPickerDialog(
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
            if (initialLat != 0.0 && initialLng != 0.0) LatLng(initialLat, initialLng)
            else null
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
            } catch (e: Exception) {
                selectedAddress = "${String.format("%.5f", pos.latitude)}, ${String.format("%.5f", pos.longitude)}"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.9f),
            shape = RoundedCornerShape(16.dp)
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
                                    } catch (e: Exception) {
                                        android.util.Log.e("LocationPicker", "Geocoding error: ${e.message}")
                                    }
                                }
                            }) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = stringResource(R.string.create_ride_search)
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )

                    if (favoriteLocations.isNotEmpty()) {
                        IconButton(onClick = { showFavorites = !showFavorites }) {
                            Icon(
                                imageVector = if (showFavorites) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = stringResource(R.string.create_ride_favorites_button),
                                tint = if (showFavorites)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (showFavorites && favoriteLocations.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.create_ride_favorites_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                            LazyColumn(modifier = Modifier.heightIn(max = 160.dp)) {
                                items(favoriteLocations) { fav ->
                                    ListItem(
                                        headlineContent = {
                                            Text(
                                                text = fav.address,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 2
                                            )
                                        },
                                        leadingContent = {
                                            Icon(
                                                imageVector = Icons.Default.LocationOn,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        modifier = Modifier.clickable {
                                            val pos = LatLng(fav.lat, fav.lng)
                                            markerPosition = pos
                                            selectedAddress = fav.address
                                            showFavorites = false
                                            scope.launch {
                                                cameraPositionState.animate(
                                                    CameraUpdateFactory.newLatLngZoom(pos, 15f)
                                                )
                                            }
                                        }
                                    )
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                GoogleMap(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    cameraPositionState = cameraPositionState,
                    onMapClick = { latLng -> markerPosition = latLng }
                ) {
                    markerPosition?.let { pos ->
                        Marker(
                            state = MarkerState(position = pos),
                            title = selectedAddress
                        )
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.create_ride_cancel))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            markerPosition?.let { pos ->
                                onLocationSelected(pos.latitude, pos.longitude, selectedAddress)
                            }
                        },
                        enabled = markerPosition != null
                    ) {
                        Text(stringResource(R.string.create_ride_confirm))
                    }
                }
            }
        }
    }
}