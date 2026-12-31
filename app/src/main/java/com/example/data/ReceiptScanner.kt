package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.content.FileProvider
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import kotlin.math.max

data class ScannedTransaction(
    val tanggal: String,
    val jenis: String,
    val kategori: String,
    val sub: String,
    val keterangan: String,
    val metode: String,
    val nominal: Long,
    val ringkasan: String,
    val keyakinan: String
)

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data class Analyzing(
        val preview: Bitmap?,
        val progressMessage: String = "Membaca nominal, tipe & kategori..."
    ) : ScanUiState
    data class Success(
        val result: ScannedTransaction,
        val preview: Bitmap?,
        val savedTxId: String? = null,
        val autoSaved: Boolean = false
    ) : ScanUiState
    data class Error(
        val message: String,
        val preview: Bitmap? = null
    ) : ScanUiState
}

object ReceiptScanner {

    private const val TAG = "ReceiptScanner"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L
    private const val MAX_IMAGE_DIM = 1280

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded"
    )

    private val allCategories: List<String> = FinanceConstants.MASTER_KATEGORI
        .map { it.kategori }
        .distinct()

    private val allSubCategories: List<String> = FinanceConstants.MASTER_KATEGORI
        .map { it.sub }
        .distinct()

    private val receiptSchema = Schema.obj(
        properties = mapOf(
            "isFinancialDocument" to Schema.boolean(
                description = "true jika gambar menampilkan struk, nota, bukti transfer, QRIS, mutasi, invoice, gaji, atau catatan nominal uang."
            ),
            "nominal" to Schema.integer(
                description = "Total akhir nominal transaksi dalam Rupiah (bilangan bulat positif tanpa titik/koma/simbol Rp, contoh: 45500)."
            ),
            "jenis" to Schema.enumeration(
                values = FinanceConstants.JENIS_LIST,
                description = "Jenis arus kas: Pemasukan (uang masuk/gaji/transfer masuk/fee/komisi), Pengeluaran (belanja/bayar/tagihan/transfer keluar), atau Investasi/Simpanan (tabungan/dana darurat/reksa dana/deposito/emas)."
            ),
            "kategori" to Schema.enumeration(
                values = allCategories,
                description = "Kategori utama yang paling sesuai dari daftar kategori aplikasi."
            ),
            "sub" to Schema.enumeration(
                values = allSubCategories,
                description = "Sub-kategori yang paling sesuai dan cocok dengan kategori utama."
            ),
            "metode" to Schema.string(
                description = "Metode pembayaran yang terdeteksi dari gambar (misal Transfer Bank, QRIS / E-Wallet, Tunai (Cash), Kartu Debit / Kredit, SPayLater / PayLater)."
            ),
            "tanggal" to Schema.string(
                description = "Tanggal transaksi berformat YYYY-MM-DD jika terlihat di gambar, atau string kosong jika tidak terlihat."
            ),
            "keterangan" to Schema.string(
                description = "Keterangan singkat dan jelas dalam Bahasa Indonesia (nama merchant/pengirim/keperluan, maksimal 80 karakter)."
            ),
            "ringkasan" to Schema.string(
                description = "Ringkasan 1 kalimat dalam Bahasa Indonesia mengenai apa yang terbaca pada foto/screenshot."
            ),
            "keyakinan" to Schema.enumeration(
                values = listOf("Tinggi", "Sedang", "Rendah"),
                description = "Tingkat keyakinan pembacaan nominal dan kategori."
            )
        ),
        optionalProperties = listOf("tanggal", "metode")
    )

    private fun buildSystemInstruction() = content {
        text(
            """
            Anda adalah asisten pencatatan keuangan Indonesia yang sangat teliti dalam membaca foto struk belanja, nota tulis tangan, bukti transfer bank (BCA, Mandiri, BRI, BNI, BSI, SeaBank, Jago, dll), screenshot e-wallet/QRIS (GoPay, OVO, DANA, ShopeePay), slip gaji, maupun tangkapan layar mutasi.

            Aturan wajib:
            1. Ambil TOTAL AKHIR transaksi (grand total / total bayar / jumlah transfer / nominal utama), bukan subtotal sebelum diskon, bukan uang tunai yang dibayarkan, dan bukan kembalian.
            2. Tentukan apakah transaksi adalah:
               - "Pemasukan": uang masuk, terima transfer, gaji, fee/bayaran proyek, komisi, cashback besar, refund.
               - "Investasi/Simpanan": setor tabungan, dana darurat, beli emas/reksa dana/saham/deposito.
               - "Pengeluaran": belanja, makan, kopi, bayar tagihan/listrik/internet, transfer keluar, cicilan, top-up biaya.
            3. Pilih "kategori" dan "sub" HANYA dari daftar valid berikut (pasangan harus sesuai):
               ${FinanceConstants.MASTER_KATEGORI.joinToString("\n") { "- [${it.jenis}] ${it.kategori} -> ${it.sub} (${it.contoh})" }}
            4. Format nominal sebagai bilangan bulat positif dalam Rupiah (tanpa Rp, titik, koma, atau desimal sen .00). Contoh: "Rp 1.250.000,00" -> 1250000.
            5. Jika tanggal terlihat, ubah ke YYYY-MM-DD (hati-hati format DD/MM/YYYY di Indonesia). Jika tidak terlihat, kembalikan "".
            6. Jika gambar tidak memuat nominal uang/transaksi yang jelas, set isFinancialDocument=false dan nominal=0.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = receiptSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = buildSystemInstruction()
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = buildSystemInstruction()
        )
    }

    fun createCameraOutputUri(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val file = File(dir, "scan_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return file to uri
    }

    suspend fun decodeAndScaleBitmap(context: Context, uri: Uri): Bitmap = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val w = info.size.width
                val h = info.size.height
                val largest = max(w, h)
                if (largest > MAX_IMAGE_DIM) {
                    val scale = MAX_IMAGE_DIM.toFloat() / largest.toFloat()
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1)
                    )
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false
            }
            decoded
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: error("Tidak dapat membuka file gambar.")

            var sampleSize = 1
            val maxRaw = max(bounds.outWidth, bounds.outHeight)
            while (maxRaw / sampleSize > MAX_IMAGE_DIM * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: error("Gagal membaca data gambar.")

            val largest = max(raw.width, raw.height)
            if (largest > MAX_IMAGE_DIM) {
                val scale = MAX_IMAGE_DIM.toFloat() / largest.toFloat()
                val matrix = Matrix().apply { postScale(scale, scale) }
                val scaled = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
                if (scaled != raw) raw.recycle()
                scaled
            } else {
                raw
            }
        }
    }

    suspend fun analyzeReceipt(
        bitmap: Bitmap,
        activeMonth: String,
        startDate: String?,
        paymentMethods: List<String>,
        onProgress: (String) -> Unit
    ): ScannedTransaction {
        val safeMethods = paymentMethods.ifEmpty { FinanceConstants.METODE_BAYAR }
        val defaultDate = FinanceFormat.defaultDateForMonth(activeMonth, startDate)

        val prompt = content {
            image(bitmap)
            text(
                """
                Baca gambar struk/bukti transaksi/screenshot ini dan ekstrak detail transaksi secara akurat.
                Daftar metode pembayaran tersedia: ${safeMethods.joinToString(", ")}.
                Tanggal default jika tanggal tidak terlihat di gambar: $defaultDate.
                Kembalikan hasil dalam format JSON sesuai skema.
                """.trimIndent()
            )
        }

        val jsonText = runWithFallback { model ->
            onProgress("Menganalisis nominal & kategori dari gambar...")
            val buffer = StringBuilder()
            var receivedFirstText = false
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    if (!receivedFirstText) {
                        receivedFirstText = true
                        onProgress("Menyusun tipe, kategori & nominal...")
                    }
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Respons pembacaan gambar kosong. Silakan coba lagi dengan foto yang lebih jelas.")
        }

        val obj = JSONObject(jsonText)
        val isFinancial = obj.optBoolean("isFinancialDocument", false)
        val nominal = obj.optLong("nominal", 0L).coerceAtLeast(0L)
        val ringkasan = obj.optString("ringkasan").trim()

        if (!isFinancial || nominal <= 0L) {
            throw IllegalArgumentException(
                ringkasan.ifBlank {
                    "Nominal transaksi tidak terdeteksi dengan jelas pada gambar. Coba foto ulang dengan pencahayaan lebih terang atau pilih screenshot yang menampilkan total bayar."
                }
            )
        }

        val rawJenis = obj.optString("jenis").trim()
        val rawKat = obj.optString("kategori").trim()
        val rawSub = obj.optString("sub").trim()
        val (jenis, kategori, sub) = normalizeTaxonomy(rawJenis, rawKat, rawSub)

        val rawDate = obj.optString("tanggal").trim()
        val tanggal = if (FinanceFormat.isValidDateIso(rawDate)) rawDate else defaultDate

        val rawMethod = obj.optString("metode").trim()
        val metode = safeMethods.firstOrNull { it.equals(rawMethod, ignoreCase = true) }
            ?: safeMethods.firstOrNull {
                rawMethod.contains(it.substringBefore(" "), ignoreCase = true) ||
                    it.contains(rawMethod.substringBefore(" "), ignoreCase = true)
            }
            ?: safeMethods.first()

        val keterangan = obj.optString("keterangan").trim()
            .ifBlank { sub }
            .take(200)

        val keyakinan = obj.optString("keyakinan").trim()
            .takeIf { it in listOf("Tinggi", "Sedang", "Rendah") }
            ?: "Sedang"

        return ScannedTransaction(
            tanggal = tanggal,
            jenis = jenis,
            kategori = kategori,
            sub = sub,
            keterangan = keterangan,
            metode = metode,
            nominal = nominal,
            ringkasan = ringkasan.ifBlank { "Terdeteksi $jenis · $sub (${FinanceFormat.formatRp(nominal)})" },
            keyakinan = keyakinan
        )
    }

    private fun normalizeTaxonomy(
        rawJenis: String,
        rawKategori: String,
        rawSub: String
    ): Triple<String, String, String> {
        val exactSub = FinanceConstants.MASTER_KATEGORI.firstOrNull {
            it.sub.equals(rawSub, ignoreCase = true)
        }
        if (exactSub != null) {
            return Triple(exactSub.jenis, exactSub.kategori, exactSub.sub)
        }

        val exactKat = FinanceConstants.MASTER_KATEGORI.firstOrNull {
            it.kategori.equals(rawKategori, ignoreCase = true)
        }
        if (exactKat != null) {
            return Triple(exactKat.jenis, exactKat.kategori, exactKat.sub)
        }

        val safeJenis = if (rawJenis in FinanceConstants.JENIS_LIST) {
            rawJenis
        } else {
            FinanceConstants.JENIS_PENGELUARAN
        }
        val fallbackItem = FinanceConstants.MASTER_KATEGORI.first { it.jenis == safeJenis }
        return Triple(fallbackItem.jenis, fallbackItem.kategori, fallbackItem.sub)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary vision model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary vision model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}
