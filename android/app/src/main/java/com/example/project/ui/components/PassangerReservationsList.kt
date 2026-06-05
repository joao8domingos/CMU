package com.example.project.ui.components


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
import com.example.project.ui.components.PassengerReservationCard
import com.example.project.R


@Composable
fun PassengerReservationsList(
    reservations: List<ReservationResponse>,
    isLoading: Boolean,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    rideInfoMap: Map<String, RideResponse> = emptyMap(),
    onCancel: (rideId: String, reservationId: String, weatherCondition: String) -> Unit
) {

    val listState = rememberLazyListState()

    val shouldLoadMore = remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            lastVisible >= total - 3
        }
    }

    LaunchedEffect(shouldLoadMore.value) {
        if (shouldLoadMore.value && !isLoading && hasMore) onLoadMore()
    }

    if (reservations.isEmpty() && !isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.pass_res_no),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(reservations, key = { it.id }) { reservation ->
            PassengerReservationCard(
                reservation = reservation,
                rideInfo = rideInfoMap[reservation.rideId],
                onCancel = { onCancel(reservation.rideId, reservation.id, reservation.weatherCondition) }
                )
        }

        if (isLoading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp),
                    contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            }
        }

        if (!hasMore && reservations.isNotEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(8.dp),
                    contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(R.string.pass_res_no_more),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

}