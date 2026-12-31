package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class FinanceBackupPayload(
    val activeMonth: String,
    val startDate: String?,
    val budgets: Map<String, Long>,
    val goals: List<SavingsGoal>,
    val transactions: List<FinanceTransaction>
)

object FinanceBackupHelper {
    fun buildCsv(transactions: List<FinanceTransaction>): String {
        val header = listOf(
            "Tanggal",
            "Jenis",
            "Kategori Utama",
            "Sub-Kategori",
            "Keterangan Transaksi",
            "Metode Bayar",
            "Nominal (Rp)",
            "Bulan (Otomatis)"
        )
        val rows = transactions
            .sortedBy { it.tanggal }
            .map { t ->
                listOf(
                    t.tanggal,
                    t.jenis,
                    t.kategori,
                    t.sub,
                    t.keterangan,
                    t.metode,
                    t.nominal.toString(),
                    FinanceFormat.getBulanLabel(t.tanggal)
                ).joinToString(",") { FinanceFormat.escapeCsvField(it) }
            }
        return "\uFEFF" + (listOf(header.joinToString(",") { FinanceFormat.escapeCsvField(it) }) + rows)
            .joinToString("\r\n")
    }

    fun buildJson(
        activeMonth: String,
        startDate: String?,
        budgets: Map<String, Long>,
        goals: List<SavingsGoal>,
        transactions: List<FinanceTransaction>
    ): String {
        val budgetsObj = JSONObject()
        budgets.forEach { (k, v) -> budgetsObj.put(k, v) }

        val goalsArr = JSONArray()
        goals.forEach { g ->
            goalsArr.put(
                JSONObject().apply {
                    put("id", g.id)
                    put("nama", g.nama)
                    put("keyword", g.keyword)
                    put("target", g.target)
                }
            )
        }

        val txArr = JSONArray()
        transactions.forEach { t ->
            txArr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("tanggal", t.tanggal)
                    put("jenis", t.jenis)
                    put("kategori", t.kategori)
                    put("sub", t.sub)
                    put("keterangan", t.keterangan)
                    put("metode", t.metode)
                    put("nominal", t.nominal)
                }
            )
        }

        return JSONObject().apply {
            put("activeMonth", activeMonth)
            if (!startDate.isNullOrBlank()) put("startDate", startDate) else put("startDate", JSONObject.NULL)
            put("budgets", budgetsObj)
            put("goals", goalsArr)
            put("transactions", txArr)
        }.toString(2)
    }

    fun parseJson(raw: String): Result<FinanceBackupPayload> = runCatching {
        val obj = JSONObject(raw)
        val budgetsObj = obj.optJSONObject("budgets")
            ?: throw IllegalArgumentException("Format JSON tidak memiliki data anggaran.")
        val goalsArr = obj.optJSONArray("goals")
            ?: throw IllegalArgumentException("Format JSON tidak memiliki data target tabungan.")
        val txArr = obj.optJSONArray("transactions")
            ?: throw IllegalArgumentException("Format JSON tidak memiliki data transaksi.")

        val budgets = mutableMapOf<String, Long>()
        budgetsObj.keys().forEach { key ->
            budgets[key] = budgetsObj.optLong(key, 0L)
        }

        val goals = (0 until goalsArr.length()).mapNotNull { i ->
            val g = goalsArr.optJSONObject(i) ?: return@mapNotNull null
            SavingsGoal(
                id = g.optString("id", "g_$i"),
                nama = g.optString("nama", ""),
                keyword = g.optString("keyword", ""),
                target = g.optLong("target", 1_000L)
            )
        }

        val transactions = (0 until txArr.length()).mapNotNull { i ->
            val t = txArr.optJSONObject(i) ?: return@mapNotNull null
            FinanceTransaction(
                id = t.optString("id", "tx_$i"),
                tanggal = t.optString("tanggal", ""),
                jenis = t.optString("jenis", FinanceConstants.JENIS_PENGELUARAN),
                kategori = t.optString("kategori", ""),
                sub = t.optString("sub", ""),
                keterangan = t.optString("keterangan", ""),
                metode = t.optString("metode", FinanceConstants.METODE_BAYAR[1]),
                nominal = t.optLong("nominal", 0L)
            )
        }

        val activeMonth = obj.optString("activeMonth", FinanceConstants.DEFAULT_ACTIVE_MONTH)
        val startDate = if (obj.isNull("startDate")) null else obj.optString("startDate").ifBlank { null }

        FinanceBackupPayload(
            activeMonth = activeMonth,
            startDate = startDate,
            budgets = budgets,
            goals = goals,
            transactions = transactions
        )
    }
}
