package com.example.budget.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalGroceryStore
import androidx.compose.material.icons.outlined.LocalParking
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Redeem
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.ui.graphics.vector.ImageVector

/** Maps a stored category icon key to its outline vector icon. */
fun categoryIcon(iconKey: String): ImageVector = when (iconKey) {
    "food" -> Icons.Outlined.Restaurant
    "coffee" -> Icons.Outlined.LocalCafe
    "groceries" -> Icons.Outlined.LocalGroceryStore
    "gas" -> Icons.Outlined.LocalGasStation
    "transport" -> Icons.Outlined.DirectionsBus
    "car" -> Icons.Outlined.DirectionsCar
    "parking" -> Icons.Outlined.LocalParking
    "travel" -> Icons.Outlined.Flight
    "home" -> Icons.Outlined.Home
    "shopping" -> Icons.Outlined.ShoppingBag
    "phone" -> Icons.Outlined.PhoneAndroid
    "bills" -> Icons.Outlined.ReceiptLong
    "utilities" -> Icons.Outlined.Bolt
    "water" -> Icons.Outlined.WaterDrop
    "wifi" -> Icons.Outlined.Wifi
    "subscriptions" -> Icons.Outlined.Subscriptions
    "entertainment" -> Icons.Outlined.Movie
    "music" -> Icons.Outlined.MusicNote
    "games" -> Icons.Outlined.SportsEsports
    "education" -> Icons.Outlined.School
    "books" -> Icons.Outlined.MenuBook
    "health" -> Icons.Outlined.MedicalServices
    "beauty" -> Icons.Outlined.Spa
    "sports" -> Icons.Outlined.SportsSoccer
    "fitness" -> Icons.Outlined.FitnessCenter
    "social" -> Icons.Outlined.Groups
    "pets" -> Icons.Outlined.Pets
    "family" -> Icons.Outlined.FamilyRestroom
    "child" -> Icons.Outlined.ChildCare
    "gifts" -> Icons.Outlined.Redeem
    "celebrate" -> Icons.Outlined.Celebration
    "favorite" -> Icons.Outlined.FavoriteBorder
    "savings" -> Icons.Outlined.Savings
    "card" -> Icons.Outlined.CreditCard
    "wallet" -> Icons.Outlined.AccountBalanceWallet
    "business" -> Icons.Outlined.BusinessCenter
    "work" -> Icons.Outlined.WorkOutline
    "tools" -> Icons.Outlined.Build
    "photo" -> Icons.Outlined.PhotoCamera
    "other", "other_income" -> Icons.Outlined.Category
    "part_time" -> Icons.Outlined.WorkOutline
    "allowance" -> Icons.Outlined.CardGiftcard
    "salary" -> Icons.Outlined.Payments
    else -> Icons.Outlined.Category
}
