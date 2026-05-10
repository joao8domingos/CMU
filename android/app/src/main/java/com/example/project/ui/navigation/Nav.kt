package com.example.project.ui.navigation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api // Necessário para TopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.ui.theme.ProjectTheme

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.graphics.Color

import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.foundation.clickable

import androidx.compose.material3.Switch
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment

import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf

import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.example.project.ui.screens.AddVehicle

import com.example.project.ui.screens.LoginScreen
import com.example.project.ui.screens.RegisterScreen
import com.example.project.ui.screens.MainScreen
import com.example.project.ui.screens.ProfileScreen
import com.example.project.ui.viewmodel.AuthViewModel
import com.example.project.ui.screens.SettingsScreen
import com.example.project.ui.screens.CreateRideScreen
import com.example.project.ui.screens.MyRidesScreen
import com.example.project.ui.viewmodel.ProfileViewModel
import com.example.project.ui.screens.UsersScreen
import com.example.project.ui.viewmodel.UsersViewModel

import com.example.project.ui.screens.SearchRideScreen
import com.example.project.ui.screens.RideDetailScreen
import com.example.project.ui.screens.RideDetailScreen
import com.example.project.ui.viewmodel.MyRidesViewModel
import com.example.project.ui.screens.CreateRideRequestScreen
import com.example.project.ui.viewmodel.CreateRideRequestViewModel

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Main : Screen("main")
    object Register : Screen("register")

    object Account : Screen("account")

    object Settings : Screen("settings")

    object CreateRide : Screen("create_ride")

    object SearchRide : Screen("search_ride")

    object SeeRide : Screen("see_ride")

    object Users : Screen("users")

    object AddVehicle : Screen("add/vehicle")

    object Profile : Screen("profile/{userId}/{isOwn}") {
        fun createRoute(userId: String, isOwn: Boolean) = "profile/$userId/$isOwn"
    }

    object RideDetail : Screen("ride_detail/{rideId}") {
        fun createRoute(rideId: String) = "ride_detail/$rideId"
    }

    object CreateRideRequest : Screen("create_ride_request")
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel()
    val profileViewModel: ProfileViewModel = viewModel()
    val usersViewModel: UsersViewModel = viewModel()
    val myRidesViewModel: MyRidesViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = Screen.Login.route
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                viewModel = authViewModel,
                onLoginSuccess = {
                    navController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onRegisterClick = {
                    navController.navigate(Screen.Register.route)
                }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                viewModel = authViewModel,
                onCreateSuccess = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Register.route) { inclusive = true }
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.Main.route) {
             MainScreen(
                 onAccountClick = {
                    navController.navigate(Screen.Account.route)
                 },
                 onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                 },

                 onOfferRideClick = {
                    navController.navigate(Screen.CreateRide.route)
                 },

                onSearchRideClick = {
                    navController.navigate(Screen.SearchRide.route)
                },

                onMyRidesClick = {
                    navController.navigate(Screen.SeeRide.route)
                },

                onCreateRideRequestClick = {
                    navController.navigate(Screen.CreateRideRequest.route)
                },

                onUsersClick = {
                    navController.navigate(Screen.Users.route)
                }



             )
        }


        composable(Screen.Settings.route) {
            SettingsScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.CreateRide.route) {
            CreateRideScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.CreateRideRequest.route) {
            CreateRideRequestScreen(
                onBackClick = { navController.popBackStack() }
            )
        }


        composable(Screen.SearchRide.route) {
            SearchRideScreen(
                onBackClick = { navController.popBackStack() },
                onRideClick = { rideId -> navController.navigate(Screen.RideDetail.createRoute(rideId)) }
            )
        }

        composable(Screen.Account.route) {
            ProfileScreen(
                userId = authViewModel.currentUserId ?: "",
                isOwnProfile = true,
                currentUserId = authViewModel.currentUserId,

                onBackClick = {
                    navController.popBackStack()
                },

                onLogOutClick = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Main.route) { inclusive = true }
                    }
                },

                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                },

                onAddVehicleClick = {
                    navController.navigate(Screen.AddVehicle.route)
                },

                profileViewModel = profileViewModel
            )
        }

        composable(Screen.AddVehicle.route) {
            AddVehicle(
                userId = authViewModel.currentUserId ?: "",
                viewModel = profileViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.RideDetail.route,
            arguments = listOf(navArgument("rideId") { type = NavType.StringType })
        ) { backStackEntry ->
            val rideId = backStackEntry.arguments?.getString("rideId") ?: ""
            RideDetailScreen(
                rideId = rideId,
                onBackClick = { navController.popBackStack() },
                onDriverClick = { userId ->
                    navController.navigate(Screen.Profile.createRoute(userId, false))
                }
            )
        }

        composable(Screen.Users.route) {
            UsersScreen(
                currentUserId = authViewModel.currentUserId,
                onBackClick = { navController.popBackStack() },
                onUserClick = { userId, isOwn ->
                    navController.navigate("profile/$userId/$isOwn")
                },
                usersViewModel = usersViewModel
            )
        }

        composable(
            route = Screen.Profile.route,
            arguments = listOf(
                navArgument("userId") { type = NavType.StringType },
                navArgument("isOwn") { type = NavType.BoolType }
            )
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getString("userId") ?: ""
            val isOwn = backStackEntry.arguments?.getBoolean("isOwn") ?: false

            ProfileScreen(
                userId = userId,
                isOwnProfile = isOwn,
                currentUserId = authViewModel.currentUserId,
                onBackClick = { navController.popBackStack() },
                onLogOutClick = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Main.route) { inclusive = true }
                    }
                },
                onSettingsClick = { navController.navigate(Screen.Settings.route) },
                onAddVehicleClick = { navController.navigate(Screen.AddVehicle.route) },
                profileViewModel = profileViewModel
            )
        }

        composable(Screen.SeeRide.route) {
            MyRidesScreen(
                userId = authViewModel.currentUserId ?: "",
                onBackClick = { navController.popBackStack() },
                myRidesViewModel = myRidesViewModel
            )

        }
    }
}