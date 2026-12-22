package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.BillItemEntity
import com.example.data.local.SavingsAccountEntity
import com.example.data.model.BillKind
import com.example.data.model.SavingsCategory
import com.example.util.Formatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavingsAccountDialog(
    editingAccount: SavingsAccountEntity?,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long?,
        name: String,
        category: SavingsCategory,
        accountNumber: String,
        balance: Long,
        note: String,
    ) -> Unit,
) {
    var name by remember(editingAccount) { mutableStateOf(editingAccount?.name ?: "") }
    var category by remember(editingAccount) {
        mutableStateOf(editingAccount?.category ?: SavingsCategory.REKENING)
    }
    var accountNumber by remember(editingAccount) {
        mutableStateOf(editingAccount?.accountNumber ?: "")
    }
    var balanceText by remember(editingAccount) {
        mutableStateOf(editingAccount?.balance?.toString() ?: "")
    }
    var note by remember(editingAccount) { mutableStateOf(editingAccount?.note ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedBalance = balanceText.filter { it.isDigit() }.toLongOrNull() ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (editingAccount != null) "Edit Simpanan" else "Tambah Simpanan")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Jenis Simpanan",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SavingsCategory.entries.forEach { item ->
                        val selected = category == item
                        FilterChip(
                            selected = selected,
                            onClick = { category = item },
                            label = { Text(item.label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = item.accentColor.copy(alpha = 0.16f),
                                selectedLeadingIconColor = item.accentColor,
                            ),
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = {
                        Text(
                            when (category) {
                                SavingsCategory.REKENING -> "Nama Bank / Rekening"
                                SavingsCategory.EMONEY -> "Nama Kartu Emoney"
                                SavingsCategory.DOMPET_DIGITAL -> "Nama Dompet Digital"
                                SavingsCategory.TUNAI -> "Nama Dompet / Kas Tunai"
                            },
                        )
                    },
                    placeholder = {
                        Text(
                            when (category) {
                                SavingsCategory.REKENING -> "Contoh: BCA Utama, Mandiri"
                                SavingsCategory.EMONEY -> "Contoh: e-Money, Flazz BCA"
                                SavingsCategory.DOMPET_DIGITAL -> "Contoh: GoPay, OVO, DANA"
                                SavingsCategory.TUNAI -> "Contoh: Tunai Dompet, Kas Rumah"
                            },
                        )
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("savings_name_input"),
                )

                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = { accountNumber = it.take(24) },
                    label = {
                        Text(
                            when (category) {
                                SavingsCategory.REKENING -> "No. Rekening (Opsional)"
                                SavingsCategory.EMONEY -> "No. Kartu (Opsional)"
                                SavingsCategory.DOMPET_DIGITAL -> "No. HP / ID (Opsional)"
                                SavingsCategory.TUNAI -> "Lokasi Penyimpanan (Opsional)"
                            },
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { raw ->
                        balanceText = raw.filter { it.isDigit() }.take(12)
                    },
                    label = { Text("Saldo Saat Ini") },
                    prefix = { Text("Rp ") },
                    supportingText = if (parsedBalance > 0L) {
                        { Text(Formatters.formatRupiah(parsedBalance)) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("savings_balance_input"),
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan (Opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isBlank()) {
                        errorMsg = "Nama simpanan wajib diisi."
                    } else {
                        onSave(
                            editingAccount?.id,
                            name,
                            category,
                            accountNumber,
                            parsedBalance,
                            note,
                        )
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("savings_save_button"),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BillItemDialog(
    editingBill: BillItemEntity?,
    defaultKind: BillKind = BillKind.TAGIHAN_BULANAN,
    piutangMode: Boolean = editingBill?.kind == BillKind.PIUTANG,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long?,
        title: String,
        kind: BillKind,
        amount: Long,
        dueDayOfMonth: Int,
        dueDateText: String,
        counterparty: String,
        isPaid: Boolean,
        note: String,
    ) -> Unit,
) {
    val isPiutangFlow = piutangMode || editingBill?.kind == BillKind.PIUTANG
    var title by remember(editingBill) { mutableStateOf(editingBill?.title ?: "") }
    var kind by remember(editingBill, defaultKind, isPiutangFlow) {
        mutableStateOf(
            if (isPiutangFlow) BillKind.PIUTANG
            else (editingBill?.kind?.takeIf { it != BillKind.PIUTANG } ?: defaultKind.takeIf { it != BillKind.PIUTANG } ?: BillKind.TAGIHAN_BULANAN),
        )
    }
    var amountText by remember(editingBill) { mutableStateOf(editingBill?.amount?.toString() ?: "") }
    var dueDayText by remember(editingBill) {
        mutableStateOf((editingBill?.dueDayOfMonth ?: 25).toString())
    }
    var dueDateText by remember(editingBill) { mutableStateOf(editingBill?.dueDateText ?: "") }
    var counterparty by remember(editingBill) { mutableStateOf(editingBill?.counterparty ?: "") }
    var note by remember(editingBill) { mutableStateOf(editingBill?.note ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedAmount = amountText.filter { it.isDigit() }.toLongOrNull() ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    isPiutangFlow && editingBill != null -> "Edit Piutang"
                    isPiutangFlow -> "Tambah Piutang"
                    editingBill != null -> "Edit Tagihan / Hutang"
                    else -> "Tambah Tagihan / Hutang"
                },
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!isPiutangFlow) {
                    Text(
                        text = "Kategori",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BillKind.entries.filter { it != BillKind.PIUTANG }.forEach { item ->
                            val selected = kind == item
                            FilterChip(
                                selected = selected,
                                onClick = { kind = item },
                                label = { Text(item.label) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = item.accentColor.copy(alpha = 0.16f),
                                    selectedLeadingIconColor = item.accentColor,
                                ),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorMsg = null
                    },
                    label = {
                        Text(if (isPiutangFlow) "Keterangan Piutang" else "Nama Tagihan / Hutang")
                    },
                    placeholder = {
                        Text(
                            when (kind) {
                                BillKind.HUTANG -> "Contoh: Cicilan Laptop, Pinjaman"
                                BillKind.TAGIHAN_BULANAN -> "Contoh: Listrik PLN, Air PDAM, Kos"
                                BillKind.LANGGANAN -> "Contoh: Netflix, Spotify, WiFi"
                                BillKind.PIUTANG -> "Contoh: Pinjaman Teman, Talangan Proyek"
                            },
                        )
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bill_title_input"),
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        amountText = raw.filter { it.isDigit() }.take(12)
                        errorMsg = null
                    },
                    label = { Text("Nominal") },
                    prefix = { Text("Rp ") },
                    supportingText = if (parsedAmount > 0L) {
                        { Text(Formatters.formatRupiah(parsedAmount)) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bill_amount_input"),
                )

                OutlinedTextField(
                    value = counterparty,
                    onValueChange = { counterparty = it },
                    label = {
                        Text(
                            when (kind) {
                                BillKind.HUTANG -> "Pemberi Pinjaman / Pihak"
                                BillKind.PIUTANG -> "Nama Peminjam / Pihak"
                                else -> "Penyedia Layanan"
                            },
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (kind == BillKind.HUTANG || kind == BillKind.PIUTANG) {
                    OutlinedTextField(
                        value = dueDateText,
                        onValueChange = { dueDateText = it },
                        label = {
                            Text(
                                if (kind == BillKind.PIUTANG) "Tanggal Janji Kembali (Opsional)"
                                else "Tanggal Jatuh Tempo (Opsional)",
                            )
                        },
                        placeholder = { Text("Contoh: 30 Des 2026") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    OutlinedTextField(
                        value = dueDayText,
                        onValueChange = { raw ->
                            dueDayText = raw.filter { it.isDigit() }.take(2)
                        },
                        label = { Text("Tanggal Tagihan Tiap Bulan (1-31)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan (Opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when {
                        title.isBlank() -> errorMsg = if (isPiutangFlow) {
                            "Keterangan piutang wajib diisi."
                        } else {
                            "Nama tagihan atau hutang wajib diisi."
                        }
                        parsedAmount <= 0L -> errorMsg = "Nominal harus lebih dari 0."
                        else -> {
                            onSave(
                                editingBill?.id,
                                title,
                                kind,
                                parsedAmount,
                                dueDayText.toIntOrNull()?.coerceIn(1, 31) ?: 1,
                                dueDateText,
                                counterparty,
                                editingBill?.isPaid ?: false,
                                note,
                            )
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.testTag("bill_save_button"),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}
