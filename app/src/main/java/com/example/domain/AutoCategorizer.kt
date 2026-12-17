package com.example.domain

import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentPreference
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType

data class AutoDetectionResult(
    val suggestedCategory: TransactionCategory,
    val suggestedPaymentMethod: PaymentMethod,
    val suggestedType: TransactionType?,
    val matchedKeyword: Boolean,
)

object AutoCategorizer {

    private val incomeKeywords = mapOf(
        TransactionCategory.GAJI to listOf("gaji", "salary", "payroll", "upah", "honor", "tunjangan"),
        TransactionCategory.BONUS to listOf("bonus", "thr", "hadiah", "cashback", "reward", "insentif", "komisi", "angpao"),
        TransactionCategory.USAHA to listOf("jual", "penjualan", "omzet", "usaha", "dagang", "freelance", "proyek", "project", "jasa", "orderan", "laku"),
        TransactionCategory.INVESTASI to listOf("dividen", "bunga", "reksadana", "saham", "emas", "deposito", "obligasi", "profit", "cuan"),
    )

    private val expenseKeywords = mapOf(
        TransactionCategory.MAKANAN to listOf(
            "makan", "minum", "kopi", "coffee", "cafe", "kafe", "warteg", "nasi", "bakso",
            "mie", "ayam", "sarapan", "siang", "malam", "jajan", "snack", "roti", "teh",
            "boba", "gofood", "grabfood", "shopeefood", "restoran", "warung", "lunch", "dinner",
        ),
        TransactionCategory.TRANSPORTASI to listOf(
            "bensin", "pertamina", "shell", "bbm", "solar", "gojek", "grab", "ojol", "maxim",
            "parkir", "tol", "kereta", "krl", "mrt", "lrt", "bus", "transjakarta", "angkot",
            "tiket", "pesawat", "taxi", "taksi", "service", "oli", "ban", "cuci motor", "cuci mobil",
        ),
        TransactionCategory.BELANJA to listOf(
            "belanja", "indomaret", "alfamart", "alfamidi", "supermarket", "minimarket",
            "baju", "celana", "sepatu", "tas", "tokopedia", "shopee", "lazada", "blibli",
            "tiktok shop", "mall", "sabun", "skincare", "parfum", "perabot", "pasar",
        ),
        TransactionCategory.TAGIHAN to listOf(
            "listrik", "pln", "token", "air", "pdam", "internet", "wifi", "indihome", "biznet",
            "pulsa", "paket data", "kuota", "telkomsel", "xl", "indosat", "cicilan", "kpr",
            "kos", "kontrakan", "sewa", "bpjs", "asuransi", "pajak", "tagihan", "iuran", "admin",
        ),
        TransactionCategory.HIBURAN to listOf(
            "nonton", "bioskop", "xxi", "cgv", "netflix", "spotify", "youtube", "disney",
            "game", "topup", "steam", "liburan", "wisata", "hotel", "karaoke", "konser", "hobi",
        ),
        TransactionCategory.KESEHATAN to listOf(
            "obat", "apotek", "kimia farma", "k24", "dokter", "klinik", "rumah sakit", "rs",
            "puskesmas", "vitamin", "suplemen", "cek darah", "lab", "gigi", "masker",
        ),
        TransactionCategory.PENDIDIKAN to listOf(
            "buku", "kursus", "kuliah", "spp", "ukt", "sekolah", "les", "seminar", "workshop",
            "udemy", "kelas", "alat tulis", "fotokopi", "print",
        ),
    )

    private val cashKeywords = listOf(
        "cash", "tunai", "warteg", "parkir", "angkot", "pasar", "warung", "receh",
        "kaki lima", "gerobak", "tip", "kas", "pecahan", "tukang",
    )

    private val transferKeywords = listOf(
        "transfer", "tf", "bca", "bri", "mandiri", "bni", "bsi", "cimb", "jago", "seabank",
        "jenius", "blu", "qris", "gopay", "ovo", "dana", "shopeepay", "linkaja", "va",
        "virtual account", "debit", "kredit", "kartu", "shopee", "tokopedia", "lazada",
        "gofood", "grab", "gojek", "netflix", "spotify", "pln", "listrik", "wifi", "indihome",
        "gaji", "payroll", "rekening",
    )

    fun analyze(
        text: String,
        currentType: TransactionType,
        amount: Long,
        paymentPreference: PaymentPreference = PaymentPreference.AUTO,
    ): AutoDetectionResult {
        val normalized = text.trim().lowercase()

        var detectedType: TransactionType? = null
        var matchedIncomeCategory: TransactionCategory? = null
        if (normalized.isNotEmpty()) {
            for ((category, keywords) in incomeKeywords) {
                if (keywords.any { normalized.contains(it) }) {
                    matchedIncomeCategory = category
                    detectedType = TransactionType.INCOME
                    break
                }
            }
        }

        var matchedExpenseCategory: TransactionCategory? = null
        if (normalized.isNotEmpty()) {
            for ((category, keywords) in expenseKeywords) {
                if (keywords.any { normalized.contains(it) }) {
                    matchedExpenseCategory = category
                    if (detectedType == null) detectedType = TransactionType.EXPENSE
                    break
                }
            }
        }

        val effectiveType = currentType
        val suggestedCategory = when (effectiveType) {
            TransactionType.INCOME -> matchedIncomeCategory ?: TransactionCategory.LAINNYA_MASUK
            TransactionType.EXPENSE -> matchedExpenseCategory ?: TransactionCategory.LAINNYA_KELUAR
        }

        val matchedKeyword = (effectiveType == TransactionType.INCOME && matchedIncomeCategory != null) ||
            (effectiveType == TransactionType.EXPENSE && matchedExpenseCategory != null)

        val suggestedPaymentMethod = when (paymentPreference) {
            PaymentPreference.CASH -> PaymentMethod.CASH
            PaymentPreference.TRANSFER -> PaymentMethod.TRANSFER
            PaymentPreference.AUTO -> {
                when {
                    normalized.isNotEmpty() && transferKeywords.any { normalized.contains(it) } ->
                        PaymentMethod.TRANSFER
                    normalized.isNotEmpty() && cashKeywords.any { normalized.contains(it) } ->
                        PaymentMethod.CASH
                    effectiveType == TransactionType.INCOME && amount >= 100_000L ->
                        PaymentMethod.TRANSFER
                    amount >= 150_000L ->
                        PaymentMethod.TRANSFER
                    suggestedCategory == TransactionCategory.TAGIHAN ||
                        suggestedCategory == TransactionCategory.GAJI ||
                        suggestedCategory == TransactionCategory.INVESTASI ->
                        PaymentMethod.TRANSFER
                    else -> PaymentMethod.CASH
                }
            }
        }

        return AutoDetectionResult(
            suggestedCategory = suggestedCategory,
            suggestedPaymentMethod = suggestedPaymentMethod,
            suggestedType = detectedType,
            matchedKeyword = matchedKeyword,
        )
    }
}
