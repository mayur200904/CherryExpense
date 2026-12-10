package com.cherryexpense.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.cherryexpense.app.data.AccountType

data class CategoryVisual(
    val icon: ImageVector,
    val tintLight: Color,
    val tintDark: Color,
    val bgLight: Color,
    val bgDark: Color
)

object CategoryVisuals {
    fun forCategory(category: String): CategoryVisual = when (category.lowercase()) {
        "sip" -> CategoryVisual(
            icon = Icons.Outlined.TrendingUp,
            tintLight = Color(0xFF4F46E5),
            tintDark = Color(0xFF818CF8),
            bgLight = Color(0xFFEEF2FF),
            bgDark = Color(0xFF1B1E3C)
        )
        "gold" -> CategoryVisual(
            icon = Icons.Outlined.Diamond,
            tintLight = Color(0xFFB45309),
            tintDark = Color(0xFFFBBF24),
            bgLight = Color(0xFFFFFBEB),
            bgDark = Color(0xFF2D210B)
        )
        "mutual funds" -> CategoryVisual(
            icon = Icons.Outlined.ShowChart,
            tintLight = Color(0xFF0369A1),
            tintDark = Color(0xFF38BDF8),
            bgLight = Color(0xFFF0F9FF),
            bgDark = Color(0xFF0E2436)
        )
        "fd / rd" -> CategoryVisual(
            icon = Icons.Outlined.AccountBalance,
            tintLight = Color(0xFF0F766E),
            tintDark = Color(0xFF2DD4BF),
            bgLight = Color(0xFFF0FDFA),
            bgDark = Color(0xFF0E2929)
        )
        "ppf / epf" -> CategoryVisual(
            icon = Icons.Outlined.VerifiedUser,
            tintLight = Color(0xFF15803D),
            tintDark = Color(0xFF4ADE80),
            bgLight = Color(0xFFF0FDF4),
            bgDark = Color(0xFF0F291A)
        )
        "stocks" -> CategoryVisual(
            icon = Icons.Outlined.ShowChart,
            tintLight = Color(0xFF7C3AED),
            tintDark = Color(0xFFA78BFA),
            bgLight = Color(0xFFF5F3FF),
            bgDark = Color(0xFF23163B)
        )
        "emergency fund" -> CategoryVisual(
            icon = Icons.Outlined.HealthAndSafety,
            tintLight = Color(0xFF047857),
            tintDark = Color(0xFF34D399),
            bgLight = Color(0xFFECFDF5),
            bgDark = Color(0xFF0D2A21)
        )
        "food" -> CategoryVisual(
            icon = Icons.Outlined.Restaurant,
            tintLight = Color(0xFFC2410C),
            tintDark = Color(0xFFFB923C),
            bgLight = Color(0xFFFFF7ED),
            bgDark = Color(0xFF2E1A0F)
        )
        "groceries" -> CategoryVisual(
            icon = Icons.Outlined.LocalGroceryStore,
            tintLight = Color(0xFF15803D),
            tintDark = Color(0xFF4ADE80),
            bgLight = Color(0xFFF0FDF4),
            bgDark = Color(0xFF0F291A)
        )
        "transport" -> CategoryVisual(
            icon = Icons.Outlined.DirectionsCar,
            tintLight = Color(0xFF1D4ED8),
            tintDark = Color(0xFF60A5FA),
            bgLight = Color(0xFFEFF6FF),
            bgDark = Color(0xFF11203B)
        )
        "bills" -> CategoryVisual(
            icon = Icons.Outlined.Receipt,
            tintLight = Color(0xFFB45309),
            tintDark = Color(0xFFFBBF24),
            bgLight = Color(0xFFFFFBEB),
            bgDark = Color(0xFF2D210B)
        )
        "shopping" -> CategoryVisual(
            icon = Icons.Outlined.ShoppingBag,
            tintLight = Color(0xFFBE123C),
            tintDark = Color(0xFFFB7185),
            bgLight = Color(0xFFFFF1F2),
            bgDark = Color(0xFF33111E)
        )
        "health" -> CategoryVisual(
            icon = Icons.Outlined.MedicalServices,
            tintLight = Color(0xFF0F766E),
            tintDark = Color(0xFF2DD4BF),
            bgLight = Color(0xFFF0FDFA),
            bgDark = Color(0xFF0E2929)
        )
        "rent" -> CategoryVisual(
            icon = Icons.Outlined.Home,
            tintLight = Color(0xFF4338CA),
            tintDark = Color(0xFF818CF8),
            bgLight = Color(0xFFEEF2FF),
            bgDark = Color(0xFF191B3A)
        )
        "entertainment" -> CategoryVisual(
            icon = Icons.Outlined.Movie,
            tintLight = Color(0xFF9333EA),
            tintDark = Color(0xFFC084FC),
            bgLight = Color(0xFFFAF5FF),
            bgDark = Color(0xFF29143A)
        )
        "subscriptions" -> CategoryVisual(
            icon = Icons.Outlined.Autorenew,
            tintLight = Color(0xFF0369A1),
            tintDark = Color(0xFF38BDF8),
            bgLight = Color(0xFFF0F9FF),
            bgDark = Color(0xFF0E2436)
        )
        "salary" -> CategoryVisual(
            icon = Icons.Outlined.Payments,
            tintLight = Color(0xFF047857),
            tintDark = Color(0xFF34D399),
            bgLight = Color(0xFFECFDF5),
            bgDark = Color(0xFF0D2A21)
        )
        "freelance" -> CategoryVisual(
            icon = Icons.Outlined.WorkOutline,
            tintLight = Color(0xFF0F766E),
            tintDark = Color(0xFF2DD4BF),
            bgLight = Color(0xFFF0FDFA),
            bgDark = Color(0xFF0E2929)
        )
        "interest" -> CategoryVisual(
            icon = Icons.Outlined.Savings,
            tintLight = Color(0xFF15803D),
            tintDark = Color(0xFF4ADE80),
            bgLight = Color(0xFFF0FDF4),
            bgDark = Color(0xFF0F291A)
        )
        "gift" -> CategoryVisual(
            icon = Icons.Outlined.CardGiftcard,
            tintLight = Color(0xFFBE123C),
            tintDark = Color(0xFFFB7185),
            bgLight = Color(0xFFFFF1F2),
            bgDark = Color(0xFF33111E)
        )
        "transfer" -> CategoryVisual(
            icon = Icons.Outlined.SwapHoriz,
            tintLight = Color(0xFF0F766E),
            tintDark = Color(0xFF2DD4BF),
            bgLight = Color(0xFFF0FDFA),
            bgDark = Color(0xFF0E2929)
        )
        else -> CategoryVisual(
            icon = Icons.Outlined.Category,
            tintLight = Color(0xFF475569),
            tintDark = Color(0xFF94A3B8),
            bgLight = Color(0xFFF1F5F9),
            bgDark = Color(0xFF1E2634)
        )
    }

    fun forAccountType(type: AccountType): ImageVector = when (type) {
        AccountType.UPI -> Icons.Outlined.QrCode2
        AccountType.BANK -> Icons.Outlined.AccountBalance
        AccountType.CASH -> Icons.Outlined.AccountBalanceWallet
        AccountType.CARD -> Icons.Outlined.CreditCard
    }
}
