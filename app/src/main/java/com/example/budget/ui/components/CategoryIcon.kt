package com.example.budget.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.ui.graphics.vector.ImageVector

/** Maps a stored category icon key to its outline vector icon. */
fun categoryIcon(iconKey: String): ImageVector = when (iconKey) {
    "food" -> Icons.Outlined.Restaurant
    "gas" -> Icons.Outlined.LocalGasStation
    "transport" -> Icons.Outlined.DirectionsBus
    "shopping" -> Icons.Outlined.ShoppingBag
    "phone" -> Icons.Outlined.PhoneAndroid
    "bills" -> Icons.Outlined.ReceiptLong
    "entertainment" -> Icons.Outlined.Movie
    "education" -> Icons.Outlined.School
    "health" -> Icons.Outlined.MedicalServices
    "beauty" -> Icons.Outlined.Spa
    "sports" -> Icons.Outlined.SportsSoccer
    "social" -> Icons.Outlined.Groups
    "tools" -> Icons.Outlined.Build
    "other", "other_income" -> Icons.Outlined.Category
    "part_time" -> Icons.Outlined.WorkOutline
    "allowance" -> Icons.Outlined.CardGiftcard
    "salary" -> Icons.Outlined.Payments
    else -> Icons.Outlined.Category
}
