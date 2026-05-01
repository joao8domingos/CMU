package com.example.project.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.CheckboxDefaults.colors
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.example.project.ui.viewmodel.ProfileViewModel
import com.example.project.data.model.UserProfileResponse
import android.content.Context


@Composable
fun ProfileContent(
    profile: UserProfileResponse,
    isOwnProfile: Boolean,
    currentUserId: String?,
    context: Context,
    paddingValues: PaddingValues,
    viewModel: ProfileViewModel
) {

}