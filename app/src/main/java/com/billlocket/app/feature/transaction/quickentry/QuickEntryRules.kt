package com.billlocket.app.feature.transaction.quickentry

import com.billlocket.app.data.local.SearchText
import com.billlocket.app.domain.model.Account
import com.billlocket.app.domain.model.AccountType
import com.billlocket.app.domain.model.BuiltInCategoryIds
import com.billlocket.app.domain.model.Category
import com.billlocket.app.domain.model.TransactionType
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

/**
 * Deterministic parsing of a quick-entry sentence (docs/06-ky-thuat/20 §3.3, N2 rule-first).
 * Runs on the device, offline, and wins over the AI service for amount and date because rules
 * cannot hallucinate.
 */
object QuickEntryRules {
    private val token = Regex("""\d+(?:[.,]\d+)*|\p{L}+|%""")
    private val separator = Regex("[.,]")
    private val daysAgoRegex = Regex("""(?:^| )([1-9]|[12][0-9]|3[01]) ngay truoc(?: |$)""")
    private val numericSlashDashDateRegex = Regex("""(?<![\d.,])(\d{1,2})[/-](\d{1,2})(?:[/-](\d{2,4}))?(?![\d.,])""")
    private val isoDateRegex = Regex("""(?<![\d.,])\d{4}[/-](\d{1,2})[/-](\d{1,2})(?![\d.,])""")
    private val namedAbsoluteDayRegex = Regex("""(?:^| )(?:ngay|hom|mung|mong) ([1-9]|[12][0-9]|3[01])(?: |$)""")
    private val passiveGiveRegex = Regex("""(?:^| )duoc (?:[a-z]+ ){0,2}(?:cho|li xi|mung|bieu)(?: |$)""")
    private val incomingGiftRegex = Regex("""(?:^| )(?:nhan|duoc|duoc tang) (?:tien )?(?:li xi|mung|bieu)(?: |$)""")
    private val clearExpenseVerbBeforeChoRegex = Regex(
        """(?:^| )(?:mua|dat|dong|nap|thue|sua|cat|kham|tra|thanh toan|nop|lam)(?: [a-z0-9]+){0,4} cho(?: |$)""",
    )
    private val spokenWordAmountRegex = Regex(
        """(?:^| )(?:mot|hai|ba|bon|tu|nam|lam|sau|bay|tam|chin|muoi|chuc|tram|ruoi)(?: (?:mot|hai|ba|bon|tu|nam|lam|sau|bay|tam|chin|muoi|chuc|tram|ruoi|linh|le))+ (?:nghin|ngan|trieu|ty|ti|k|dong|cu)(?: |$)""",
    )
    private val spokenStandaloneTenRegex = Regex(
        """(?:^| )(?:hai|ba|bon|nam|sau|bay|tam|chin) chuc(?: (?:nghin|ngan|k))?(?: |$)""",
    )

    private val big = mapOf(
        "tỷ" to 1_000_000_000L, "tỉ" to 1_000_000_000L, "ty" to 1_000_000_000L, "billion" to 1_000_000_000L,
        "triệu" to 1_000_000L, "trieu" to 1_000_000L, "tr" to 1_000_000L, "củ" to 1_000_000L, "cu" to 1_000_000L,
        "million" to 1_000_000L,
    )
    private val small = setOf("nghìn", "ngàn", "nghin", "ngan", "k", "thousand")
    private val hundred = setOf("trăm", "tram", "hundred")
    private val halfWords = setOf("rưỡi", "ruoi")
    private val currency = setOf("đ", "đồng", "dong", "vnd", "vnđ", "d")
    // "1 triệu 2 lần" is a count, not the tail of "1 triệu 2".
    private val countNouns = setOf(
        "lần", "bữa", "người", "cái", "chiếc", "món", "ngày", "tháng", "năm", "giờ", "phút", "tuần",
        "chai", "lon", "ly", "cốc", "suất", "phần", "vé", "hộp", "gói", "kg", "lít", "lit", "times", "people",
    )

    private val relativeDays = listOf(
        "hom kia" to 2L, "bua kia" to 2L,
        "hom qua" to 1L, "sang qua" to 1L, "trua qua" to 1L, "chieu qua" to 1L, "toi qua" to 1L, "dem qua" to 1L,
        "yesterday" to 1L,
        "hom nay" to 0L, "sang nay" to 0L, "trua nay" to 0L, "chieu nay" to 0L, "toi nay" to 0L, "dem nay" to 0L,
        "bua nay" to 0L, "today" to 0L,
    )
    private val weekdays = listOf(
        DayOfWeek.MONDAY to listOf("thu hai", "thu 2", "monday"),
        DayOfWeek.TUESDAY to listOf("thu ba", "thu 3", "tuesday"),
        DayOfWeek.WEDNESDAY to listOf("thu tu", "thu 4", "wednesday"),
        DayOfWeek.THURSDAY to listOf("thu nam", "thu 5", "thursday"),
        DayOfWeek.FRIDAY to listOf("thu sau", "thu 6", "friday"),
        DayOfWeek.SATURDAY to listOf("thu bay", "thu 7", "saturday"),
        DayOfWeek.SUNDAY to listOf("chu nhat", "sunday"),
    )
    private val ambiguousDatePhrases = listOf(
        "tuan truoc", "tuan roi", "thang truoc", "nam ngoai", "hom no", "hom truoc",
        "may hom truoc", "vai hom truoc", "cuoi tuan", "dau tuan", "cach day",
        "ngay mai", "tomorrow",
    )

    private val nonIncomeMasks = listOf(
        "thuong hieu", "thuong mai", "thuong xuyen", "thuong ngay", "thuong nien", "binh thuong", "thong thuong",
        "luong kho", "tra lai", "mua ban do", "ban do du lich",
    )
    private val incomeWords = listOf(
        "nhan luong", "luong thang", "ung luong", "luong",
        "tien thuong", "thuong tet", "thuong du an", "thuong", "hoa hong",
        "duoc cho", "duoc tang", "nhan li xi", "duoc li xi",
        "hoan tien", "cashback", "refund",
        "thu nhap", "tien lai", "lai tiet kiem", "lai ngan hang", "co tuc", "dividend",
        "tro cap", "phu cap", "hoc bong", "bo me gui", "me gui tien", "bo gui tien", "me cho", "bo cho",
        "thu no", "ban tra no", "doi no",
        "ban do cu", "thanh ly", "pass do",
        "freelance", "lam them", "doanh thu",
        "salary", "income", "bonus",
    )
    private val accentedIncomePhrases = listOf("bán đồ")

    private val expenseCategoryKeywords: List<Pair<String, String>> = listOf(
        // PHONE before ELECTRICITY so "tien dien thoai" consumes "dien"
        "tien dien thoai" to BuiltInCategoryIds.PHONE,
        "cuoc dien thoai" to BuiltInCategoryIds.PHONE,
        "nap tien dien thoai" to BuiltInCategoryIds.PHONE,
        "nap the dien thoai" to BuiltInCategoryIds.PHONE,
        "nap the cao" to BuiltInCategoryIds.PHONE,
        "nap the" to BuiltInCategoryIds.PHONE,
        "nap cuoc" to BuiltInCategoryIds.PHONE,
        "nap 4g" to BuiltInCategoryIds.PHONE,
        "nap 5g" to BuiltInCategoryIds.PHONE,
        "goi cuoc 4g" to BuiltInCategoryIds.PHONE,
        "dien thoai" to BuiltInCategoryIds.PHONE,

        // ELECTRICITY
        "hoa don dien" to BuiltInCategoryIds.ELECTRICITY,
        "dong tien dien" to BuiltInCategoryIds.ELECTRICITY,
        "dong dien" to BuiltInCategoryIds.ELECTRICITY,
        "tien dien" to BuiltInCategoryIds.ELECTRICITY,
        "evn" to BuiltInCategoryIds.ELECTRICITY,

        // WATER (utility only; beverage "nuoc ep"/"nuoc ngot"/"nuoc mia" handled in COFFEE)
        "hoa don nuoc" to BuiltInCategoryIds.WATER,
        "dong tien nuoc" to BuiltInCategoryIds.WATER,
        "dong nuoc" to BuiltInCategoryIds.WATER,
        "tien nuoc" to BuiltInCategoryIds.WATER,

        // INTERNET
        "tien internet" to BuiltInCategoryIds.INTERNET,
        "tien mang" to BuiltInCategoryIds.INTERNET,
        "dong mang" to BuiltInCategoryIds.INTERNET,
        "dong tien mang" to BuiltInCategoryIds.INTERNET,
        "cuoc mang" to BuiltInCategoryIds.INTERNET,
        "tien wifi" to BuiltInCategoryIds.INTERNET,
        "internet" to BuiltInCategoryIds.INTERNET,
        "wifi" to BuiltInCategoryIds.INTERNET,
        "vnpt" to BuiltInCategoryIds.INTERNET,
        "fpt telecom" to BuiltInCategoryIds.INTERNET,

        // COFFEE & DRINKS (before FOOD)
        "the coffee house" to BuiltInCategoryIds.COFFEE,
        "cong ca phe" to BuiltInCategoryIds.COFFEE,
        "phuc long" to BuiltInCategoryIds.COFFEE,
        "highlands" to BuiltInCategoryIds.COFFEE,
        "highland" to BuiltInCategoryIds.COFFEE,
        "starbucks" to BuiltInCategoryIds.COFFEE,
        "katinat" to BuiltInCategoryIds.COFFEE,
        "ca phe" to BuiltInCategoryIds.COFFEE,
        "cafe" to BuiltInCategoryIds.COFFEE,
        "coffee" to BuiltInCategoryIds.COFFEE,
        "tra sua" to BuiltInCategoryIds.COFFEE,
        "tra dao" to BuiltInCategoryIds.COFFEE,
        "tra chanh" to BuiltInCategoryIds.COFFEE,
        "tra da" to BuiltInCategoryIds.COFFEE,
        "bac xiu" to BuiltInCategoryIds.COFFEE,
        "matcha" to BuiltInCategoryIds.COFFEE,
        "latte" to BuiltInCategoryIds.COFFEE,
        "espresso" to BuiltInCategoryIds.COFFEE,
        "sinh to" to BuiltInCategoryIds.COFFEE,
        "nuoc ep" to BuiltInCategoryIds.COFFEE,
        "nuoc mia" to BuiltInCategoryIds.COFFEE,
        "nuoc ngot" to BuiltInCategoryIds.COFFEE,
        "nuoc suoi" to BuiltInCategoryIds.COFFEE,
        "do uong" to BuiltInCategoryIds.COFFEE,
        "uong nuoc" to BuiltInCategoryIds.COFFEE,
        "cf" to BuiltInCategoryIds.COFFEE,

        // FUEL
        "do xang" to BuiltInCategoryIds.FUEL,
        "tien xang" to BuiltInCategoryIds.FUEL,
        "xang xe" to BuiltInCategoryIds.FUEL,
        "thay nhot" to BuiltInCategoryIds.FUEL,
        "rua xe" to BuiltInCategoryIds.FUEL,
        "sua xe" to BuiltInCategoryIds.FUEL,
        "va xe" to BuiltInCategoryIds.FUEL,
        "bom xe" to BuiltInCategoryIds.FUEL,
        "bao duong xe" to BuiltInCategoryIds.FUEL,
        "xang" to BuiltInCategoryIds.FUEL,

        // PARKING
        "phi gui xe" to BuiltInCategoryIds.PARKING,
        "tien gui xe" to BuiltInCategoryIds.PARKING,
        "gui xe" to BuiltInCategoryIds.PARKING,
        "giu xe" to BuiltInCategoryIds.PARKING,
        "bai xe" to BuiltInCategoryIds.PARKING,
        "ve gui xe" to BuiltInCategoryIds.PARKING,

        // TRANSPORT
        "xanh sm" to BuiltInCategoryIds.TRANSPORT,
        "phi cau duong" to BuiltInCategoryIds.TRANSPORT,
        "ve xe khach" to BuiltInCategoryIds.TRANSPORT,
        "ve tau" to BuiltInCategoryIds.TRANSPORT,
        "xe buyt" to BuiltInCategoryIds.TRANSPORT,
        "xe bus" to BuiltInCategoryIds.TRANSPORT,
        "xe om" to BuiltInCategoryIds.TRANSPORT,
        "dat xe" to BuiltInCategoryIds.TRANSPORT,
        "di grab" to BuiltInCategoryIds.TRANSPORT,
        "grab" to BuiltInCategoryIds.TRANSPORT,
        "gojek" to BuiltInCategoryIds.TRANSPORT,
        "taxi" to BuiltInCategoryIds.TRANSPORT,
        "metro" to BuiltInCategoryIds.TRANSPORT,
        "vetc" to BuiltInCategoryIds.TRANSPORT,
        "epass" to BuiltInCategoryIds.TRANSPORT,
        "di chuyen" to BuiltInCategoryIds.TRANSPORT,

        // HOME
        "phi quan ly" to BuiltInCategoryIds.HOME,
        "tien nha" to BuiltInCategoryIds.HOME,
        "tien tro" to BuiltInCategoryIds.HOME,
        "thue nha" to BuiltInCategoryIds.HOME,
        "thue tro" to BuiltInCategoryIds.HOME,
        "tien phong" to BuiltInCategoryIds.HOME,
        "sua nha" to BuiltInCategoryIds.HOME,
        "noi that" to BuiltInCategoryIds.HOME,
        "do gia dung" to BuiltInCategoryIds.HOME,
        "nha cua" to BuiltInCategoryIds.HOME,

        // MEDICINE (before HEALTH / SHOPPING)
        "nha thuoc" to BuiltInCategoryIds.MEDICINE,
        "mua thuoc" to BuiltInCategoryIds.MEDICINE,
        "tien thuoc" to BuiltInCategoryIds.MEDICINE,
        "thuoc men" to BuiltInCategoryIds.MEDICINE,
        "long chau" to BuiltInCategoryIds.MEDICINE,
        "pharmacity" to BuiltInCategoryIds.MEDICINE,
        "vitamin" to BuiltInCategoryIds.MEDICINE,
        "thuoc" to BuiltInCategoryIds.MEDICINE,

        // HEALTH
        "kham suc khoe" to BuiltInCategoryIds.HEALTH,
        "kham benh" to BuiltInCategoryIds.HEALTH,
        "kham rang" to BuiltInCategoryIds.HEALTH,
        "nha khoa" to BuiltInCategoryIds.HEALTH,
        "benh vien" to BuiltInCategoryIds.HEALTH,
        "phong kham" to BuiltInCategoryIds.HEALTH,
        "xet nghiem" to BuiltInCategoryIds.HEALTH,
        "phong gym" to BuiltInCategoryIds.HEALTH,
        "tap gym" to BuiltInCategoryIds.HEALTH,
        "cau long" to BuiltInCategoryIds.HEALTH,
        "da bong" to BuiltInCategoryIds.HEALTH,
        "the thao" to BuiltInCategoryIds.HEALTH,
        "suc khoe" to BuiltInCategoryIds.HEALTH,
        "gym" to BuiltInCategoryIds.HEALTH,
        "yoga" to BuiltInCategoryIds.HEALTH,

        // BEAUTY
        "kem chong nang" to BuiltInCategoryIds.BEAUTY,
        "sua rua mat" to BuiltInCategoryIds.BEAUTY,
        "cat toc" to BuiltInCategoryIds.BEAUTY,
        "lam toc" to BuiltInCategoryIds.BEAUTY,
        "goi dau" to BuiltInCategoryIds.BEAUTY,
        "lam nail" to BuiltInCategoryIds.BEAUTY,
        "my pham" to BuiltInCategoryIds.BEAUTY,
        "skincare" to BuiltInCategoryIds.BEAUTY,
        "nuoc hoa" to BuiltInCategoryIds.BEAUTY,
        "lam dep" to BuiltInCategoryIds.BEAUTY,
        "mua son" to BuiltInCategoryIds.BEAUTY,
        "spa" to BuiltInCategoryIds.BEAUTY,

        // CLOTHING
        "quan ao" to BuiltInCategoryIds.CLOTHING,
        "ao khoac" to BuiltInCategoryIds.CLOTHING,
        "ao thun" to BuiltInCategoryIds.CLOTHING,
        "ao so mi" to BuiltInCategoryIds.CLOTHING,
        "mua ao" to BuiltInCategoryIds.CLOTHING,
        "mua quan" to BuiltInCategoryIds.CLOTHING,
        "mua giay" to BuiltInCategoryIds.CLOTHING,
        "mua dep" to BuiltInCategoryIds.CLOTHING,
        "mua vay" to BuiltInCategoryIds.CLOTHING,
        "tui xach" to BuiltInCategoryIds.CLOTHING,
        "sneaker" to BuiltInCategoryIds.CLOTHING,
        "uniqlo" to BuiltInCategoryIds.CLOTHING,
        "zara" to BuiltInCategoryIds.CLOTHING,

        // STUDY & BOOKS
        "hoc phi" to BuiltInCategoryIds.STUDY,
        "tien hoc" to BuiltInCategoryIds.STUDY,
        "khoa hoc" to BuiltInCategoryIds.STUDY,
        "hoc them" to BuiltInCategoryIds.STUDY,
        "gia su" to BuiltInCategoryIds.STUDY,
        "tieng anh" to BuiltInCategoryIds.STUDY,
        "luyen thi" to BuiltInCategoryIds.STUDY,
        "ielts" to BuiltInCategoryIds.STUDY,
        "hoc tap" to BuiltInCategoryIds.STUDY,

        "nha sach" to BuiltInCategoryIds.BOOKS,
        "mua sach" to BuiltInCategoryIds.BOOKS,
        "giao trinh" to BuiltInCategoryIds.BOOKS,
        "fahasa" to BuiltInCategoryIds.BOOKS,
        "truyen tranh" to BuiltInCategoryIds.BOOKS,
        "ebook" to BuiltInCategoryIds.BOOKS,
        "sach" to BuiltInCategoryIds.BOOKS,

        // ENTERTAINMENT
        "ve xem phim" to BuiltInCategoryIds.ENTERTAINMENT,
        "xem phim" to BuiltInCategoryIds.ENTERTAINMENT,
        "lotte cinema" to BuiltInCategoryIds.ENTERTAINMENT,
        "youtube premium" to BuiltInCategoryIds.ENTERTAINMENT,
        "nap game" to BuiltInCategoryIds.ENTERTAINMENT,
        "cgv" to BuiltInCategoryIds.ENTERTAINMENT,
        "karaoke" to BuiltInCategoryIds.ENTERTAINMENT,
        "netflix" to BuiltInCategoryIds.ENTERTAINMENT,
        "spotify" to BuiltInCategoryIds.ENTERTAINMENT,
        "bida" to BuiltInCategoryIds.ENTERTAINMENT,
        "bowling" to BuiltInCategoryIds.ENTERTAINMENT,
        "concert" to BuiltInCategoryIds.ENTERTAINMENT,
        "giai tri" to BuiltInCategoryIds.ENTERTAINMENT,

        // TRAVEL
        "ve may bay" to BuiltInCategoryIds.TRAVEL,
        "khach san" to BuiltInCategoryIds.TRAVEL,
        "homestay" to BuiltInCategoryIds.TRAVEL,
        "resort" to BuiltInCategoryIds.TRAVEL,
        "dat phong" to BuiltInCategoryIds.TRAVEL,
        "du lich" to BuiltInCategoryIds.TRAVEL,

        // GIFTS
        "mung cuoi" to BuiltInCategoryIds.GIFTS,
        "tien mung" to BuiltInCategoryIds.GIFTS,
        "qua tang" to BuiltInCategoryIds.GIFTS,
        "mua qua" to BuiltInCategoryIds.GIFTS,
        "tang qua" to BuiltInCategoryIds.GIFTS,
        "qua sinh nhat" to BuiltInCategoryIds.GIFTS,

        // FAMILY / CHILDREN / PETS
        "gui tien bo me" to BuiltInCategoryIds.FAMILY,
        "bieu bo me" to BuiltInCategoryIds.FAMILY,
        "gui ve que" to BuiltInCategoryIds.FAMILY,
        "gui me" to BuiltInCategoryIds.FAMILY,
        "gui bo" to BuiltInCategoryIds.FAMILY,
        "gia dinh" to BuiltInCategoryIds.FAMILY,

        "sua cho be" to BuiltInCategoryIds.CHILDREN,
        "tien sua con" to BuiltInCategoryIds.CHILDREN,
        "hoc phi con" to BuiltInCategoryIds.CHILDREN,
        "bim ta" to BuiltInCategoryIds.CHILDREN,
        "mua bim" to BuiltInCategoryIds.CHILDREN,
        "con cai" to BuiltInCategoryIds.CHILDREN,

        "thuc an cho" to BuiltInCategoryIds.PETS,
        "thuc an meo" to BuiltInCategoryIds.PETS,
        "cat meo" to BuiltInCategoryIds.PETS,
        "pate meo" to BuiltInCategoryIds.PETS,
        "thu cung" to BuiltInCategoryIds.PETS,
        "thu y" to BuiltInCategoryIds.PETS,

        // STATIONERY / INSURANCE / INSTALLMENT / DEBT / FEES
        "van phong pham" to BuiltInCategoryIds.STATIONERY,
        "photocopy" to BuiltInCategoryIds.STATIONERY,
        "in tai lieu" to BuiltInCategoryIds.STATIONERY,
        "in an" to BuiltInCategoryIds.STATIONERY,

        "bao hiem" to BuiltInCategoryIds.INSURANCE,
        "bhyt" to BuiltInCategoryIds.INSURANCE,
        "bhxh" to BuiltInCategoryIds.INSURANCE,

        "tra gop" to BuiltInCategoryIds.INSTALLMENT,

        "tra no" to BuiltInCategoryIds.DEBT,
        "dong no" to BuiltInCategoryIds.DEBT,

        "phi chuyen khoan" to BuiltInCategoryIds.SERVICE_FEE,
        "phi thuong nien" to BuiltInCategoryIds.SERVICE_FEE,
        "phi dich vu" to BuiltInCategoryIds.SERVICE_FEE,

        "dong thue" to BuiltInCategoryIds.TAX_FEES,
        "phat nguoi" to BuiltInCategoryIds.TAX_FEES,
        "tien phat" to BuiltInCategoryIds.TAX_FEES,

        // SHOPPING
        "tiktok shop" to BuiltInCategoryIds.SHOPPING,
        "bach hoa xanh" to BuiltInCategoryIds.SHOPPING,
        "mua sam" to BuiltInCategoryIds.SHOPPING,
        "sieu thi" to BuiltInCategoryIds.SHOPPING,
        "tap hoa" to BuiltInCategoryIds.SHOPPING,
        "circle k" to BuiltInCategoryIds.SHOPPING,
        "winmart" to BuiltInCategoryIds.SHOPPING,
        "coopmart" to BuiltInCategoryIds.SHOPPING,
        "shopee" to BuiltInCategoryIds.SHOPPING,
        "lazada" to BuiltInCategoryIds.SHOPPING,
        "tiki" to BuiltInCategoryIds.SHOPPING,
        "aeon" to BuiltInCategoryIds.SHOPPING,

        // FOOD
        "an sang" to BuiltInCategoryIds.FOOD,
        "an trua" to BuiltInCategoryIds.FOOD,
        "an toi" to BuiltInCategoryIds.FOOD,
        "an vat" to BuiltInCategoryIds.FOOD,
        "an uong" to BuiltInCategoryIds.FOOD,
        "bua sang" to BuiltInCategoryIds.FOOD,
        "bua trua" to BuiltInCategoryIds.FOOD,
        "bua toi" to BuiltInCategoryIds.FOOD,
        "com tam" to BuiltInCategoryIds.FOOD,
        "com ga" to BuiltInCategoryIds.FOOD,
        "com trua" to BuiltInCategoryIds.FOOD,
        "com rang" to BuiltInCategoryIds.FOOD,
        "banh mi" to BuiltInCategoryIds.FOOD,
        "banh cuon" to BuiltInCategoryIds.FOOD,
        "bun bo" to BuiltInCategoryIds.FOOD,
        "bun cha" to BuiltInCategoryIds.FOOD,
        "bun dau" to BuiltInCategoryIds.FOOD,
        "bun rieu" to BuiltInCategoryIds.FOOD,
        "hu tieu" to BuiltInCategoryIds.FOOD,
        "mi quang" to BuiltInCategoryIds.FOOD,
        "mi cay" to BuiltInCategoryIds.FOOD,
        "goi cuon" to BuiltInCategoryIds.FOOD,
        "ga ran" to BuiltInCategoryIds.FOOD,
        "do an" to BuiltInCategoryIds.FOOD,
        "di cho" to BuiltInCategoryIds.FOOD,
        "nha hang" to BuiltInCategoryIds.FOOD,
        "quan an" to BuiltInCategoryIds.FOOD,
        "buffet" to BuiltInCategoryIds.FOOD,
        "hamburger" to BuiltInCategoryIds.FOOD,
        "hai san" to BuiltInCategoryIds.FOOD,
        "pizza" to BuiltInCategoryIds.FOOD,
        "sushi" to BuiltInCategoryIds.FOOD,
        "pho" to BuiltInCategoryIds.FOOD,
        "bun" to BuiltInCategoryIds.FOOD,
        "com" to BuiltInCategoryIds.FOOD,
        "lau" to BuiltInCategoryIds.FOOD,
        "chao" to BuiltInCategoryIds.FOOD,
        "xoi" to BuiltInCategoryIds.FOOD,
        "oc" to BuiltInCategoryIds.FOOD,
    )

    private val incomeCategoryKeywords: List<Pair<String, String>> = listOf(
        "nhan luong" to BuiltInCategoryIds.SALARY,
        "luong thang" to BuiltInCategoryIds.SALARY,
        "ung luong" to BuiltInCategoryIds.SALARY,
        "luong" to BuiltInCategoryIds.SALARY,
        "salary" to BuiltInCategoryIds.SALARY,

        "thuong tet" to BuiltInCategoryIds.BONUS,
        "thuong du an" to BuiltInCategoryIds.BONUS,
        "tien thuong" to BuiltInCategoryIds.BONUS,
        "hoa hong" to BuiltInCategoryIds.BONUS,
        "thuong" to BuiltInCategoryIds.BONUS,
        "bonus" to BuiltInCategoryIds.BONUS,

        "lam them" to BuiltInCategoryIds.SIDE_JOB,
        "part time" to BuiltInCategoryIds.SIDE_JOB,
        "tang ca" to BuiltInCategoryIds.SIDE_JOB,

        "freelance" to BuiltInCategoryIds.FREELANCE,
        "du an ngoai" to BuiltInCategoryIds.FREELANCE,

        "doanh thu" to BuiltInCategoryIds.BUSINESS,
        "kinh doanh" to BuiltInCategoryIds.BUSINESS,

        "co tuc" to BuiltInCategoryIds.DIVIDENDS,
        "dividend" to BuiltInCategoryIds.DIVIDENDS,

        "lai tiet kiem" to BuiltInCategoryIds.SAVINGS_INTEREST,
        "lai ngan hang" to BuiltInCategoryIds.SAVINGS_INTEREST,
        "tien lai" to BuiltInCategoryIds.SAVINGS_INTEREST,

        "dau tu" to BuiltInCategoryIds.INVESTMENT,
        "chung khoan" to BuiltInCategoryIds.INVESTMENT,
        "chot loi" to BuiltInCategoryIds.INVESTMENT,

        "hoan tien" to BuiltInCategoryIds.REFUND,
        "cashback" to BuiltInCategoryIds.REFUND,
        "refund" to BuiltInCategoryIds.REFUND,

        "ban do cu" to BuiltInCategoryIds.ITEM_SALES,
        "thanh ly" to BuiltInCategoryIds.ITEM_SALES,
        "pass do" to BuiltInCategoryIds.ITEM_SALES,

        "nhan li xi" to BuiltInCategoryIds.INCOME_GIFTS,
        "duoc li xi" to BuiltInCategoryIds.INCOME_GIFTS,
        "duoc tang" to BuiltInCategoryIds.INCOME_GIFTS,
        "duoc cho" to BuiltInCategoryIds.INCOME_GIFTS,

        "tro cap" to BuiltInCategoryIds.ALLOWANCE,
        "phu cap" to BuiltInCategoryIds.ALLOWANCE,
        "hoc bong" to BuiltInCategoryIds.ALLOWANCE,
        "bo me gui" to BuiltInCategoryIds.ALLOWANCE,
        "me gui tien" to BuiltInCategoryIds.ALLOWANCE,
        "bo gui tien" to BuiltInCategoryIds.ALLOWANCE,
        "me cho" to BuiltInCategoryIds.ALLOWANCE,
        "bo cho" to BuiltInCategoryIds.ALLOWANCE,

        "ban tra no" to BuiltInCategoryIds.DEBT_REPAYMENT,
        "thu no" to BuiltInCategoryIds.DEBT_REPAYMENT,
        "doi no" to BuiltInCategoryIds.DEBT_REPAYMENT,
    )

    private val accountAliases: List<Pair<String, String>> = listOf(
        "tien mat" to "__CASH__",
        "cash" to "__CASH__",
        "vietcombank" to "vietcombank",
        "vcb" to "vietcombank",
        "techcombank" to "techcombank",
        "tcb" to "techcombank",
        "mbbank" to "mb",
        "mb bank" to "mb",
        "vietinbank" to "vietinbank",
        "bidv" to "bidv",
        "acb" to "acb",
        "tpbank" to "tpbank",
        "vpbank" to "vpbank",
        "agribank" to "agribank",
        "sacombank" to "sacombank",
        "momo" to "momo",
        "zalopay" to "zalopay",
        "vnpay" to "vnpay",
        "shopeepay" to "shopeepay",
    )

    /** Every money amount written in [text], in order. */
    fun amounts(text: String): List<Long> {
        val lower = text.lowercase(Locale.ROOT)
        val tokens = token.findAll(lower).toList()

        // The token at [index] if only whitespace separates it from the one before.
        fun adjacent(index: Int): String? {
            if (index <= 0 || index >= tokens.size) return null
            val gap = lower.substring(tokens[index - 1].range.last + 1, tokens[index].range.first)
            return tokens[index].value.takeIf { gap.isBlank() }
        }

        val found = mutableListOf<Long>()
        var i = 0
        while (i < tokens.size) {
            val value = tokens[i].value
            if (!value[0].isDigit()) {
                i++
                continue
            }
            val parsed = parseLiteral(value)
            if (parsed == null) {
                i++
                continue
            }
            val (number, decimals) = parsed
            val unit = adjacent(i + 1)
            when {
                unit in big -> {
                    val scale = big.getValue(unit!!)
                    var amount = number * scale
                    i += 2
                    val rest = adjacent(i)
                    // "1 triệu rưỡi" = 1.5 million.
                    if (decimals == 0 && rest in halfWords) {
                        amount += scale / 2
                        i += 1
                    } else if (decimals == 0 && rest != null && rest.all(Char::isDigit) && rest.length <= 3) {
                        // "1 triệu 2" / "1tr2" = 1.2 million, "1 triệu 250 nghìn" = 1.25 million.
                        // When glued directly to the unit ("1tr4 ngày 15/10"), the digits belong to the amount, not the next noun.
                        val restGlued = tokens[i - 1].range.last + 1 == tokens[i].range.first
                        val after = adjacent(i + 1)
                        if (after in small) {
                            amount += rest.toLong() * 1000
                            i += 2
                        } else if (restGlued || (after !in countNouns && after !in big && after !in hundred && after != "%")) {
                            amount += rest.toLong() * (scale / pow10(rest.length))
                            i += 1
                        }
                    }
                    if (adjacent(i) in currency) i++
                    found += amount.toLong()
                }
                unit in hundred -> {
                    i += 2
                    val after = adjacent(i)
                    if (after in halfWords && adjacent(i + 1) in small) {
                        i += 2
                        if (adjacent(i) in currency) i++
                        found += ((number + 0.5) * 100_000).toLong()
                    } else if (after in small) {
                        i++
                        if (adjacent(i) in currency) i++
                        found += (number * 100_000).toLong()
                    } else if (after in currency) {
                        i++
                        found += (number * 100).toLong()
                    }
                }
                unit in small -> {
                    i += 2
                    if (adjacent(i) in currency) i++
                    found += (number * 1000).toLong()
                }
                unit in currency -> {
                    i += 2
                    found += number.toLong()
                }
                unit == "%" -> i += 2
                else -> {
                    // "45.000" or a bare 10 000+ is money; "2" or "1,5" alone is not.
                    if ((decimals == 0 && separator.containsMatchIn(value)) || number >= 10_000) found += number.toLong()
                    i++
                }
            }
        }
        return found.filter { it in 1..MAX_AMOUNT }
    }

    /** The single amount in [text], or null when there is none or more than one. */
    fun amount(text: String): Long? = amounts(text).distinct().singleOrNull()

    /** "hôm qua", "thứ bảy", "3 ngày trước", "ngày 15/10"… resolved against [today]; null if absent or contradictory. */
    fun date(text: String, today: LocalDate): LocalDate? = when (val res = resolveDate(text, today)) {
        is DateResolution.Explicit -> res.date
        else -> null
    }

    /** INCOME when the sentence clearly describes money coming in; null leaves the type as it is. */
    fun type(text: String): TransactionType? {
        val lower = text.lowercase(Locale.ROOT)
        if (accentedIncomePhrases.any { lower.containsWord(it) }) return TransactionType.INCOME
        val masked = maskPhrases(SearchText.normalize(text), nonIncomeMasks)
        if (passiveGiveRegex.containsMatchIn(masked) || incomingGiftRegex.containsMatchIn(masked)) {
            return TransactionType.INCOME
        }
        return TransactionType.INCOME.takeIf { incomeWords.any { masked.containsNormalizedPhrase(it) } }
    }

    /**
     * High-confidence rule-first parser (N2). Returns a [QuickEntryParse] only when rules cleanly
     * determine amount, date (explicit relative or unambiguous implicit today), type, and a single
     * matching active category. Returns null whenever ambiguous so the caller falls back to the AI server.
     */
    fun tryParseLocal(
        text: String,
        today: LocalDate,
        categories: List<Category>,
        accounts: List<Account>,
    ): QuickEntryParse? {
        val normalized = SearchText.normalize(text)
        if (normalized.isEmpty()) return null
        if (hasSpokenNumberWords(normalized)) return null
        if (hasUncertainDirection(text, normalized)) return null

        val allAmounts = amounts(text)
        if (allAmounts.size != 1) return null
        val parsedAmount = allAmounts.single()

        val dateResolution = resolveDate(text, today)
        val resolvedDate = when (dateResolution) {
            is DateResolution.Explicit -> dateResolution.date
            DateResolution.ImplicitToday -> today
            DateResolution.Ambiguous -> return null
        }

        val detectedType = type(text) ?: TransactionType.EXPENSE
        val activeCategories = categories.filter { !it.isArchived && it.type == detectedType }
        val matchedCategory = matchCategory(normalized, detectedType, activeCategories) ?: return null

        val activeAccounts = accounts.filterNot(Account::isArchived)
        val matchedAccount = matchAccount(normalized, activeAccounts)

        return QuickEntryParse(
            type = detectedType,
            amount = parsedAmount,
            categoryId = matchedCategory.id,
            accountId = matchedAccount?.id,
            date = resolvedDate,
            note = buildShortNote(text),
            warnings = listOf(WARNING_LOCAL_RULES),
        )
    }

    internal fun matchCategory(
        normalizedText: String,
        type: TransactionType,
        activeCategories: List<Category>,
    ): Category? {
        if (activeCategories.isEmpty()) return null
        val byId = activeCategories.associateBy { it.id.value }
        val candidates = mutableListOf<Pair<String, Category>>()

        val builtInRules = if (type == TransactionType.INCOME) incomeCategoryKeywords else expenseCategoryKeywords
        for ((phrase, id) in builtInRules) {
            byId[id]?.let { cat -> candidates += phrase to cat }
        }
        for (cat in activeCategories) {
            val normName = SearchText.normalize(cat.name)
            if (normName.isNotEmpty() && normName !in GENERIC_CATEGORY_NAMES) {
                candidates += normName to cat
            }
        }
        candidates.sortByDescending { it.first.length }

        val padded = " $normalizedText "
        val consumed = BooleanArray(padded.length)
        val matchedIds = LinkedHashSet<Category>()

        for ((phrase, category) in candidates) {
            val needle = " $phrase "
            var from = 0
            while (true) {
                val idx = padded.indexOf(needle, from)
                if (idx < 0) break
                val spanStart = idx + 1
                val spanEnd = idx + 1 + phrase.length
                var overlaps = false
                for (pos in spanStart until spanEnd) {
                    if (consumed[pos]) {
                        overlaps = true
                        break
                    }
                }
                if (!overlaps) {
                    for (pos in spanStart until spanEnd) consumed[pos] = true
                    matchedIds += category
                }
                from = idx + 1
            }
        }
        return matchedIds.singleOrNull()
    }

    internal fun matchAccount(normalizedText: String, activeAccounts: List<Account>): Account? {
        if (activeAccounts.isEmpty()) return null
        val matched = LinkedHashSet<Account>()

        for (account in activeAccounts) {
            val normName = SearchText.normalize(account.name)
            if (normName.isNotEmpty() && normalizedText.containsNormalizedPhrase(normName)) {
                matched += account
            }
        }
        if (matched.size == 1) return matched.single()
        if (matched.size > 1) return null

        for ((phrase, target) in accountAliases) {
            if (!normalizedText.containsNormalizedPhrase(phrase)) continue
            if (target == "__CASH__") {
                activeAccounts.filter { it.type == AccountType.CASH }.singleOrNull()?.let { matched += it }
            } else {
                activeAccounts.filter { SearchText.normalize(it.name).containsNormalizedPhrase(target) }
                    .singleOrNull()?.let { matched += it }
            }
        }
        return matched.singleOrNull()
    }

    private sealed interface DateResolution {
        data class Explicit(val date: LocalDate) : DateResolution
        data object ImplicitToday : DateResolution
        data object Ambiguous : DateResolution
    }

    private fun resolveDate(text: String, today: LocalDate): DateResolution {
        val normalized = SearchText.normalize(text)
        if (hasAbsoluteDate(text, normalized)) {
            return DateResolution.Ambiguous
        }
        if (ambiguousDatePhrases.any { normalized.containsNormalizedPhrase(it) }) {
            return DateResolution.Ambiguous
        }
        val candidates = LinkedHashSet<LocalDate>()

        relativeDays.filter { (phrase, _) -> normalized.containsNormalizedPhrase(phrase) }
            .forEach { (_, back) -> candidates += today.minusDays(back) }

        weekdays.filter { (_, phrases) -> phrases.any { normalized.containsNormalizedPhrase(it) } }
            .forEach { (day, _) ->
                candidates += today.minusDays(((today.dayOfWeek.value - day.value + 7) % 7).toLong())
            }

        for (match in daysAgoRegex.findAll(normalized)) {
            val days = match.groupValues[1].toLongOrNull() ?: continue
            candidates += today.minusDays(days)
        }

        return when (candidates.size) {
            0 -> DateResolution.ImplicitToday
            1 -> DateResolution.Explicit(candidates.single())
            else -> DateResolution.Ambiguous
        }
    }

    /** Absolute dates (dd/mm, dd-mm, dd/mm/yyyy, "ngày 15", "hôm 15/10"...) always defer to the server. */
    private fun hasAbsoluteDate(rawText: String, normalized: String): Boolean {
        for (match in numericSlashDashDateRegex.findAll(rawText)) {
            val day = match.groupValues[1].toIntOrNull() ?: continue
            val month = match.groupValues[2].toIntOrNull() ?: continue
            val yearStr = match.groupValues[3]
            val yearOk = yearStr.isEmpty() || (yearStr.toIntOrNull()?.let { it in 0..99 || it in 1900..2100 } == true)
            if (day in 1..31 && month in 1..12 && yearOk) return true
        }
        for (match in isoDateRegex.findAll(rawText)) {
            val month = match.groupValues[1].toIntOrNull() ?: continue
            val day = match.groupValues[2].toIntOrNull() ?: continue
            if (month in 1..12 && day in 1..31) return true
        }
        return namedAbsoluteDayRegex.containsMatchIn(normalized)
    }

    /**
     * Bidirectional transfer/gift words ("lì xì", "mừng", "biếu", "cho") can mean either giving or
     * receiving unless the sentence explicitly states direction. Defer uncertain cases to the server.
     */
    private fun hasUncertainDirection(rawText: String, normalized: String): Boolean {
        val lower = rawText.lowercase(Locale.ROOT)
        val hasClearIncomingGift = incomingGiftRegex.containsMatchIn(normalized) || passiveGiveRegex.containsMatchIn(normalized)
        if (normalized.containsNormalizedPhrase("li xi") && !hasClearIncomingGift) return true
        if (normalized.containsNormalizedPhrase("bieu") && !hasClearIncomingGift) return true
        if ((lower.containsWord("mừng") || normalized.containsNormalizedPhrase("mung")) && !hasClearIncomingGift) return true

        // Check raw lowercase "cho" so diacritic words like "chợ" (market) and "chó" (dog) are not flagged.
        if (lower.containsWord("cho")) {
            val clearIncomingCho = passiveGiveRegex.containsMatchIn(normalized) ||
                normalized.containsNormalizedPhrase("duoc cho") ||
                normalized.containsNormalizedPhrase("me cho") ||
                normalized.containsNormalizedPhrase("bo cho")
            val clearExpensePreposition = clearExpenseVerbBeforeChoRegex.containsMatchIn(normalized)
            if (!clearIncomingCho && !clearExpensePreposition) return true
        }
        return false
    }

    private fun hasSpokenNumberWords(normalized: String): Boolean =
        spokenWordAmountRegex.containsMatchIn(normalized) || spokenStandaloneTenRegex.containsMatchIn(normalized)

    private fun buildShortNote(text: String): String? =
        text.trim().split(Regex("\\s+")).filter(String::isNotEmpty).joinToString(" ").take(NOTE_LIMIT).trim().ifBlank { null }

    private fun maskPhrases(normalized: String, phrases: List<String>): String {
        var result = " $normalized "
        for (phrase in phrases) {
            result = result.replace(" $phrase ", " ")
        }
        return result.trim()
    }

    private fun String.containsNormalizedPhrase(phrase: String): Boolean =
        " $this ".contains(" $phrase ")

    /** "174.960" = 174960 (thousands separator), "1,5" = 1.5. Returns the value and decimal places. */
    private fun parseLiteral(literal: String): Pair<Double, Int>? {
        val separators = separator.findAll(literal).map { it.value }.toList()
        if (separators.isEmpty()) return literal.toDoubleOrNull()?.let { it to 0 }
        val groups = literal.split(separator)
        if (separators.size == 1) {
            val (head, tail) = groups
            return if (tail.length == 3) "$head$tail".toDoubleOrNull()?.let { it to 0 }
            else "$head.$tail".toDoubleOrNull()?.let { it to tail.length }
        }
        if (separators.toSet().size == 1 && groups.drop(1).all { it.length == 3 }) {
            return groups.joinToString("").toDoubleOrNull()?.let { it to 0 }
        }
        val last = maxOf(literal.lastIndexOf('.'), literal.lastIndexOf(','))
        val whole = literal.substring(0, last).replace(separator, "")
        val fraction = literal.substring(last + 1)
        return "$whole.$fraction".toDoubleOrNull()?.let { it to fraction.length }
    }

    private fun pow10(exponent: Int): Long = (1..exponent).fold(1L) { acc, _ -> acc * 10 }

    private fun String.containsWord(phrase: String): Boolean {
        var from = 0
        while (true) {
            val at = indexOf(phrase, from)
            if (at < 0) return false
            val before = getOrNull(at - 1)
            val after = getOrNull(at + phrase.length)
            if ((before == null || !before.isLetterOrDigit()) && (after == null || !after.isLetterOrDigit())) return true
            from = at + 1
        }
    }

    private val GENERIC_CATEGORY_NAMES = setOf("khac", "other")
    private const val NOTE_LIMIT = 60
    const val WARNING_LOCAL_RULES = "LOCAL_RULES"
    const val MAX_AMOUNT = 1_000_000_000L
}
