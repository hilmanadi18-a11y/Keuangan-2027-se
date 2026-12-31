package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class SyncState {
    SYNCED,
    SYNCING,
    OFFLINE,
    ERROR
}

data class SyncStatus(
    val state: SyncState = SyncState.SYNCING,
    val isOnline: Boolean = true,
    val hasPendingWrites: Boolean = false,
    val isFromCache: Boolean = false,
    val lastSyncedAt: Timestamp? = null,
    val detail: String = "Menyinkronkan..."
)

@Keep
@IgnoreExtraProperties
data class FinanceSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val activeMonth: String = FinanceConstants.DEFAULT_ACTIVE_MONTH,
    val startDate: String? = null,
    val seeded: Boolean = false,
    val customLabels: Map<String, String> = emptyMap(),
    val customTips: List<String> = emptyList(),
    val customMethods: List<String> = emptyList(),
    val customMonths: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AppTextConfig(
    val labels: Map<String, String> = emptyMap(),
    val tips: List<String> = FinanceConstants.FINANCIAL_TIPS,
    val methods: List<String> = FinanceConstants.METODE_BAYAR,
    val extraMonths: List<String> = emptyList()
) {
    fun text(key: String): String {
        val custom = labels[key]
        if (!custom.isNullOrBlank()) return custom
        return FinanceConstants.DEFAULT_TEXT_LABELS[key].orEmpty()
    }

    fun raw(key: String): String = labels[key].orEmpty()

    fun headerTitleWithYear(activeYear: String): String {
        val title = text(FinanceConstants.TextKeys.HEADER_TITLE)
        val yearOverride = labels[FinanceConstants.TextKeys.HEADER_YEAR]
        val yearToShow = if (yearOverride != null) yearOverride.trim() else activeYear
        return when {
            yearToShow.isBlank() -> title
            title.contains(yearToShow) -> title
            else -> "$title $yearToShow"
        }
    }

    fun headerSubtitle(startDate: String?): String {
        val override = labels[FinanceConstants.TextKeys.HEADER_DATE_OVERRIDE]
        if (!override.isNullOrBlank()) return override
        return if (!startDate.isNullOrBlank()) {
            "Mulai ${FinanceFormat.formatDateWithLabels(startDate, this)} · Otomatis"
        } else {
            text(FinanceConstants.TextKeys.HEADER_SUBTITLE)
        }
    }

    fun displayMonthShort(monthIdx: Int): String {
        if (monthIdx !in 0..11) return ""
        val custom = labels[FinanceConstants.TextKeys.monthShortKey(monthIdx)]
        if (!custom.isNullOrBlank()) return custom
        return FinanceConstants.MONTH_SHORT_ID[monthIdx]
    }

    fun displayMonth(monthKey: String): String {
        val exact = labels[FinanceConstants.TextKeys.monthOverrideKey(monthKey)]
        if (!exact.isNullOrBlank()) return exact
        val parts = monthKey.split("-")
        if (parts.size != 2) return monthKey
        val idx = FinanceConstants.MONTH_SHORT.indexOf(parts[0])
        return if (idx in 0..11) "${displayMonthShort(idx)}-${parts[1]}" else monthKey
    }

    fun tabLabel(tab: AppTab): String = when (tab) {
        AppTab.DASHBOARD -> text(FinanceConstants.TextKeys.TAB_DASHBOARD)
        AppTab.TRANSAKSI -> text(FinanceConstants.TextKeys.TAB_TRANSAKSI)
        AppTab.TAHUNAN -> text(FinanceConstants.TextKeys.TAB_TAHUNAN)
        AppTab.MASTER -> text(FinanceConstants.TextKeys.TAB_MASTER)
    }

    companion object {
        fun fromSettings(settings: FinanceSettings): AppTextConfig {
            val lbl = settings.customLabels
            val tipsList = if (lbl[FinanceConstants.TextKeys.TIPS_CUSTOMIZED] == "1") {
                settings.customTips
            } else {
                settings.customTips.ifEmpty { FinanceConstants.FINANCIAL_TIPS }
            }
            val methodsList = if (lbl[FinanceConstants.TextKeys.METHODS_CUSTOMIZED] == "1") {
                settings.customMethods
            } else {
                settings.customMethods.ifEmpty { FinanceConstants.METODE_BAYAR }
            }
            return AppTextConfig(
                labels = lbl,
                tips = tipsList,
                methods = methodsList,
                extraMonths = settings.customMonths
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FinanceTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tanggal: String = "",
    val jenis: String = FinanceConstants.JENIS_PENGELUARAN,
    val kategori: String = "",
    val sub: String = "",
    val keterangan: String = "",
    val metode: String = FinanceConstants.METODE_BAYAR[1],
    val nominal: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BudgetTarget(
    @DocumentId val id: String = "",
    val userId: String = "",
    val kategori: String = "",
    val target: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavingsGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nama: String = "",
    val keyword: String = "",
    val target: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinanceArchive(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val activeMonth: String = FinanceConstants.DEFAULT_ACTIVE_MONTH,
    val startDate: String? = null,
    val transactionCount: Long = 0L,
    val goalCount: Long = 0L,
    val totalPemasukan: Long = 0L,
    val totalPengeluaran: Long = 0L,
    val totalTabungan: Long = 0L,
    val budgets: Map<String, Long> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class BudgetRow(
    val name: String,
    val jenis: String,
    val target: Long,
    val real: Long,
    val selisih: Long,
    val ratio: Double,
    val status: String,
    val isEditable: Boolean = true
)

data class SubCategorySummary(
    val sub: String,
    val total: Long,
    val ratio: Double
)

data class AnnualRow(
    val month: String,
    val shortLabel: String,
    val income: Long,
    val expense: Long,
    val savings: Long,
    val cashflow: Long,
    val savingsRatio: Double,
    val status: String
)

data class GoalProgress(
    val goal: SavingsGoal,
    val terkumpul: Long,
    val kekurangan: Long,
    val ratio: Double,
    val status: String
)

enum class AppTab {
    DASHBOARD,
    TRANSAKSI,
    TAHUNAN,
    MASTER
}

enum class TxViewMode {
    CARD,
    TABLE
}

object FinanceFormat {
    private val idLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()

    fun formatRp(value: Long): String {
        val formatter = NumberFormat.getNumberInstance(idLocale)
        val formatted = formatter.format(abs(value))
        return if (value < 0) "-Rp $formatted" else "Rp $formatted"
    }

    fun formatRpShort(value: Long): String {
        val sign = if (value < 0) "-" else ""
        val absVal = abs(value).toDouble()
        return when {
            absVal >= 1_000_000.0 -> {
                val jt = absVal / 1_000_000.0
                val str = if (absVal % 1_000_000.0 == 0.0) {
                    jt.toLong().toString()
                } else {
                    String.format(Locale.US, "%.1f", jt).replace('.', ',')
                }
                "${sign}Rp $str jt"
            }
            absVal >= 1_000.0 -> {
                val rb = Math.round(absVal / 1_000.0)
                "${sign}Rp $rb rb"
            }
            else -> "${sign}Rp ${abs(value)}"
        }
    }

    fun formatChartAxis(value: Double): String {
        return when {
            value >= 1_000_000.0 -> {
                val v = value / 1_000_000.0
                if (v % 1.0 == 0.0) "${v.toInt()}jt" else String.format(Locale.US, "%.1fjt", v)
            }
            value >= 1_000.0 -> "${(value / 1_000.0).toInt()}rb"
            else -> value.toInt().toString()
        }
    }

    fun formatPct(ratio: Double): String {
        val safe = if (ratio.isFinite()) ratio else 0.0
        return String.format(Locale.US, "%.1f", safe * 100.0).replace('.', ',') + "%"
    }

    fun getBulanLabel(dateStr: String): String {
        val parts = dateStr.split("-")
        if (parts.size != 3) return ""
        val year = parts[0]
        val mIdx = parts[1].toIntOrNull()?.minus(1) ?: return ""
        if (mIdx !in 0..11 || year.length != 4) return ""
        return "${FinanceConstants.MONTH_SHORT[mIdx]}-$year"
    }

    fun getYearFromMonthLabel(monthLabel: String): String {
        return monthLabel.split("-").getOrNull(1)?.takeIf { it.length == 4 } ?: FinanceConstants.DEFAULT_YEAR
    }

    fun getMonthsForYear(year: String): List<String> =
        FinanceConstants.MONTH_SHORT.map { "$it-$year" }

    fun formatDateId(dateStr: String?): String {
        if (dateStr.isNullOrBlank()) return "-"
        val parts = dateStr.split("-")
        if (parts.size != 3) return dateStr
        val day = parts[2].toIntOrNull() ?: return dateStr
        val mIdx = parts[1].toIntOrNull()?.minus(1) ?: return dateStr
        val mLabel = FinanceConstants.MONTH_SHORT_ID.getOrNull(mIdx) ?: parts[1]
        return "$day $mLabel ${parts[0]}"
    }

    fun formatDateWithLabels(dateStr: String?, textConfig: AppTextConfig): String {
        if (dateStr.isNullOrBlank()) return "-"
        val parts = dateStr.split("-")
        if (parts.size != 3) return dateStr
        val day = parts[2].toIntOrNull() ?: return dateStr
        val mIdx = parts[1].toIntOrNull()?.minus(1) ?: return dateStr
        val mLabel = textConfig.displayMonthShort(mIdx).ifBlank { parts[1] }
        return "$day $mLabel ${parts[0]}"
    }

    fun formatTimestampId(ts: Timestamp?): String {
        if (ts == null) return "Baru saja"
        val cal = Calendar.getInstance().apply { time = ts.toDate() }
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val m = FinanceConstants.MONTH_SHORT_ID.getOrElse(cal.get(Calendar.MONTH)) { "" }
        val y = cal.get(Calendar.YEAR)
        val h = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
        val min = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
        return "$d $m $y · $h:$min"
    }

    fun todayIso(): String {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val d = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        return "$y-$m-$d"
    }

    fun defaultDateForMonth(activeMonth: String, startDate: String?): String {
        val today = todayIso()
        if (!startDate.isNullOrBlank() && getBulanLabel(startDate) == activeMonth) {
            return startDate
        }
        if (getBulanLabel(today) == activeMonth) return today
        val parts = activeMonth.split("-")
        val mIdx = FinanceConstants.MONTH_SHORT.indexOf(parts.getOrNull(0))
        val yr = parts.getOrNull(1) ?: FinanceConstants.DEFAULT_YEAR
        return if (mIdx in 0..11) {
            "$yr-${(mIdx + 1).toString().padStart(2, '0')}-01"
        } else {
            today
        }
    }

    fun isValidDateIso(dateStr: String): Boolean =
        Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateStr)

    fun escapeCsvField(value: String): String {
        return "\"${value.replace("\"", "\"\"")}\""
    }
}
