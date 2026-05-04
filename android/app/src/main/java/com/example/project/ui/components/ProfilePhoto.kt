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
import androidx.compose.ui.draw.clip
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.asImageBitmap


@Composable
fun ProfilePhotoComposable(
    photoBase64: String?,
    isWifi: Boolean,
    onClick: () -> Unit
) {
    var loadPhoto by remember { mutableStateOf(isWifi) }

    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable { loadPhoto = true; onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (photoBase64 != null && loadPhoto) {
            val bitmap = remember(photoBase64) {
                val bytes = Base64.decode(photoBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size).asImageBitmap()
            }
            Image(bitmap = bitmap, contentDescription = null,
                modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Default.Person, contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer)
            if (photoBase64 != null && !loadPhoto) {
                Text("📷", modifier = Modifier.align(Alignment.BottomEnd))
            }
        }
    }
}