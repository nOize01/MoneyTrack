package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class SavingsCategory(
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
) {
    REKENING(
        label = "Rekening",
        subtitle = "Tabungan Bank",
        icon = Icons.Rounded.AccountBalance,
        accentColor = Color(0xFF478EC5),
    ),
    EMONEY(
        label = "Kartu Emoney",
        subtitle = "Kartu Uang Elektronik",
        icon = Icons.Rounded.CreditCard,
        accentColor = Color(0xFF14B8A6),
    ),
    DOMPET_DIGITAL(
        label = "Dompet Digital",
        subtitle = "E-Wallet",
        icon = Icons.Rounded.AccountBalanceWallet,
        accentColor = Color(0xFF7C69EF),
    ),
    TUNAI(
        label = "Tunai",
        subtitle = "Uang Cash",
        icon = Icons.Rounded.Payments,
        accentColor = Color(0xFF9C7B48),
    ),
}

enum class BillKind(
    val label: String,
    val icon: ImageVector,
    val accentColor: Color,
) {
    HUTANG(
        label = "Hutang",
        icon = Icons.Rounded.Handshake,
        accentColor = Color(0xFFD9535E),
    ),
    TAGIHAN_BULANAN(
        label = "Tagihan Bulanan",
        icon = Icons.Rounded.Receipt,
        accentColor = Color(0xFFDF8B26),
    ),
    LANGGANAN(
        label = "Langganan Bulanan",
        icon = Icons.Rounded.Subscriptions,
        accentColor = Color(0xFF66ACE0),
    ),
    PIUTANG(
        label = "Piutang",
        icon = Icons.Rounded.AccountBalanceWallet,
        accentColor = Color(0xFF1E9D6F),
    ),
}
