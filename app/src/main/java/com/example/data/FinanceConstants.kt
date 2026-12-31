package com.example.data

data class MasterKategoriItem(
    val kategori: String,
    val sub: String,
    val jenis: String,
    val contoh: String
)

data class SeedTransaction(
    val id: String,
    val tanggal: String,
    val jenis: String,
    val kategori: String,
    val sub: String,
    val keterangan: String,
    val metode: String,
    val nominal: Long
)

data class SeedGoal(
    val id: String,
    val nama: String,
    val keyword: String,
    val target: Long
)

object FinanceConstants {
    const val DEFAULT_YEAR = "2027"
    const val DEFAULT_ACTIVE_MONTH = "Jan-2027"
    val BUILT_IN_YEARS = listOf("2026", "2027")

    const val JENIS_PEMASUKAN = "Pemasukan"
    const val JENIS_PENGELUARAN = "Pengeluaran"
    const val JENIS_INVESTASI = "Investasi/Simpanan"

    val JENIS_LIST = listOf(JENIS_PEMASUKAN, JENIS_PENGELUARAN, JENIS_INVESTASI)

    val MONTH_SHORT = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    val MONTH_SHORT_ID = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )

    val INCOME_CATEGORIES = listOf(
        "Gaji / Pemasukan Utama",
        "Pendapatan Sampingan / Freelance"
    )

    val OUTCOME_CATEGORIES = listOf(
        "Kebutuhan Pokok" to JENIS_PENGELUARAN,
        "Keinginan & Gaya Hidup" to JENIS_PENGELUARAN,
        "Tabungan & Dana Darurat" to JENIS_INVESTASI,
        "Cicilan / Kewajiban Bulanan" to JENIS_PENGELUARAN
    )

    val CATEGORY_SAVINGS = "Tabungan & Dana Darurat"

    val BUDGET_SLUGS: Map<String, String> = mapOf(
        "Gaji / Pemasukan Utama" to "gaji_utama",
        "Pendapatan Sampingan / Freelance" to "pendapatan_sampingan",
        "Kebutuhan Pokok" to "kebutuhan_pokok",
        "Keinginan & Gaya Hidup" to "keinginan_gaya_hidup",
        "Tabungan & Dana Darurat" to "tabungan_dana_darurat",
        "Cicilan / Kewajiban Bulanan" to "cicilan_kewajiban"
    )

    val SLUG_TO_CATEGORY: Map<String, String> = BUDGET_SLUGS.entries.associate { (k, v) -> v to k }

    fun slugForCategory(kategori: String): String {
        return BUDGET_SLUGS[kategori] ?: kategori
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(64)
            .ifBlank { "kategori" }
    }

    val MASTER_KATEGORI = listOf(
        MasterKategoriItem("Gaji / Pemasukan Utama", "Gaji Bulanan", JENIS_PEMASUKAN, "Gaji pokok, tunjangan tetap bulanan."),
        MasterKategoriItem("Pendapatan Sampingan / Freelance", "Jasa Foto & Editing", JENIS_PEMASUKAN, "Proyek fotografi, retouching, jasa desain/konten."),
        MasterKategoriItem("Pendapatan Sampingan / Freelance", "Affiliate & Komisi Digital", JENIS_PEMASUKAN, "Komisi affiliate, penjualan produk digital."),
        MasterKategoriItem("Kebutuhan Pokok", "Makan & Minum Harian", JENIS_PENGELUARAN, "Bahan masakan, lauk harian, air galon, gas, makan siang kerja."),
        MasterKategoriItem("Kebutuhan Pokok", "Transportasi & Kendaraan", JENIS_PENGELUARAN, "Bensin (BBM), parkir, servis rutin, ganti oli."),
        MasterKategoriItem("Kebutuhan Pokok", "Tagihan & Utilitas", JENIS_PENGELUARAN, "Token/tagihan listrik, air PDAM, internet, paket data seluler."),
        MasterKategoriItem("Kebutuhan Pokok", "Kebutuhan Rumah & Kebersihan", JENIS_PENGELUARAN, "Sabun, deterjen, perlengkapan mandi, kebutuhan rumah esensial."),
        MasterKategoriItem("Kebutuhan Pokok", "Kesehatan & Obat Dasar", JENIS_PENGELUARAN, "Vitamin, obat ringan, pemeriksaan kesehatan rutin."),
        MasterKategoriItem("Keinginan & Gaya Hidup", "Jajan, Kopi & Makan di Luar", JENIS_PENGELUARAN, "Nongkrong, pesan antar makanan, kopi, camilan non-esensial."),
        MasterKategoriItem("Keinginan & Gaya Hidup", "Hiburan & Langganan Digital", JENIS_PENGELUARAN, "Game, top-up, langganan streaming, bioskop, hobi."),
        MasterKategoriItem("Keinginan & Gaya Hidup", "Belanja Pribadi & Penampilan", JENIS_PENGELUARAN, "Pakaian, aksesori, skincare, barang wishlist."),
        MasterKategoriItem("Keinginan & Gaya Hidup", "Sosial & Hadiah", JENIS_PENGELUARAN, "Traktir, kado, sumbangan acara, kondangan."),
        MasterKategoriItem("Cicilan / Kewajiban Bulanan", "Cicilan PayLater / Kredit", JENIS_PENGELUARAN, "Tagihan SPayLater, cicilan elektronik, kartu kredit."),
        MasterKategoriItem("Cicilan / Kewajiban Bulanan", "Sewa Tempat & Iuran Wajib", JENIS_PENGELUARAN, "Sewa kos/kontrakan, iuran lingkungan/keamanan, pajak rutin."),
        MasterKategoriItem("Cicilan / Kewajiban Bulanan", "Asuransi & Proteksi", JENIS_PENGELUARAN, "Iuran BPJS mandiri, asuransi jiwa/kendaraan."),
        MasterKategoriItem("Tabungan & Dana Darurat", "Dana Darurat", JENIS_INVESTASI, "Setoran dana cadangan likuid (tidak untuk belanja)."),
        MasterKategoriItem("Tabungan & Dana Darurat", "Tabungan Tujuan Khusus", JENIS_INVESTASI, "Dana upgrade peralatan kerja, dana liburan, dana cadangan."),
        MasterKategoriItem("Tabungan & Dana Darurat", "Investasi", JENIS_INVESTASI, "Reksa dana, deposito jangka pendek, emas.")
    )

    val METODE_BAYAR = listOf(
        "Transfer Bank",
        "QRIS / E-Wallet",
        "Tunai (Cash)",
        "Kartu Debit / Kredit",
        "SPayLater / PayLater"
    )

    val EXPENSE_SUBCATS_ORDER = listOf(
        "Makan & Minum Harian",
        "Transportasi & Kendaraan",
        "Tagihan & Utilitas",
        "Kebutuhan Rumah & Kebersihan",
        "Kesehatan & Obat Dasar",
        "Jajan, Kopi & Makan di Luar",
        "Hiburan & Langganan Digital",
        "Belanja Pribadi & Penampilan",
        "Sosial & Hadiah",
        "Cicilan PayLater / Kredit",
        "Sewa Tempat & Iuran Wajib",
        "Asuransi & Proteksi"
    )

    val FINANCIAL_TIPS = listOf(
        "1. Alokasi Ideal (50/20/20/10): Gunakan 50% Kebutuhan Pokok, 20% Tabungan/Dana Darurat (sisihkan di awal bulan), 20% Keinginan, dan maksimal 10% Cicilan.",
        "2. Zona HIJAU (<85%): Arus kas sehat. Sisa anggaran di akhir bulan dapat dialihkan untuk mempercepat target Dana Darurat atau Tabungan Tujuan Khusus.",
        "3. Zona KUNING (85% - 100%): Mendekati batas limit. Rem pengeluaran non-esensial di kategori terkait hingga pergantian bulan agar tidak tembus ke zona merah.",
        "4. Zona MERAH (>100% - Overbudget): Lakukan evaluasi mingguan setiap hari Minggu. Tutup defisit dari pos 'Keinginan' bulan berikutnya—jangan mengambil Dana Darurat.",
        "5. Pemisahan Rekening: Pisahkan rekening operasional harian (QRIS/E-Wallet) dengan rekening tabungan agar batas belanja bulanan terkunci secara alami."
    )

    val DEFAULT_BUDGETS: Map<String, Long> = mapOf(
        "Gaji / Pemasukan Utama" to 4_500_000L,
        "Pendapatan Sampingan / Freelance" to 1_500_000L,
        "Kebutuhan Pokok" to 3_000_000L,
        "Keinginan & Gaya Hidup" to 1_200_000L,
        "Tabungan & Dana Darurat" to 1_200_000L,
        "Cicilan / Kewajiban Bulanan" to 600_000L
    )

    val DEFAULT_GOALS = listOf(
        SeedGoal("g1", "Dana Darurat (6x Pengeluaran)", "Dana Darurat", 18_000_000L),
        SeedGoal("g2", "Upgrade Gear / Peralatan Kerja", "Upgrade Gear", 5_000_000L),
        SeedGoal("g3", "Dana Cadangan / Liburan", "Liburan", 3_000_000L)
    )

    val DEFAULT_TRANSACTIONS = listOf(
        SeedTransaction("t1", "2026-01-02", JENIS_PEMASUKAN, "Gaji / Pemasukan Utama", "Gaji Bulanan", "Gaji bulan Januari", "Transfer Bank", 4_500_000L),
        SeedTransaction("t2", "2026-01-03", JENIS_INVESTASI, "Tabungan & Dana Darurat", "Dana Darurat", "Setor Dana Darurat Jan", "Transfer Bank", 800_000L),
        SeedTransaction("t3", "2026-01-03", JENIS_INVESTASI, "Tabungan & Dana Darurat", "Tabungan Tujuan Khusus", "Tabungan Upgrade Gear Jan", "Transfer Bank", 400_000L),
        SeedTransaction("t4", "2026-01-10", JENIS_PENGELUARAN, "Kebutuhan Pokok", "Makan & Minum Harian", "Belanja kebutuhan makan & dapur", "QRIS / E-Wallet", 2_750_000L),
        SeedTransaction("t5", "2026-01-15", JENIS_PENGELUARAN, "Keinginan & Gaya Hidup", "Jajan, Kopi & Makan di Luar", "Hiburan & makan luar Januari", "QRIS / E-Wallet", 1_100_000L),
        SeedTransaction("t6", "2026-01-20", JENIS_PENGELUARAN, "Cicilan / Kewajiban Bulanan", "Cicilan PayLater / Kredit", "Tagihan bulanan Januari", "QRIS / E-Wallet", 550_000L),
        SeedTransaction("t7", "2026-01-25", JENIS_PEMASUKAN, "Pendapatan Sampingan / Freelance", "Jasa Foto & Editing", "Fee proyek foto & edit Jan", "Transfer Bank", 1_500_000L),

        SeedTransaction("t8", "2026-02-02", JENIS_PEMASUKAN, "Gaji / Pemasukan Utama", "Gaji Bulanan", "Gaji bulan Februari", "Transfer Bank", 4_500_000L),
        SeedTransaction("t9", "2026-02-04", JENIS_INVESTASI, "Tabungan & Dana Darurat", "Dana Darurat", "Setor Dana Darurat Feb", "Transfer Bank", 800_000L),
        SeedTransaction("t10", "2026-02-04", JENIS_INVESTASI, "Tabungan & Dana Darurat", "Tabungan Tujuan Khusus", "Tabungan Upgrade Gear Feb", "Transfer Bank", 400_000L),
        SeedTransaction("t11", "2026-02-12", JENIS_PENGELUARAN, "Kebutuhan Pokok", "Tagihan & Utilitas", "Belanja pokok & utilitas Feb", "Transfer Bank", 2_900_000L),
        SeedTransaction("t12", "2026-02-18", JENIS_PENGELUARAN, "Keinginan & Gaya Hidup", "Belanja Pribadi & Penampilan", "Belanja pribadi & nongkrong Feb", "QRIS / E-Wallet", 1_250_000L),
        SeedTransaction("t13", "2026-02-22", JENIS_PENGELUARAN, "Cicilan / Kewajiban Bulanan", "Cicilan PayLater / Kredit", "Tagihan bulanan Februari", "QRIS / E-Wallet", 550_000L),
        SeedTransaction("t14", "2026-02-26", JENIS_PEMASUKAN, "Pendapatan Sampingan / Freelance", "Affiliate & Komisi Digital", "Komisi affiliate Feb", "Transfer Bank", 1_650_000L),

        SeedTransaction("t15", "2026-12-01", JENIS_PEMASUKAN, "Gaji / Pemasukan Utama", "Gaji Bulanan", "Gaji bulan Desember 2026", "Transfer Bank", 4_500_000L),
        SeedTransaction("t16", "2026-12-02", JENIS_INVESTASI, "Tabungan & Dana Darurat", "Dana Darurat", "Setor Dana Darurat Desember", "Transfer Bank", 800_000L),
        SeedTransaction("t17", "2026-12-02", JENIS_INVESTASI, "Tabungan & Dana Darurat", "Tabungan Tujuan Khusus", "Tabungan Upgrade Gear Desember", "Transfer Bank", 400_000L),
        SeedTransaction("t18", "2026-12-03", JENIS_PENGELUARAN, "Kebutuhan Pokok", "Makan & Minum Harian", "Belanja bahan masakan, beras & galon", "QRIS / E-Wallet", 1_650_000L),
        SeedTransaction("t19", "2026-12-04", JENIS_PENGELUARAN, "Kebutuhan Pokok", "Tagihan & Utilitas", "Listrik, internet & paket data bulanan", "Transfer Bank", 750_000L),
        SeedTransaction("t20", "2026-12-05", JENIS_PENGELUARAN, "Kebutuhan Pokok", "Transportasi & Kendaraan", "BBM & servis rutin motor", "Tunai (Cash)", 450_000L),
        SeedTransaction("t21", "2026-12-06", JENIS_PEMASUKAN, "Pendapatan Sampingan / Freelance", "Jasa Foto & Editing", "Pelunasan jasa foto & retouching klien", "Transfer Bank", 1_200_000L),
        SeedTransaction("t22", "2026-12-07", JENIS_PENGELUARAN, "Keinginan & Gaya Hidup", "Jajan, Kopi & Makan di Luar", "Nongkrong & makan di luar akhir pekan", "QRIS / E-Wallet", 780_000L),
        SeedTransaction("t23", "2026-12-08", JENIS_PENGELUARAN, "Keinginan & Gaya Hidup", "Hiburan & Langganan Digital", "Langganan aplikasi & hiburan digital", "QRIS / E-Wallet", 600_000L),
        SeedTransaction("t24", "2026-12-09", JENIS_PENGELUARAN, "Cicilan / Kewajiban Bulanan", "Cicilan PayLater / Kredit", "Pembayaran tagihan SPayLater bulanan", "SPayLater / PayLater", 550_000L),
        SeedTransaction("t25", "2026-12-10", JENIS_PEMASUKAN, "Pendapatan Sampingan / Freelance", "Affiliate & Komisi Digital", "Pencairan komisi konten affiliate", "Transfer Bank", 550_000L)
    )

    fun categoriesForJenis(jenis: String): List<String> =
        MASTER_KATEGORI.filter { it.jenis == jenis }.map { it.kategori }.distinct()

    fun subCategoriesFor(kategori: String): List<String> =
        MASTER_KATEGORI.filter { it.kategori == kategori }.map { it.sub }

    object TextKeys {
        // Header & Tanggal
        const val HEADER_TITLE = "header_title"
        const val HEADER_YEAR = "header_year"
        const val HEADER_SUBTITLE = "header_subtitle"
        const val HEADER_DATE_OVERRIDE = "header_date_override"

        // Tab Navigasi
        const val TAB_DASHBOARD = "tab_dashboard"
        const val TAB_TRANSAKSI = "tab_transaksi"
        const val TAB_TAHUNAN = "tab_tahunan"
        const val TAB_MASTER = "tab_master"

        // Dashboard
        const val KPI_INCOME = "kpi_income"
        const val KPI_OUTCOME = "kpi_outcome"
        const val KPI_SAVINGS = "kpi_savings"
        const val KPI_CASHFLOW = "kpi_cashflow"
        const val DASH_BUDGET_TITLE = "dash_budget_title"
        const val DASH_BUDGET_SUBTITLE = "dash_budget_subtitle"
        const val DASH_CHART_TITLE = "dash_chart_title"
        const val DASH_CHART_SUBTITLE = "dash_chart_subtitle"
        const val DASH_ZONE_TITLE = "dash_zone_title"
        const val DASH_ZONE_NOTE = "dash_zone_note"
        const val DASH_SUBCAT_TITLE = "dash_subcat_title"
        const val DASH_SUBCAT_SUBTITLE = "dash_subcat_subtitle"

        // Transaksi
        const val TX_SEARCH_HINT = "tx_search_hint"
        const val TX_ADD_BUTTON = "tx_add_button"
        const val TX_FILTER_ALL_JENIS = "tx_filter_all_jenis"
        const val TX_FILTER_ALL_BULAN = "tx_filter_all_bulan"
        const val TX_MODE_CARD = "tx_mode_card"
        const val TX_MODE_TABLE = "tx_mode_table"
        const val TX_EMPTY_TITLE = "tx_empty_title"

        // Tahunan
        const val ANN_KPI_INCOME = "ann_kpi_income"
        const val ANN_KPI_EXPENSE = "ann_kpi_expense"
        const val ANN_KPI_SAVINGS = "ann_kpi_savings"
        const val ANN_KPI_CASHFLOW = "ann_kpi_cashflow"
        const val ANN_CHART_TITLE = "ann_chart_title"
        const val ANN_CHART_SUBTITLE = "ann_chart_subtitle"
        const val ANN_TABLE_TITLE = "ann_table_title"
        const val ANN_TABLE_SUBTITLE = "ann_table_subtitle"
        const val ANN_GOALS_TITLE = "ann_goals_title"
        const val ANN_GOALS_SUBTITLE = "ann_goals_subtitle"
        const val ANN_ADD_GOAL_BTN = "ann_add_goal_btn"

        // Master
        const val MASTER_TIPS_TITLE = "master_tips_title"
        const val MASTER_METHODS_TITLE = "master_methods_title"
        const val MASTER_CAT_TITLE = "master_cat_title"
        const val MASTER_CAT_SUBTITLE = "master_cat_subtitle"

        // Flags
        const val TIPS_CUSTOMIZED = "tips_customized"
        const val METHODS_CUSTOMIZED = "methods_customized"

        fun monthShortKey(index: Int): String = "month_short_$index"
        fun monthOverrideKey(monthKey: String): String = "m_$monthKey"
    }

    val DEFAULT_TEXT_LABELS: Map<String, String> = mapOf(
        TextKeys.HEADER_TITLE to "Keuangan",
        TextKeys.HEADER_YEAR to "2027",
        TextKeys.HEADER_SUBTITLE to "Spreadsheet Mobile · Otomatis",
        TextKeys.HEADER_DATE_OVERRIDE to "",

        TextKeys.TAB_DASHBOARD to "Dashboard",
        TextKeys.TAB_TRANSAKSI to "Transaksi",
        TextKeys.TAB_TAHUNAN to "Tahunan",
        TextKeys.TAB_MASTER to "Master",

        TextKeys.KPI_INCOME to "Pemasukan",
        TextKeys.KPI_OUTCOME to "Total Alokasi",
        TextKeys.KPI_SAVINGS to "Tabungan",
        TextKeys.KPI_CASHFLOW to "Sisa Cashflow",
        TextKeys.DASH_BUDGET_TITLE to "Anggaran vs Realisasi",
        TextKeys.DASH_BUDGET_SUBTITLE to "Hijau (<85%) · Kuning (85–100%) · Merah (>100%). Ketuk nominal target untuk ubah.",
        TextKeys.DASH_CHART_TITLE to "Grafik Target vs Realisasi",
        TextKeys.DASH_CHART_SUBTITLE to "Alokasi & Pemasukan",
        TextKeys.DASH_ZONE_TITLE to "Zona Indikator Pengeluaran",
        TextKeys.DASH_ZONE_NOTE to "*Indikator otomatis dihitung dari transaksi pada periode bulan aktif.",
        TextKeys.DASH_SUBCAT_TITLE to "Ringkasan Sub-Kategori Pengeluaran",
        TextKeys.DASH_SUBCAT_SUBTITLE to "Distribusi belanja bulan aktif per pos sub-kategori",

        TextKeys.TX_SEARCH_HINT to "Cari keterangan, kategori, metode...",
        TextKeys.TX_ADD_BUTTON to "Tambah",
        TextKeys.TX_FILTER_ALL_JENIS to "Semua Jenis",
        TextKeys.TX_FILTER_ALL_BULAN to "Semua Bulan",
        TextKeys.TX_MODE_CARD to "Kartu",
        TextKeys.TX_MODE_TABLE to "Tabel",
        TextKeys.TX_EMPTY_TITLE to "Tidak ada transaksi ditemukan",

        TextKeys.ANN_KPI_INCOME to "Total Pemasukan",
        TextKeys.ANN_KPI_EXPENSE to "Total Pengeluaran",
        TextKeys.ANN_KPI_SAVINGS to "Total Tabungan",
        TextKeys.ANN_KPI_CASHFLOW to "Sisa Cashflow",
        TextKeys.ANN_CHART_TITLE to "Arus Kas 12 Bulan",
        TextKeys.ANN_CHART_SUBTITLE to "Perbandingan Pemasukan, Pengeluaran, dan Tabungan/Investasi",
        TextKeys.ANN_TABLE_TITLE to "Tabel Rekap Keuangan Tahunan",
        TextKeys.ANN_TABLE_SUBTITLE to "Akumulasi otomatis 12 bulan. Ketuk baris bulan untuk membuka Dashboard bulan tersebut.",
        TextKeys.ANN_GOALS_TITLE to "Pelacak Target Tabungan",
        TextKeys.ANN_GOALS_SUBTITLE to "Otomatis dari keterangan transaksi jenis Investasi/Simpanan",
        TextKeys.ANN_ADD_GOAL_BTN to "Target",

        TextKeys.MASTER_TIPS_TITLE to "Saran Pengelolaan Keuangan (50/20/20/10)",
        TextKeys.MASTER_METHODS_TITLE to "Metode Pembayaran",
        TextKeys.MASTER_CAT_TITLE to "Master Kategori & Sub-Kategori",
        TextKeys.MASTER_CAT_SUBTITLE to "Referensi dropdown otomatis pada form pencatatan transaksi"
    )
}
