package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.SavingsAccountEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentPreference
import com.example.data.model.SavingsCategory
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.domain.AutoCategorizer
import com.example.domain.BalanceCalculator
import com.example.ui.theme.CashAmber
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.MoneyTrackBlue
import com.example.ui.theme.TransferBlue
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionModalSheet(
    editingTransaction: TransactionEntity?,
    savingsAccounts: List<SavingsAccountEntity>,
    paymentPreference: PaymentPreference,
    preselectedAccountId: Long? = null,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long?,
        title: String,
        amount: Long,
        type: TransactionType,
        category: TransactionCategory,
        paymentMethod: PaymentMethod,
        timestamp: Long,
        note: String,
        isAutoCategorized: Boolean,
        savingsAccountId: Long?,
    ) -> Unit,
    onDelete: ((TransactionEntity) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.type ?: TransactionType.EXPENSE)
    }
    var amountText by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.amount?.toString() ?: "")
    }
    var titleText by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.title ?: "")
    }
    var noteText by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.note ?: "")
    }
    var selectedCategory by remember(editingTransaction) {
        mutableStateOf(
            editingTransaction?.category ?: TransactionCategory.forType(TransactionType.EXPENSE).first(),
        )
    }
    val preselectedAccount = remember(preselectedAccountId, savingsAccounts) {
        preselectedAccountId?.let { id -> savingsAccounts.firstOrNull { it.id == id } }
    }
    var selectedPayment by remember(editingTransaction, preselectedAccount) {
        mutableStateOf(
            when {
                editingTransaction != null -> editingTransaction.paymentMethod
                preselectedAccount != null -> if (preselectedAccount.category == SavingsCategory.TUNAI) {
                    PaymentMethod.CASH
                } else {
                    PaymentMethod.TRANSFER
                }
                paymentPreference == PaymentPreference.TRANSFER -> PaymentMethod.TRANSFER
                else -> PaymentMethod.CASH
            },
        )
    }
    var selectedTimestamp by remember(editingTransaction) {
        mutableLongStateOf(editingTransaction?.timestamp ?: System.currentTimeMillis())
    }

    var manualCategoryOverride by remember(editingTransaction) {
        mutableStateOf(editingTransaction != null)
    }
    var manualPaymentOverride by remember(editingTransaction, preselectedAccount) {
        mutableStateOf(editingTransaction != null || preselectedAccount != null)
    }
    var manualAccountOverride by remember(editingTransaction, preselectedAccount) {
        mutableStateOf(editingTransaction != null || preselectedAccount != null)
    }

    fun firstMatchingAccount(method: PaymentMethod): SavingsAccountEntity? {
        return savingsAccounts.firstOrNull { acc ->
            if (method == PaymentMethod.CASH) acc.category == SavingsCategory.TUNAI
            else acc.category != SavingsCategory.TUNAI
        }
    }

    var selectedAccountId by remember(editingTransaction, preselectedAccount, savingsAccounts) {
        mutableStateOf(
            when {
                editingTransaction != null -> editingTransaction.savingsAccountId?.takeIf { id ->
                    savingsAccounts.any { it.id == id }
                }
                preselectedAccount != null -> preselectedAccount.id
                else -> firstMatchingAccount(selectedPayment)?.id
            },
        )
    }

    var isAutoBadgeVisible by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.isAutoCategorized ?: true)
    }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedAmount = amountText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val selectedAccount = savingsAccounts.firstOrNull { it.id == selectedAccountId }

    fun syncDefaultAccountFor(method: PaymentMethod) {
        if (!manualAccountOverride) {
            selectedAccountId = firstMatchingAccount(method)?.id
        }
    }

    fun runAutoDetection(
        text: String,
        type: TransactionType,
        amount: Long,
    ) {
        val result = AutoCategorizer.analyze(
            text = text,
            currentType = type,
            amount = amount,
            paymentPreference = paymentPreference,
        )
        if (!manualCategoryOverride) {
            selectedCategory = result.suggestedCategory
            isAutoBadgeVisible = true
        }
        if (!manualPaymentOverride) {
            selectedPayment = result.suggestedPaymentMethod
            syncDefaultAccountFor(result.suggestedPaymentMethod)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (editingTransaction != null) "Edit Transaksi" else "Catat Transaksi",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Kategori & metode bayar otomatis terdeteksi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup",
                    )
                }
            }

            // Type Segmented Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TransactionType.entries.forEach { type ->
                    val isSelected = selectedType == type
                    val bgColor by animateColorAsState(
                        targetValue = when {
                            isSelected && type == TransactionType.EXPENSE -> ExpenseCoral
                            isSelected && type == TransactionType.INCOME -> IncomeEmerald
                            else -> Color.Transparent
                        },
                        label = "type_bg_${type.name}",
                    )
                    val txtColor by animateColorAsState(
                        targetValue = if (isSelected) Color.White
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "type_txt_${type.name}",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bgColor)
                            .clickable {
                                selectedType = type
                                if (selectedCategory.type != type) {
                                    manualCategoryOverride = false
                                }
                                runAutoDetection(titleText, type, parsedAmount)
                            }
                            .testTag("type_${type.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = type.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = txtColor,
                        )
                    }
                }
            }

            // Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(12)
                    amountText = digits
                    runAutoDetection(titleText, selectedType, digits.toLongOrNull() ?: 0L)
                },
                label = { Text("Nominal (Rupiah)") },
                prefix = {
                    Text(
                        text = "Rp ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MoneyTrackBlue,
                    )
                },
                supportingText = {
                    if (parsedAmount > 0L) {
                        Text("Terbaca: ${Formatters.formatRupiah(parsedAmount)}")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_amount"),
            )

            // Quick Nominal Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    10_000L to "+10rb",
                    25_000L to "+25rb",
                    50_000L to "+50rb",
                    100_000L to "+100rb",
                    500_000L to "+500rb",
                ).forEach { (increment, label) ->
                    Surface(
                        onClick = {
                            val updated = parsedAmount + increment
                            amountText = updated.toString()
                            runAutoDetection(titleText, selectedType, updated)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            // Title / Description (triggers auto-category + auto-payment!)
            OutlinedTextField(
                value = titleText,
                onValueChange = { input ->
                    titleText = input
                    runAutoDetection(input, selectedType, parsedAmount)
                },
                label = { Text("Keterangan Transaksi") },
                placeholder = { Text("Contoh: Makan siang warteg, Bensin, Gaji...") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_title"),
            )

            // Payment Method (Cash vs Transfer)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Jenis Pembayaran",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    AnimatedVisibility(
                        visible = !manualPaymentOverride,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MoneyTrackBlue,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Dipilih otomatis",
                                style = MaterialTheme.typography.labelSmall,
                                color = MoneyTrackBlue,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PaymentMethod.entries.forEach { method ->
                        val isSelected = selectedPayment == method
                        val accentColor = if (method == PaymentMethod.CASH) CashAmber else TransferBlue
                        val bgColor by animateColorAsState(
                            targetValue = if (isSelected) accentColor.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            label = "payment_bg_${method.name}",
                        )
                        Surface(
                            onClick = {
                                selectedPayment = method
                                manualPaymentOverride = true
                                syncDefaultAccountFor(method)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("payment_${method.name.lowercase()}"),
                            shape = RoundedCornerShape(16.dp),
                            color = bgColor,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) accentColor else MaterialTheme.colorScheme.outlineVariant,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = if (method == PaymentMethod.CASH) {
                                        Icons.Rounded.Payments
                                    } else {
                                        Icons.Rounded.AccountBalance
                                    },
                                    contentDescription = method.label,
                                    tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = method.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                                )
                                if (isSelected) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Linked Savings Account Selector (Rekening / E-Wallet / E-Money / Tunai)
            if (savingsAccounts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (selectedType == TransactionType.EXPENSE) {
                                "Sumber Dana (Potong Saldo)"
                            } else {
                                "Rekening Tujuan (Tambah Saldo)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val noneSelected = selectedAccountId == null
                        FilterChip(
                            selected = noneSelected,
                            onClick = {
                                selectedAccountId = null
                                manualAccountOverride = true
                            },
                            label = { Text("Tanpa rekening") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            modifier = Modifier.testTag("account_chip_none"),
                        )

                        savingsAccounts.forEach { account ->
                            val isSelected = selectedAccountId == account.id
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedAccountId = account.id
                                    manualAccountOverride = true
                                    manualPaymentOverride = true
                                    selectedPayment = if (account.category == SavingsCategory.TUNAI) {
                                        PaymentMethod.CASH
                                    } else {
                                        PaymentMethod.TRANSFER
                                    }
                                },
                                label = {
                                    Text("${account.name} • ${Formatters.formatCompactRupiah(account.balance)}")
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = account.category.icon,
                                        contentDescription = account.category.label,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = account.category.accentColor.copy(alpha = 0.16f),
                                    selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                                    selectedLeadingIconColor = account.category.accentColor,
                                ),
                                modifier = Modifier.testTag("account_chip_${account.id}"),
                            )
                        }
                    }

                    if (selectedAccount != null && parsedAmount > 0L) {
                        val projected = BalanceCalculator.previewAccountBalance(
                            account = selectedAccount,
                            newAmount = parsedAmount,
                            newType = selectedType,
                            editingTransaction = editingTransaction,
                        )
                        val isDeficit = projected < 0L
                        val badgeColor = when {
                            isDeficit -> ExpenseCoral
                            selectedType == TransactionType.INCOME -> IncomeEmerald
                            else -> MoneyTrackBlue
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = badgeColor.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Saldo ${selectedAccount.name} setelah transaksi: ${Formatters.formatRupiah(projected)}" +
                                    if (isDeficit) " (melebihi saldo)" else "",
                                style = MaterialTheme.typography.labelMedium,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            // Category Selection (Auto-selected + manual override)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Kategori",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    AnimatedVisibility(
                        visible = isAutoBadgeVisible && !manualCategoryOverride,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MoneyTrackBlue,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Otomatis: ${selectedCategory.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MoneyTrackBlue,
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TransactionCategory.forType(selectedType).forEach { category ->
                        val isSelected = selectedCategory == category
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedCategory = category
                                manualCategoryOverride = true
                                isAutoBadgeVisible = false
                            },
                            label = { Text(category.label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = category.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = category.color.copy(alpha = 0.18f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                                selectedLeadingIconColor = category.color,
                            ),
                            modifier = Modifier.testTag("category_${category.name.lowercase()}"),
                        )
                    }
                }
            }

            // Date & Note Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(52.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = "Pilih Tanggal",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(Formatters.formatFullDate(selectedTimestamp))
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Catatan (Opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            // Save & Delete Actions
            val saveInteraction = remember { MutableInteractionSource() }
            val savePressed by saveInteraction.collectIsPressedAsState()
            val saveScale by animateFloatAsState(
                targetValue = if (savePressed) 0.96f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "save_btn_scale",
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (editingTransaction != null && onDelete != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete(editingTransaction)
                            onDismiss()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = ExpenseCoral,
                        ),
                        border = BorderStroke(1.dp, ExpenseCoral.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("delete_transaction_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus",
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hapus")
                    }
                }

                Button(
                    onClick = {
                        if (parsedAmount > 0L) {
                            onSave(
                                editingTransaction?.id,
                                titleText.trim().ifEmpty { selectedCategory.label },
                                parsedAmount,
                                selectedType,
                                selectedCategory,
                                selectedPayment,
                                selectedTimestamp,
                                noteText,
                                !manualCategoryOverride,
                                selectedAccountId,
                            )
                            onDismiss()
                        }
                    },
                    enabled = parsedAmount > 0L,
                    interactionSource = saveInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoneyTrackBlue,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .scale(saveScale)
                        .testTag("save_transaction_button"),
                ) {
                    Text(
                        text = if (editingTransaction != null) "Simpan Perubahan" else "Simpan Transaksi",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedTimestamp)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedTimestamp = millis
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Batal")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
