package com.billlocket.app.perf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.system.Os
import androidx.sqlite.db.SupportSQLiteDatabase
import com.billlocket.app.data.local.DatabaseInitializer
import com.billlocket.app.domain.model.BuiltInCategoryIds
import com.billlocket.app.domain.model.OwnedMediaReference
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Deterministic perf dataset for docs/04-do-luong/21-PERFORMANCE-MEASUREMENT-PLAN.md (D1/D2/D3).
 *
 * Writes straight through SQLite (same tables, triggers and FTS rows the repository writes) so
 * 50k rows seed in seconds. Same [PerfSeedSpec] => byte-identical rows on every run.
 */
data class PerfSeedSpec(
    val count: Int,
    val seed: Long = 42L,
    val months: Int = defaultMonths(count),
    val imageRatio: Double = 0.30,
    val locationRatio: Double = 0.50,
    /** Fixed "now" so occurred_at values do not drift between runs. 0 = use wall clock (truncated to day). */
    val anchorEpochMillis: Long = 0L,
) {
    init {
        require(count in 0..200_000) { "count out of range" }
        require(months in 1..240) { "months out of range" }
    }

    val markerKey: String get() = "v$VERSION:$count:$seed:$months:$imageRatio:$locationRatio"

    companion object {
        const val VERSION = 2

        /** Heavy personal logger (~9/day): history grows in years, monthly density stays realistic. */
        const val HEAVY_USER_PER_MONTH = 280

        fun defaultMonths(count: Int) =
            if (count <= 1_000) 12
            else ((count + HEAVY_USER_PER_MONTH - 1) / HEAVY_USER_PER_MONTH).coerceIn(12, 240)
    }
}

data class PerfSeedResult(val transactions: Int, val images: Int, val elapsedMillis: Long, val skipped: Boolean)

class PerfDatasetGenerator(
    /** `filesDir` of the app, or null to insert image rows without creating files (pure DB timing). */
    private val filesDir: File?,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    /** Deletes every transaction (+ images, FTS rows) and the perf image files. Accounts/categories stay. */
    fun wipe(db: SupportSQLiteDatabase) {
        db.beginTransaction()
        try {
            db.execSQL("DELETE FROM transaction_search")
            db.execSQL("DELETE FROM transaction_images")
            db.execSQL("DELETE FROM transactions")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        mediaDir()?.listFiles { file -> file.name.startsWith(FILE_PREFIX) }?.forEach { it.delete() }
    }

    fun seed(db: SupportSQLiteDatabase, spec: PerfSeedSpec, onProgress: (Int) -> Unit = {}): PerfSeedResult {
        val started = System.nanoTime()
        wipe(db)
        ensureAccounts(db)
        val templates = filesDir?.let { prepareTemplates(File(it, "perf-templates")) }.orEmpty()
        mediaDir()?.mkdirs()

        val random = Random(spec.seed)
        val anchor = if (spec.anchorEpochMillis > 0) spec.anchorEpochMillis else endOfToday()
        val spanMillis = spec.months * 30L * DAY_MILLIS
        val txStatement = db.compileStatement(
            """
            INSERT INTO transactions (id, type, amount_minor, currency_code, category_id, account_id, note,
              occurred_at, local_date_epoch_day, zone_id, created_at, updated_at, deleted_at)
            VALUES (?, ?, ?, 'VND', ?, ?, ?, ?, ?, ?, ?, ?, NULL)
            """.trimIndent(),
        )
        val imageStatement = db.compileStatement(
            """
            INSERT INTO transaction_images (id, transaction_id, content_uri, position, mime_type, width_px, height_px,
              size_bytes, captured_at, latitude, longitude, accuracy_meters, place_name, location_source,
              location_confirmed_at, created_at, updated_at)
            VALUES (?, ?, ?, ?, 'image/jpeg', ?, ?, ?, ?, ?, ?, ?, NULL, ?, ?, ?, ?)
            """.trimIndent(),
        )
        val searchStatement = db.compileStatement("INSERT INTO transaction_search (transaction_id, note) VALUES (?, ?)")

        var imageCount = 0
        var written = 0
        while (written < spec.count) {
            val chunkEnd = minOf(spec.count, written + CHUNK)
            db.beginTransaction()
            try {
                for (index in written until chunkEnd) {
                    val income = random.nextDouble() < INCOME_RATIO
                    val transactionId = uuid(random)
                    val occurredAt = anchor - (random.nextDouble() * spanMillis).toLong()
                    val epochDay = Instant.ofEpochMilli(occurredAt).atZone(zone).toLocalDate().toEpochDay()
                    val note = if (random.nextDouble() < NOTE_RATIO) NOTES[random.nextInt(NOTES.size)] else null
                    txStatement.clearBindings()
                    txStatement.bindString(1, transactionId)
                    txStatement.bindString(2, if (income) "INCOME" else "EXPENSE")
                    txStatement.bindLong(3, amount(random, income))
                    txStatement.bindString(4, if (income) INCOME_CATEGORIES.pick(random) else EXPENSE_CATEGORIES.pick(random))
                    txStatement.bindString(5, ACCOUNTS.pick(random))
                    if (note == null) txStatement.bindNull(6) else txStatement.bindString(6, note)
                    txStatement.bindLong(7, occurredAt)
                    txStatement.bindLong(8, epochDay)
                    txStatement.bindString(9, zone.id)
                    txStatement.bindLong(10, occurredAt)
                    txStatement.bindLong(11, occurredAt)
                    txStatement.executeInsert()

                    searchStatement.clearBindings()
                    searchStatement.bindString(1, transactionId)
                    searchStatement.bindString(2, com.billlocket.app.data.local.SearchText.normalize(note))
                    searchStatement.executeInsert()

                    if (random.nextDouble() < spec.imageRatio) {
                        val images = 1 + random.nextInt(3)
                        repeat(images) { position ->
                            val fileId = FILE_PREFIX + uuid(random).replace("-", "")
                            val template = if (templates.isEmpty()) null else templates[random.nextInt(templates.size)]
                            template?.let { link(it, File(mediaDir(), "$fileId.jpg")) }
                            imageStatement.clearBindings()
                            imageStatement.bindString(1, uuid(random))
                            imageStatement.bindString(2, transactionId)
                            imageStatement.bindString(3, OwnedMediaReference.uri(fileId))
                            imageStatement.bindLong(4, position.toLong())
                            imageStatement.bindLong(5, TEMPLATE_WIDTH.toLong())
                            imageStatement.bindLong(6, TEMPLATE_HEIGHT.toLong())
                            imageStatement.bindLong(7, template?.length() ?: 0L)
                            imageStatement.bindLong(8, occurredAt)
                            if (random.nextDouble() < spec.locationRatio) {
                                val city = CITIES[random.nextInt(CITIES.size)]
                                imageStatement.bindDouble(9, city.first + (random.nextDouble() - 0.5) * 0.3)
                                imageStatement.bindDouble(10, city.second + (random.nextDouble() - 0.5) * 0.3)
                                imageStatement.bindDouble(11, 12.0)
                                imageStatement.bindString(12, "EXIF")
                                imageStatement.bindLong(13, occurredAt)
                            } else {
                                imageStatement.bindNull(9)
                                imageStatement.bindNull(10)
                                imageStatement.bindNull(11)
                                imageStatement.bindNull(12)
                                imageStatement.bindNull(13)
                            }
                            imageStatement.bindLong(14, occurredAt)
                            imageStatement.bindLong(15, occurredAt)
                            imageStatement.executeInsert()
                            imageCount++
                        }
                    }
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            written = chunkEnd
            onProgress(written)
        }
        txStatement.close()
        imageStatement.close()
        searchStatement.close()
        return PerfSeedResult(written, imageCount, (System.nanoTime() - started) / 1_000_000, skipped = false)
    }

    private fun mediaDir(): File? = filesDir?.let { File(it, "media/images") }

    private fun ensureAccounts(db: SupportSQLiteDatabase) {
        listOf(
            arrayOf(BANK_ACCOUNT_ID, "Perf Ngân hàng", "perf ngân hàng", "BANK"),
            arrayOf(WALLET_ACCOUNT_ID, "Perf Ví điện tử", "perf ví điện tử", "EWALLET"),
        ).forEachIndexed { index, (id, name, normalized, type) ->
            db.execSQL(
                """
                INSERT OR IGNORE INTO accounts
                  (id, name, normalized_name, type, opening_balance_minor, currency_code, sort_order, is_archived, created_at, updated_at)
                VALUES (?, ?, ?, ?, 0, 'VND', ?, 0, 0, 0)
                """.trimIndent(),
                arrayOf(id, name, normalized, type, 90 + index),
            )
        }
    }

    /** A handful of real JPEGs (~phone-photo resolution) so thumbnails cost a real decode. */
    private fun prepareTemplates(dir: File): List<File> {
        dir.mkdirs()
        return (0 until TEMPLATE_COUNT).map { index ->
            File(dir, "template_$index.jpg").also { file ->
                if (file.length() > 0) return@also
                val bitmap = Bitmap.createBitmap(TEMPLATE_WIDTH, TEMPLATE_HEIGHT, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                val random = Random(1_000L + index)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                paint.shader = LinearGradient(
                    0f, 0f, TEMPLATE_WIDTH.toFloat(), TEMPLATE_HEIGHT.toFloat(),
                    Color.HSVToColor(floatArrayOf(index * 30f, 0.5f, 0.9f)),
                    Color.HSVToColor(floatArrayOf(index * 30f + 120f, 0.6f, 0.4f)),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(0f, 0f, TEMPLATE_WIDTH.toFloat(), TEMPLATE_HEIGHT.toFloat(), paint)
                paint.shader = null
                repeat(400) {
                    paint.color = Color.argb(random.nextInt(40, 160), random.nextInt(256), random.nextInt(256), random.nextInt(256))
                    canvas.drawCircle(
                        random.nextFloat() * TEMPLATE_WIDTH,
                        random.nextFloat() * TEMPLATE_HEIGHT,
                        random.nextFloat() * 90f + 4f,
                        paint,
                    )
                }
                paint.color = Color.WHITE
                paint.textSize = 96f
                canvas.drawText("PERF #$index", 80f, 200f, paint)
                file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
                bitmap.recycle()
            }
        }
    }

    /** Hard links: distinct files/URIs for Coil + reconciliation, no extra disk usage. */
    private fun link(template: File, target: File) {
        if (target.exists()) target.delete()
        runCatching { Os.link(template.absolutePath, target.absolutePath) }
            .onFailure { template.copyTo(target, overwrite = true) }
    }

    private fun amount(random: Random, income: Boolean): Long {
        val median = if (income) 6_000_000.0 else 85_000.0
        val sigma = if (income) 0.6 else 0.9
        val value = exp(ln(median) + sigma * gaussian(random))
        return ((value / 1_000).roundToLong() * 1_000).coerceAtLeast(1_000)
    }

    private fun gaussian(random: Random): Double {
        // Box–Muller
        val u1 = random.nextDouble().coerceAtLeast(1e-12)
        val u2 = random.nextDouble()
        return kotlin.math.sqrt(-2.0 * ln(u1)) * kotlin.math.cos(2.0 * Math.PI * u2)
    }

    private fun uuid(random: Random): String {
        val msb = (random.nextLong() and -0xf001L) or 0x4000L // version 4
        val lsb = (random.nextLong() and 0x3fffffffffffffffL) or Long.MIN_VALUE // IETF variant
        return UUID(msb, lsb).toString()
    }

    private fun endOfToday(): Long =
        java.time.LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1

    private fun <T> List<T>.pick(random: Random): T = this[random.nextInt(size)]

    companion object {
        const val FILE_PREFIX = "perf"
        const val BANK_ACCOUNT_ID = "00000000-0000-4000-8000-0000000000b1"
        const val WALLET_ACCOUNT_ID = "00000000-0000-4000-8000-0000000000b2"
        private const val CHUNK = 2_000
        private const val DAY_MILLIS = 86_400_000L
        private const val INCOME_RATIO = 0.15
        private const val NOTE_RATIO = 0.80
        private const val TEMPLATE_COUNT = 12
        private const val TEMPLATE_WIDTH = 1080
        private const val TEMPLATE_HEIGHT = 1440

        private val ACCOUNTS = listOf(DatabaseInitializer.INITIAL_ACCOUNT_ID, BANK_ACCOUNT_ID, WALLET_ACCOUNT_ID)
        private val EXPENSE_CATEGORIES = listOf(
            BuiltInCategoryIds.FOOD, BuiltInCategoryIds.FOOD, BuiltInCategoryIds.FOOD,
            BuiltInCategoryIds.COFFEE, BuiltInCategoryIds.COFFEE,
            BuiltInCategoryIds.SHOPPING, BuiltInCategoryIds.TRANSPORT, BuiltInCategoryIds.FUEL,
            BuiltInCategoryIds.PARKING, BuiltInCategoryIds.HOME, BuiltInCategoryIds.ELECTRICITY,
            BuiltInCategoryIds.INTERNET, BuiltInCategoryIds.PHONE, BuiltInCategoryIds.HEALTH,
            BuiltInCategoryIds.ENTERTAINMENT, BuiltInCategoryIds.CLOTHING, BuiltInCategoryIds.OTHER_EXPENSE,
        )
        private val INCOME_CATEGORIES = listOf(
            BuiltInCategoryIds.SALARY, BuiltInCategoryIds.SALARY, BuiltInCategoryIds.BONUS,
            BuiltInCategoryIds.FREELANCE, BuiltInCategoryIds.REFUND, BuiltInCategoryIds.OTHER_INCOME,
        )
        private val CITIES = listOf(21.0285 to 105.8542, 10.7769 to 106.7009)

        /** Notes used for search scenarios (S4). "cafe" appears in several on purpose. */
        val NOTES = listOf(
            "Cafe sáng", "cafe với bạn", "Cafe làm việc", "Cà phê sữa đá", "Trà sữa",
            "Ăn sáng phở bò", "Bún chả trưa", "Cơm văn phòng", "Ăn tối gia đình", "Lẩu cuối tuần",
            "Đổ xăng", "Gửi xe", "Grab đi làm", "Taxi sân bay", "Vé xe buýt",
            "Siêu thị cuối tuần", "Mua rau chợ", "Tạp hóa", "Đồ dùng nhà tắm", "Shopee",
            "Tiền điện", "Tiền nước", "Internet tháng", "Nạp điện thoại", "Tiền nhà",
            "Thuốc cảm", "Khám răng", "Xem phim", "Netflix", "Sách lập trình",
            "Quà sinh nhật", "Áo khoác", "Giày chạy bộ", "Sửa xe", "Rửa xe",
            "Lương tháng", "Thưởng dự án", "Freelance web", "Hoàn tiền đơn hàng", "Bán đồ cũ",
        )
    }
}
