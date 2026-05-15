package com.example.project.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.project.data.model.UserSearchResult
import com.example.project.ui.viewmodel.UsersViewModel
import com.example.project.ui.components.UserCard
import com.example.project.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsersScreen(
    currentUserId: String?,
    onBackClick: () -> Unit,
    onUserClick: (userId: String, isOwnProfile: Boolean) -> Unit,
    usersViewModel: UsersViewModel = viewModel()
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    val users by usersViewModel.users.collectAsState()
    val isLoading by usersViewModel.isLoading.collectAsState()
    val hasMore by usersViewModel.hasMore.collectAsState()
    val error by usersViewModel.error.collectAsState()

    var hasSearched by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    // deteta quando o utilizador chegou ao fim da lista
    val shouldLoadMore = remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            lastVisible >= total - 3 // carrega quando faltam 3 items para o fim
        }
    }

    LaunchedEffect(shouldLoadMore.value) {
        if (shouldLoadMore.value && !isLoading && hasMore && users.isNotEmpty()) {
            usersViewModel.loadNextPage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.users_screen_users)) },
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
                .padding(horizontal = 16.dp)
                .fillMaxSize()
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Barra de pesquisa
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    if (it.isBlank()) hasSearched = false
                },
                label = { Text(stringResource(R.string.users_screen_search)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    IconButton(onClick = {
                        if (query.isNotBlank()) {
                            usersViewModel.newSearch(query)
                            hasSearched = true
                        }
                    }) {
                        Icon(Icons.Default.Search, contentDescription = "Pesquisar")
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = 8.dp))
            }

            if (users.isEmpty() && !isLoading) {
                Box(modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center) {
                    Text(
                        if (!hasSearched)
                            stringResource(R.string.users_screen_search1)

                        else
                            stringResource(R.string.users_screen_none),


                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(users, key = { it.id ?: it.username }) { user ->
                        UserCard(
                            user = user,
                            onClick = {
                                val isOwn = user.id == currentUserId
                                onUserClick(user.id ?: "", isOwn)
                            },
                            context = context
                        )
                    }

                    // indicador de loading no fim da lista
                    if (isLoading) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            }
                        }
                    }

                    // mensagem quando não há mais resultados
                    if (!hasMore && users.isNotEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(stringResource(R.string.users_screen_none1),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}