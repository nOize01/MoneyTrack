package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.SwapHoriz
import com.example.data.local.BillItemEntity
import com.example.data.local.SavingsAccountEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.BillKind
import com.example.data.model.SavingsCategory
import com.example.domain.AccountHistoryCalculator
import com.example.ui.MoneyTrackUiState
import com.example.ui.components.AccountBalanceLineChart
import com.example.ui.components.BillItemDialog
import com.example.ui.components.ChartHeroAccent
import com.example.ui.components.ReportCardStyles
import com.example.ui.components.SavingsAccountDialog
import com.example.ui.components.TransferBetweenAccountsDialog
import com.example.ui.components.drawCardPattern
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.MoneyTrackBlue
import com.example.ui.theme.MoneyTrackBlueNavy
import com.example.util.Formatters

private enum class ReportTopTab(
    val label: String,
    val icon: ImageVector,
) {
    SIMPANAN("Simpanan", Icons.Rounded.CreditCard),
    TAGIHAN("Tagihan", Icons.AutoMirrored.Rounded.ReceiptLong),
    PIUTANG("Piutang", Icons.Rounded.AccountBalanceWallet),
}

@Composable
fun ReportScreen(
    state: MoneyTrackUiState,
    onSaveSavingsAccount: (Long?, String, SavingsCategory, String, Long, String) -> Unit,
    onDeleteSavingsAccount: (SavingsAccountEntity) -> Unit,
    onOpenAccountDetail: (Long) -> Unit,
    onRecordForAccount: (Long) -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    onTransferBetweenAccounts: (from: SavingsAccountEntity, to: SavingsAccountEntity, amount: Long, note: String) -> Unit,
    onSaveBillItem: (Long?, String, BillKind, Long, Int, String, String, Boolean, String) -> Unit,
    onToggleBillPaid: (BillItemEntity) -> Unit,
    onDeleteBillItem: (BillItemEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTab by remember { mutableStateOf(ReportTopTab.SIMPANAN) }
    var showSavingsDialog by remember { mutableStateOf(false) }
    var editingSavings by remember { mutableStateOf<SavingsAccountEntity?>(null) }
    var showBillDialog by remember { mutableStateOf(false) }
    var editingBill by remember { mutableStateOf<BillItemEntity?>(null) }
    var billDialogPiutangMode by remember { mutableStateOf(false) }

    val tagihanItems = remember(state.billItems) {
        state.billItems.filter { it.kind != BillKind.PIUTANG }
    }
    val piutangItems = remember(state.billItems) {
        state.billItems.filter { it.kind == BillKind.PIUTANG }
    }
    val totalUnpaidPiutang = remember(piutangItems) {
        piutangItems.filter { !it.isPaid }.sumOf { it.amount }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(top = 12.dp),
        ) {
            // Centered Compact Pill Tab Bar with Icon + Count Badge (matching reference)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ReportTopTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val count = when (tab) {
                                ReportTopTab.SIMPANAN -> state.savingsAccounts.size
                                ReportTopTab.TAGIHAN -> tagihanItems.size
                                ReportTopTab.PIUTANG -> piutangItems.size
                            }
                            val bg by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                label = "pill_tab_bg_${tab.name}",
                            )
                            val fg by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                label = "pill_tab_fg_${tab.name}",
                            )
                            val badgeBg by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                label = "pill_badge_bg_${tab.name}",
                            )
                            val badgeFg by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                label = "pill_badge_fg_${tab.name}",
                            )

                            Surface(
                                onClick = { activeTab = tab },
                                shape = RoundedCornerShape(24.dp),
                                color = bg,
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("report_tab_${tab.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        tint = when {
                                            selected && tab == ReportTopTab.PIUTANG -> IncomeEmerald
                                            selected -> MoneyTrackBlue
                                            else -> fg
                                        },
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = fg,
                                        maxLines = 1,
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = badgeBg,
                                    ) {
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeFg,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "report_tab_content",
                modifier = Modifier.weight(1f),
            ) { tab ->
                when (tab) {
                    ReportTopTab.SIMPANAN -> SimpananTabContent(
                        accounts = state.savingsAccounts,
                        allTransactions = state.allTransactions,
                        totalSavings = state.totalSavingsBalance,
                        onAddClick = {
                            editingSavings = null
                            showSavingsDialog = true
                        },
                        onEditClick = { acc ->
                            editingSavings = acc
                            showSavingsDialog = true
                        },
                        onDeleteClick = onDeleteSavingsAccount,
                        onOpenAccountDetail = onOpenAccountDetail,
                        onRecordForAccount = onRecordForAccount,
                        onTransactionClick = onTransactionClick,
                        onTransferBetweenAccounts = onTransferBetweenAccounts,
                    )
                    ReportTopTab.TAGIHAN -> TagihanTabContent(
                        bills = tagihanItems,
                        totalUnpaid = state.totalUnpaidBills,
                        onAddClick = {
                            editingBill = null
                            billDialogPiutangMode = false
                            showBillDialog = true
                        },
                        onTogglePaid = onToggleBillPaid,
                        onEditClick = { bill ->
                            editingBill = bill
                            billDialogPiutangMode = false
                            showBillDialog = true
                        },
                        onDeleteClick = onDeleteBillItem,
                    )
                    ReportTopTab.PIUTANG -> PiutangTabContent(
                        piutangList = piutangItems,
                        totalOutstanding = totalUnpaidPiutang,
                        onAddClick = {
                            editingBill = null
                            billDialogPiutangMode = true
                            showBillDialog = true
                        },
                        onToggleReturned = onToggleBillPaid,
                        onEditClick = { item ->
                            editingBill = item
                            billDialogPiutangMode = true
                            showBillDialog = true
                        },
                        onDeleteClick = onDeleteBillItem,
                    )
                }
            }
        }
    }

    if (showSavingsDialog) {
        SavingsAccountDialog(
            editingAccount = editingSavings,
            onDismiss = { showSavingsDialog = false },
            onSave = onSaveSavingsAccount,
        )
    }

    if (showBillDialog) {
        BillItemDialog(
            editingBill = editingBill,
            piutangMode = billDialogPiutangMode,
            onDismiss = { showBillDialog = false },
            onSave = onSaveBillItem,
        )
    }
}

@Composable
private fun CircularActionIcon(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (active) MoneyTrackBlue.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        shadowElevation = 1.dp,
        modifier = modifier.size(48.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) MoneyTrackBlue else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SimpananTabContent(
    accounts: List<SavingsAccountEntity>,
    allTransactions: List<TransactionEntity>,
    totalSavings: Long,
    onAddClick: () -> Unit,
    onEditClick: (SavingsAccountEntity) -> Unit,
    onDeleteClick: (SavingsAccountEntity) -> Unit,
    onOpenAccountDetail: (Long) -> Unit,
    onRecordForAccount: (Long) -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    onTransferBetweenAccounts: (from: SavingsAccountEntity, to: SavingsAccountEntity, amount: Long, note: String) -> Unit,
) {
    var hideBalance by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<SavingsCategory?>(null) }
    var transferFromAccount by remember { mutableStateOf<SavingsAccountEntity?>(null) }
    var expandedAccountId by remember(accounts) {
        mutableStateOf(accounts.lastOrNull()?.id)
    }

    val filteredAccounts = remember(accounts, selectedCategory) {
        if (selectedCategory == null) accounts
        else accounts.filter { it.category == selectedCategory }
    }

    val displayTotal = remember(filteredAccounts, selectedCategory, totalSavings) {
        if (selectedCategory == null) totalSavings else filteredAccounts.sumOf { it.balance }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Reference-style Clean Header Row: Total Simpanan + 3 Circular Action Icons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedCategory == null) "Total Saldo Simpanan"
                        else "Total ${selectedCategory!!.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (hideBalance) "Rp •••••••" else Formatters.formatRupiah(displayTotal),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularActionIcon(
                        icon = if (hideBalance) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (hideBalance) "Tampilkan Saldo" else "Sembunyikan Saldo",
                        active = hideBalance,
                        onClick = { hideBalance = !hideBalance },
                        modifier = Modifier.testTag("simpanan_toggle_visibility"),
                    )
                    CircularActionIcon(
                        icon = Icons.Rounded.FilterList,
                        contentDescription = "Filter Kategori Simpanan",
                        active = showFilters || selectedCategory != null,
                        onClick = { showFilters = !showFilters },
                        modifier = Modifier.testTag("simpanan_toggle_filter"),
                    )
                    CircularActionIcon(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Tambah Simpanan",
                        active = false,
                        onClick = onAddClick,
                        modifier = Modifier.testTag("report_add_item_button"),
                    )
                }
            }
        }

        // Expandable Category Filter Chips
        item {
            AnimatedVisibility(
                visible = showFilters || selectedCategory != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Semua (${accounts.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MoneyTrackBlue.copy(alpha = 0.16f),
                            selectedLabelColor = MoneyTrackBlue,
                        ),
                    )
                    SavingsCategory.entries.forEach { cat ->
                        val selected = selectedCategory == cat
                        val count = accounts.count { it.category == cat }
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = if (selected) null else cat },
                            label = { Text("${cat.label} ($count)") },
                            leadingIcon = {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cat.accentColor.copy(alpha = 0.16f),
                                selectedLeadingIconColor = cat.accentColor,
                            ),
                        )
                    }
                }
            }
        }

        if (filteredAccounts.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MoneyTrackBlue,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Text(
                            text = "Belum Ada Kartu Simpanan",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Tambahkan Rekening bank (BCA, Mandiri, BRI), Kartu Emoney, atau Dompet Digital (GoPay, DANA, OVO) untuk melihat tumpukan kartu seperti dompet digital.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onAddClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MoneyTrackBlue,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tambah Simpanan")
                        }
                    }
                }
            }
        } else {
            // Tight, rich overlapping wallet card deck with inline mini-graph on active card
            val activeAccount = filteredAccounts.firstOrNull { it.id == expandedAccountId }
                ?: filteredAccounts.lastOrNull()

            item {
                StackedSavingsDeck(
                    accounts = filteredAccounts,
                    allTransactions = allTransactions,
                    expandedAccountId = activeAccount?.id,
                    hideBalance = hideBalance,
                    onCardTap = { id ->
                        if (activeAccount?.id == id) {
                            onOpenAccountDetail(id)
                        } else {
                            expandedAccountId = id
                        }
                    },
                    onEditClick = onEditClick,
                    onDeleteClick = onDeleteClick,
                )
            }

            // Gambar 2: Inline Activity Panel for the currently selected/expanded card
            if (activeAccount != null) {
                item(key = "activity_${activeAccount.id}") {
                    SelectedAccountActivityPanel(
                        account = activeAccount,
                        allTransactions = allTransactions,
                        hideBalance = hideBalance,
                        onSeeAllClick = { onOpenAccountDetail(activeAccount.id) },
                        onRecordClick = { onRecordForAccount(activeAccount.id) },
                        onTransferClick = { transferFromAccount = activeAccount },
                        onEditClick = { onEditClick(activeAccount) },
                        onAnalyticsClick = { onOpenAccountDetail(activeAccount.id) },
                        onTransactionClick = onTransactionClick,
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }

    transferFromAccount?.let { from ->
        TransferBetweenAccountsDialog(
            fromAccount = from,
            allAccounts = accounts,
            onDismiss = { transferFromAccount = null },
            onConfirmTransfer = onTransferBetweenAccounts,
        )
    }
}

@Composable
private fun StackedSavingsDeck(
    accounts: List<SavingsAccountEntity>,
    allTransactions: List<TransactionEntity>,
    expandedAccountId: Long?,
    hideBalance: Boolean,
    onCardTap: (Long) -> Unit,
    onEditClick: (SavingsAccountEntity) -> Unit,
    onDeleteClick: (SavingsAccountEntity) -> Unit,
) {
    val peekHeight = 58.dp
    val cardHeight = 224.dp
    val expandedExtraGap = 174.dp

    val targetOffsets = remember(accounts, expandedAccountId) {
        var currentY = 0.dp
        accounts.mapIndexed { index, account ->
            val y = currentY
            val isLast = index == accounts.lastIndex
            val isExpanded = account.id == expandedAccountId
            currentY += if (!isLast) {
                if (isExpanded) peekHeight + expandedExtraGap else peekHeight
            } else {
                cardHeight
            }
            y to currentY
        }
    }

    val totalHeight: Dp = targetOffsets.lastOrNull()?.second ?: cardHeight

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(totalHeight)
            .testTag("stacked_savings_deck"),
    ) {
        accounts.forEachIndexed { index, account ->
            val animatedOffsetY by animateDpAsState(
                targetValue = targetOffsets[index].first,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "stack_offset_${account.id}",
            )
            val isExpanded = account.id == expandedAccountId

            StackedWalletCard(
                account = account,
                allTransactions = allTransactions,
                hideBalance = hideBalance,
                isExpanded = isExpanded,
                onClick = { onCardTap(account.id) },
                onEditClick = { onEditClick(account) },
                onDeleteClick = { onDeleteClick(account) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight)
                    .offset(y = animatedOffsetY)
                    .zIndex(index.toFloat()),
            )
        }
    }
}

@Composable
private fun StackedWalletCard(
    account: SavingsAccountEntity,
    allTransactions: List<TransactionEntity>,
    hideBalance: Boolean,
    isExpanded: Boolean,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = remember(account.name, account.category) {
        ReportCardStyles.forSavingsAccount(account.name, account.category)
    }
    val series = remember(account, allTransactions, isExpanded) {
        if (isExpanded) AccountHistoryCalculator.build30DaySeries(account, allTransactions)
        else null
    }
    val lastDigits = remember(account.accountNumber) {
        val digits = account.accountNumber.filter { it.isDigit() }
        if (digits.length >= 4) "•••• ${digits.takeLast(4)}" else account.category.subtitle
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("savings_card_${account.id}"),
        shape = RoundedCornerShape(22.dp),
        shadowElevation = if (isExpanded) 10.dp else 4.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(style.brush),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCardPattern(style.patternType)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top Peek Header Strip (always visible in stacked deck)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (style.shortCode != null && style.shortCode.length <= 3) {
                                Text(
                                    text = style.shortCode,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                )
                            } else {
                                Icon(
                                    imageVector = account.category.icon,
                                    contentDescription = account.category.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Text(
                            text = account.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = if (isExpanded) lastDigits
                        else if (hideBalance) "Rp ••••••"
                        else Formatters.formatRupiah(account.balance),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (!isExpanded && !hideBalance && account.balance < 0L) {
                            Color(0xFFFFD6D9)
                        } else Color.White,
                        maxLines = 1,
                    )
                }

                // Expanded card shows Gambar 2 balance + 30-day inline mini sparkline graph
                if (isExpanded && series != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column {
                                Text(
                                    text = "Saldo hari ini",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                )
                                Text(
                                    text = if (hideBalance) "Rp ••••••" else Formatters.formatRupiah(account.balance),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (!hideBalance && account.balance < 0L) Color(0xFFFFD6D9) else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = if (hideBalance) "•••"
                                else "${if (series.delta30Days >= 0L) "▲" else "▼"} ${Formatters.formatCompactRupiah(kotlin.math.abs(series.delta30Days))}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                        }

                        AccountBalanceLineChart(
                            points = series.points,
                            lineColor = Color.White,
                            fillTopAlpha = 0.25f,
                            strokeWidth = 2.dp,
                            showEndDot = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(62.dp),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (hideBalance) series.startLabel
                                else "${Formatters.formatCompactRupiah(series.startBalance)} • ${series.startLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                            )
                            Text(
                                text = if (hideBalance) "30 hari"
                                else "+${Formatters.formatCompactRupiah(series.totalIncome30Days)} • -${Formatters.formatCompactRupiah(series.totalExpense30Days)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            Text(
                                text = "Hari ini",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.90f),
                            )
                        }
                    }
                } else {
                    // Collapsed / background card details
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 24.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFF6D97E), Color(0xFFD6A844)),
                                    ),
                                ),
                        )
                        Icon(
                            imageVector = Icons.Rounded.Contactless,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                // Bottom Hint + Quick Edit/Delete icons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isExpanded) "Ketuk kartu lagi untuk grafik & rincian penuh"
                        else account.accountNumber.ifBlank { account.category.subtitle },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (!isExpanded) {
                        Row {
                            IconButton(onClick = onEditClick) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit Simpanan",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(onClick = onDeleteClick) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus Simpanan",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedAccountActivityPanel(
    account: SavingsAccountEntity,
    allTransactions: List<TransactionEntity>,
    hideBalance: Boolean,
    onSeeAllClick: () -> Unit,
    onRecordClick: () -> Unit,
    onTransferClick: () -> Unit,
    onEditClick: () -> Unit,
    onAnalyticsClick: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
) {
    val recentForAccount = remember(account.id, allTransactions) {
        allTransactions
            .filter { it.savingsAccountId == account.id }
            .sortedByDescending { it.timestamp }
            .take(5)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("selected_account_activity_panel"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header: Aktivitas BCA | Lihat semua
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Aktivitas ${account.name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = onSeeAllClick,
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    modifier = Modifier.testTag("account_activity_see_all"),
                ) {
                    Text(
                        text = "Lihat semua",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MoneyTrackBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    )
                }
            }

            // Gambar 2: 4 Circular Quick Action Buttons (Catat | Transfer | Edit | Analitik)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ActivityQuickCircleButton(
                    icon = Icons.Rounded.Add,
                    label = "Catat",
                    highlighted = true,
                    onClick = onRecordClick,
                    modifier = Modifier.testTag("account_quick_record"),
                )
                ActivityQuickCircleButton(
                    icon = Icons.Rounded.SwapHoriz,
                    label = "Transfer",
                    highlighted = false,
                    onClick = onTransferClick,
                    modifier = Modifier.testTag("account_quick_transfer"),
                )
                ActivityQuickCircleButton(
                    icon = Icons.Rounded.Edit,
                    label = "Edit",
                    highlighted = false,
                    onClick = onEditClick,
                    modifier = Modifier.testTag("account_quick_edit"),
                )
                ActivityQuickCircleButton(
                    icon = Icons.Rounded.BarChart,
                    label = "Analitik",
                    highlighted = false,
                    onClick = onAnalyticsClick,
                    modifier = Modifier.testTag("account_quick_analytics"),
                )
            }

            if (recentForAccount.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Belum ada transaksi tercatat pada ${account.name}. Ketuk \"Catat\" untuk mulai melacak saldo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    recentForAccount.forEach { tx ->
                        AccountActivityRow(
                            transaction = tx,
                            showTime = false,
                            hideAmount = hideBalance,
                            onClick = { onTransactionClick(tx) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityQuickCircleButton(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = if (highlighted) ChartHeroAccent else MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(52.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (highlighted) MoneyTrackBlueNavy else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun TagihanTabContent(
    bills: List<BillItemEntity>,
    totalUnpaid: Long,
    onAddClick: () -> Unit,
    onTogglePaid: (BillItemEntity) -> Unit,
    onEditClick: (BillItemEntity) -> Unit,
    onDeleteClick: (BillItemEntity) -> Unit,
) {
    var stackedView by remember { mutableStateOf(true) }
    var showFilters by remember { mutableStateOf(false) }
    var selectedKind by remember { mutableStateOf<BillKind?>(null) }
    var expandedBillId by remember(bills) {
        mutableStateOf(bills.lastOrNull()?.id)
    }

    val filteredBills = remember(bills, selectedKind) {
        if (selectedKind == null) bills else bills.filter { it.kind == selectedKind }
    }

    val monthlyTotal = remember(filteredBills) {
        filteredBills.filter { !it.isPaid }.sumOf { it.amount }
    }

    val unpaidCount = bills.count { !it.isPaid }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Reference-style Clean Header Row: Tagihan Bulanan RpX/bln + 3 Circular Action Icons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedKind == null) "Tagihan & Hutang Belum Lunas"
                        else selectedKind!!.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val headlineAmount = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                            ),
                        ) {
                            append(Formatters.formatRupiah(if (selectedKind == null) totalUnpaid else monthlyTotal))
                        }
                        if (selectedKind != BillKind.HUTANG) {
                            withStyle(
                                SpanStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            ) {
                                append("/bln")
                            }
                        }
                    }
                    Text(
                        text = headlineAmount,
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularActionIcon(
                        icon = if (stackedView) Icons.Rounded.Layers else Icons.Rounded.ViewAgenda,
                        contentDescription = if (stackedView) "Mode Kartu Bertumpuk" else "Mode Daftar",
                        active = stackedView,
                        onClick = { stackedView = !stackedView },
                        modifier = Modifier.testTag("tagihan_toggle_view"),
                    )
                    CircularActionIcon(
                        icon = Icons.Rounded.FilterList,
                        contentDescription = "Filter Tagihan",
                        active = showFilters || selectedKind != null,
                        onClick = { showFilters = !showFilters },
                        modifier = Modifier.testTag("tagihan_toggle_filter"),
                    )
                    CircularActionIcon(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Tambah Tagihan",
                        active = false,
                        onClick = onAddClick,
                        modifier = Modifier.testTag("report_add_item_button"),
                    )
                }
            }
        }

        // Expandable Filter Chips
        item {
            AnimatedVisibility(
                visible = showFilters || selectedKind != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedKind == null,
                        onClick = { selectedKind = null },
                        label = { Text("Semua ($unpaidCount aktif)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MoneyTrackBlue.copy(alpha = 0.16f),
                            selectedLabelColor = MoneyTrackBlue,
                        ),
                    )
                    BillKind.entries.filter { it != BillKind.PIUTANG }.forEach { kind ->
                        val selected = selectedKind == kind
                        val count = bills.count { it.kind == kind }
                        FilterChip(
                            selected = selected,
                            onClick = { selectedKind = if (selected) null else kind },
                            label = { Text("${kind.label} ($count)") },
                            leadingIcon = {
                                Icon(
                                    imageVector = kind.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = kind.accentColor.copy(alpha = 0.16f),
                                selectedLeadingIconColor = kind.accentColor,
                            ),
                        )
                    }
                }
            }
        }

        if (filteredBills.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = MoneyTrackBlue,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Text(
                            text = "Belum Ada Catatan Tagihan",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Tambahkan Hutang, Tagihan Bulanan (PLN, Air, WiFi), atau Langganan (Netflix, Spotify) agar tampil berwarna & rapi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onAddClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MoneyTrackBlue,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tambah Tagihan / Hutang")
                        }
                    }
                }
            }
        } else if (stackedView) {
            item {
                StackedBillsDeck(
                    bills = filteredBills,
                    expandedBillId = expandedBillId,
                    onCardTap = { id ->
                        expandedBillId = if (expandedBillId == id) null else id
                    },
                    onTogglePaid = onTogglePaid,
                    onEditClick = onEditClick,
                    onDeleteClick = onDeleteClick,
                )
            }
        } else {
            items(filteredBills, key = { it.id }) { bill ->
                ColorfulBillCard(
                    bill = bill,
                    isExpanded = true,
                    onClick = { },
                    onTogglePaid = { onTogglePaid(bill) },
                    onEditClick = { onEditClick(bill) },
                    onDeleteClick = { onDeleteClick(bill) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun StackedBillsDeck(
    bills: List<BillItemEntity>,
    expandedBillId: Long?,
    onCardTap: (Long) -> Unit,
    onTogglePaid: (BillItemEntity) -> Unit,
    onEditClick: (BillItemEntity) -> Unit,
    onDeleteClick: (BillItemEntity) -> Unit,
) {
    val peekHeight = 72.dp
    val cardHeight = 148.dp
    val expandedExtraGap = 86.dp

    val targetOffsets = remember(bills, expandedBillId) {
        var currentY = 0.dp
        bills.mapIndexed { index, bill ->
            val y = currentY
            val isLast = index == bills.lastIndex
            val isExpanded = bill.id == expandedBillId
            currentY += if (!isLast) {
                if (isExpanded) peekHeight + expandedExtraGap else peekHeight
            } else {
                cardHeight
            }
            y to currentY
        }
    }

    val totalHeight: Dp = targetOffsets.lastOrNull()?.second ?: cardHeight

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(totalHeight)
            .testTag("stacked_bills_deck"),
    ) {
        bills.forEachIndexed { index, bill ->
            val animatedOffsetY by animateDpAsState(
                targetValue = targetOffsets[index].first,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "bill_stack_offset_${bill.id}",
            )
            val isExpanded = bill.id == expandedBillId || index == bills.lastIndex

            ColorfulBillCard(
                bill = bill,
                isExpanded = isExpanded,
                onClick = { onCardTap(bill.id) },
                onTogglePaid = { onTogglePaid(bill) },
                onEditClick = { onEditClick(bill) },
                onDeleteClick = { onDeleteClick(bill) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight)
                    .offset(y = animatedOffsetY)
                    .zIndex(index.toFloat()),
            )
        }
    }
}

@Composable
private fun ColorfulBillCard(
    bill: BillItemEntity,
    isExpanded: Boolean,
    onClick: () -> Unit,
    onTogglePaid: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = remember(bill.title, bill.kind) {
        ReportCardStyles.forBillItem(bill.title, bill.kind)
    }
    val countdown = remember(bill.dueDayOfMonth, bill.isPaid, bill.dueDateText, bill.kind) {
        ReportCardStyles.dueCountdownLabel(bill.dueDayOfMonth, bill.isPaid, bill.dueDateText, bill.kind)
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("bill_card_${bill.id}"),
        shape = RoundedCornerShape(20.dp),
        shadowElevation = if (isExpanded) 8.dp else 4.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(style.brush)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top Strip matching middle reference screenshot
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        // White rounded squircle icon badge
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (style.shortCode != null && style.shortCode.length <= 3) {
                                    Text(
                                        text = style.shortCode,
                                        color = style.badgeAccent,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = if (style.shortCode.length == 1) 18.sp else 11.sp,
                                        maxLines = 1,
                                    )
                                } else {
                                    Icon(
                                        imageVector = bill.kind.icon,
                                        contentDescription = bill.kind.label,
                                        tint = style.badgeAccent,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bill.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textDecoration = if (bill.isPaid) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = bill.counterparty.ifBlank { bill.kind.label },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = Formatters.formatRupiah(bill.amount),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (bill.isPaid) IncomeEmerald.copy(alpha = 0.9f)
                            else Color.Black.copy(alpha = 0.25f),
                        ) {
                            Text(
                                text = countdown,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Bottom Details & Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onTogglePaid,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(
                            imageVector = if (bill.isPaid) Icons.Rounded.CheckCircle
                            else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                bill.kind == BillKind.PIUTANG && bill.isPaid -> "Sudah Kembali"
                                bill.kind == BillKind.PIUTANG -> "Tandai Kembali"
                                bill.isPaid -> "Sudah Lunas"
                                else -> "Tandai Lunas"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = onEditClick) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit Tagihan",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = onDeleteClick) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus Tagihan",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PiutangTabContent(
    piutangList: List<BillItemEntity>,
    totalOutstanding: Long,
    onAddClick: () -> Unit,
    onToggleReturned: (BillItemEntity) -> Unit,
    onEditClick: (BillItemEntity) -> Unit,
    onDeleteClick: (BillItemEntity) -> Unit,
) {
    var stackedView by remember { mutableStateOf(true) }
    var showReturnedFilter by remember { mutableStateOf<Boolean?>(null) }
    var expandedId by remember(piutangList) {
        mutableStateOf(piutangList.lastOrNull()?.id)
    }

    val filteredList = remember(piutangList, showReturnedFilter) {
        when (showReturnedFilter) {
            null -> piutangList
            false -> piutangList.filter { !it.isPaid }
            true -> piutangList.filter { it.isPaid }
        }
    }

    val outstandingCount = piutangList.count { !it.isPaid }
    val returnedCount = piutangList.count { it.isPaid }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Total Piutang Belum Kembali",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = Formatters.formatRupiah(totalOutstanding),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = IncomeEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularActionIcon(
                        icon = if (stackedView) Icons.Rounded.Layers else Icons.Rounded.ViewAgenda,
                        contentDescription = if (stackedView) "Mode Kartu Bertumpuk" else "Mode Daftar",
                        active = stackedView,
                        onClick = { stackedView = !stackedView },
                        modifier = Modifier.testTag("piutang_toggle_view"),
                    )
                    CircularActionIcon(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Tambah Piutang",
                        active = false,
                        onClick = onAddClick,
                        modifier = Modifier.testTag("piutang_add_button"),
                    )
                }
            }
        }

        if (piutangList.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = showReturnedFilter == null,
                        onClick = { showReturnedFilter = null },
                        label = { Text("Semua (${piutangList.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IncomeEmerald.copy(alpha = 0.16f),
                            selectedLabelColor = IncomeEmerald,
                        ),
                    )
                    FilterChip(
                        selected = showReturnedFilter == false,
                        onClick = { showReturnedFilter = if (showReturnedFilter == false) null else false },
                        label = { Text("Belum Kembali ($outstandingCount)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IncomeEmerald.copy(alpha = 0.16f),
                            selectedLabelColor = IncomeEmerald,
                        ),
                    )
                    FilterChip(
                        selected = showReturnedFilter == true,
                        onClick = { showReturnedFilter = if (showReturnedFilter == true) null else true },
                        label = { Text("Sudah Kembali ($returnedCount)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IncomeEmerald.copy(alpha = 0.16f),
                            selectedLabelColor = IncomeEmerald,
                        ),
                    )
                }
            }
        }

        if (filteredList.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(IncomeEmerald.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = IncomeEmerald,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Text(
                            text = if (piutangList.isEmpty()) "Belum Ada Catatan Piutang" else "Tidak Ada Data di Filter Ini",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Catat uangmu yang dipinjam teman, keluarga, atau pihak lain agar mudah dipantau hingga kembali.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onAddClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = IncomeEmerald,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tambah Piutang")
                        }
                    }
                }
            }
        } else if (stackedView) {
            item {
                StackedBillsDeck(
                    bills = filteredList,
                    expandedBillId = expandedId,
                    onCardTap = { id ->
                        expandedId = if (expandedId == id) null else id
                    },
                    onTogglePaid = onToggleReturned,
                    onEditClick = onEditClick,
                    onDeleteClick = onDeleteClick,
                )
            }
        } else {
            items(filteredList, key = { it.id }) { item ->
                ColorfulBillCard(
                    bill = item,
                    isExpanded = true,
                    onClick = { },
                    onTogglePaid = { onToggleReturned(item) },
                    onEditClick = { onEditClick(item) },
                    onDeleteClick = { onDeleteClick(item) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

