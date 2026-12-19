package com.example.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class IconChoice(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object CategoryIcons {

    val allChoices: List<IconChoice> = listOf(
        IconChoice("food", "Food", Icons.Rounded.Restaurant),
        IconChoice("transport", "Transport", Icons.Rounded.DirectionsCar),
        IconChoice("groceries", "Groceries", Icons.Rounded.LocalGroceryStore),
        IconChoice("bills", "Bills", Icons.Rounded.ReceiptLong),
        IconChoice("shopping", "Shopping", Icons.Rounded.ShoppingBag),
        IconChoice("health", "Health", Icons.Rounded.Favorite),
        IconChoice("entertainment", "Fun", Icons.Rounded.Movie),
        IconChoice("coffee", "Coffee", Icons.Rounded.LocalCafe),
        IconChoice("home", "Home", Icons.Rounded.Home),
        IconChoice("education", "Study", Icons.Rounded.School),
        IconChoice("travel", "Travel", Icons.Rounded.Flight),
        IconChoice("fitness", "Fitness", Icons.Rounded.FitnessCenter),
        IconChoice("pets", "Pets", Icons.Rounded.Pets),
        IconChoice("tech", "Tech", Icons.Rounded.Smartphone),
        IconChoice("gift", "Gift", Icons.Rounded.CardGiftcard),
        IconChoice("salary", "Salary", Icons.Rounded.Payments),
        IconChoice("freelance", "Work", Icons.Rounded.LaptopMac),
        IconChoice("cash", "Cash", Icons.Rounded.AccountBalanceWallet),
        IconChoice("bank", "Bank", Icons.Rounded.CreditCard),
        IconChoice("savings", "Savings", Icons.Rounded.Savings),
        IconChoice("vault", "Account", Icons.Rounded.AccountBalance),
        IconChoice("other", "Other", Icons.Rounded.Category)
    )

    val accountChoices: List<IconChoice> = listOf(
        IconChoice("cash", "Cash", Icons.Rounded.AccountBalanceWallet),
        IconChoice("bank", "Card", Icons.Rounded.CreditCard),
        IconChoice("savings", "Savings", Icons.Rounded.Savings),
        IconChoice("vault", "Bank", Icons.Rounded.AccountBalance),
        IconChoice("salary", "Wallet", Icons.Rounded.Payments)
    )

    val colorPalette: List<Long> = listOf(
        0xFF0F5C5C,
        0xFF2FA499,
        0xFFE07A5F,
        0xFF3D7A9E,
        0xFF4D9078,
        0xFF5B6C8F,
        0xFFA6638C,
        0xFFD95F76,
        0xFFD49A3A,
        0xFF8C5E3C,
        0xFF1B8A5A,
        0xFF6B7B8C
    )

    fun iconFor(key: String): ImageVector {
        return allChoices.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.Category
    }

    fun emojiFor(key: String): String? = key.takeIf { it.startsWith("emoji:") }
        ?.removePrefix("emoji:")?.takeIf(String::isNotBlank)

    fun colorFor(hex: Long): Color = Color(hex)
}
