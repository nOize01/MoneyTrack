package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.ChartPalette

enum class TransactionType(val label: String) {
    EXPENSE("Pengeluaran"),
    INCOME("Pemasukan"),
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    TRANSFER("Transfer"),
}

enum class TransactionCategory(
    val label: String,
    val type: TransactionType,
    val icon: ImageVector,
    val color: Color,
) {
    // Expense categories
    MAKANAN("Makanan & Minuman", TransactionType.EXPENSE, Icons.Rounded.Restaurant, ChartPalette[0]),
    TRANSPORTASI("Transportasi", TransactionType.EXPENSE, Icons.Rounded.DirectionsCar, ChartPalette[1]),
    BELANJA("Belanja", TransactionType.EXPENSE, Icons.Rounded.ShoppingBag, ChartPalette[2]),
    TAGIHAN("Tagihan & Utilitas", TransactionType.EXPENSE, Icons.AutoMirrored.Rounded.ReceiptLong, ChartPalette[3]),
    HIBURAN("Hiburan", TransactionType.EXPENSE, Icons.Rounded.Movie, ChartPalette[4]),
    KESEHATAN("Kesehatan", TransactionType.EXPENSE, Icons.Rounded.MedicalServices, ChartPalette[5]),
    PENDIDIKAN("Pendidikan", TransactionType.EXPENSE, Icons.Rounded.School, ChartPalette[6]),
    LAINNYA_KELUAR("Lainnya", TransactionType.EXPENSE, Icons.Rounded.Category, ChartPalette[7]),

    // Income categories
    GAJI("Gaji", TransactionType.INCOME, Icons.Rounded.Payments, ChartPalette[6]),
    BONUS("Bonus & Hadiah", TransactionType.INCOME, Icons.Rounded.CardGiftcard, ChartPalette[2]),
    USAHA("Penjualan & Usaha", TransactionType.INCOME, Icons.Rounded.Storefront, ChartPalette[0]),
    INVESTASI("Investasi", TransactionType.INCOME, Icons.AutoMirrored.Rounded.TrendingUp, ChartPalette[4]),
    LAINNYA_MASUK("Lainnya", TransactionType.INCOME, Icons.Rounded.AccountBalanceWallet, ChartPalette[1]);

    companion object {
        fun forType(type: TransactionType): List<TransactionCategory> =
            entries.filter { it.type == type }
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("Ikuti Sistem"),
    LIGHT("Mode Terang"),
    DARK("Mode Gelap"),
}

enum class PaymentPreference(val label: String) {
    AUTO("Otomatis (Pintar)"),
    CASH("Selalu Cash"),
    TRANSFER("Selalu Transfer"),
}
