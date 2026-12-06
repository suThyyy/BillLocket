package com.billlocket.app.feature.transaction.quickentry

import com.billlocket.app.domain.model.Account
import com.billlocket.app.domain.model.AccountId
import com.billlocket.app.domain.model.AccountType
import com.billlocket.app.domain.model.BuiltInCategoryIds
import com.billlocket.app.domain.model.Category
import com.billlocket.app.domain.model.CategoryId
import com.billlocket.app.domain.model.CurrencyCode
import com.billlocket.app.domain.model.Money
import com.billlocket.app.domain.model.TransactionType

internal fun quickEntryEvalAccounts(): List<Account> = listOf(
    Account(AccountId("acc-cash"), "Tiền mặt", AccountType.CASH, Money(0, CurrencyCode.of("VND")), 0, false),
    Account(AccountId("acc-vcb"), "Vietcombank", AccountType.BANK, Money(0, CurrencyCode.of("VND")), 1, false),
    Account(AccountId("acc-tcb"), "Techcombank", AccountType.BANK, Money(0, CurrencyCode.of("VND")), 2, false),
    Account(AccountId("acc-momo"), "MoMo", AccountType.EWALLET, Money(0, CurrencyCode.of("VND")), 3, false),
)

internal fun quickEntryEvalCategories(): List<Category> {
    fun cat(id: String, name: String, type: TransactionType, order: Int) =
        Category(CategoryId(id), name, type, 0xFF888888, "icon", order, isDefault = true, isArchived = false)
    return listOf(
        cat(BuiltInCategoryIds.FOOD, "Ăn uống", TransactionType.EXPENSE, 0),
        cat(BuiltInCategoryIds.SHOPPING, "Mua sắm", TransactionType.EXPENSE, 1),
        cat(BuiltInCategoryIds.TRANSPORT, "Di chuyển", TransactionType.EXPENSE, 2),
        cat(BuiltInCategoryIds.HOME, "Nhà cửa", TransactionType.EXPENSE, 3),
        cat(BuiltInCategoryIds.COFFEE, "Cà phê", TransactionType.EXPENSE, 4),
        cat(BuiltInCategoryIds.CLOTHING, "Quần áo", TransactionType.EXPENSE, 5),
        cat(BuiltInCategoryIds.FUEL, "Xăng xe", TransactionType.EXPENSE, 6),
        cat(BuiltInCategoryIds.PARKING, "Gửi xe", TransactionType.EXPENSE, 7),
        cat(BuiltInCategoryIds.ELECTRICITY, "Điện", TransactionType.EXPENSE, 8),
        cat(BuiltInCategoryIds.WATER, "Nước", TransactionType.EXPENSE, 9),
        cat(BuiltInCategoryIds.INTERNET, "Internet", TransactionType.EXPENSE, 10),
        cat(BuiltInCategoryIds.PHONE, "Điện thoại", TransactionType.EXPENSE, 11),
        cat(BuiltInCategoryIds.STUDY, "Học tập", TransactionType.EXPENSE, 12),
        cat(BuiltInCategoryIds.BOOKS, "Sách", TransactionType.EXPENSE, 13),
        cat(BuiltInCategoryIds.BEAUTY, "Làm đẹp", TransactionType.EXPENSE, 14),
        cat(BuiltInCategoryIds.HEALTH, "Sức khỏe", TransactionType.EXPENSE, 15),
        cat(BuiltInCategoryIds.MEDICINE, "Thuốc men", TransactionType.EXPENSE, 16),
        cat(BuiltInCategoryIds.ENTERTAINMENT, "Giải trí", TransactionType.EXPENSE, 17),
        cat(BuiltInCategoryIds.TRAVEL, "Du lịch", TransactionType.EXPENSE, 18),
        cat(BuiltInCategoryIds.GIFTS, "Quà tặng", TransactionType.EXPENSE, 19),
        cat(BuiltInCategoryIds.FAMILY, "Gia đình", TransactionType.EXPENSE, 20),
        cat(BuiltInCategoryIds.CHILDREN, "Con cái", TransactionType.EXPENSE, 21),
        cat(BuiltInCategoryIds.PETS, "Thú cưng", TransactionType.EXPENSE, 22),
        cat(BuiltInCategoryIds.WORK, "Công việc", TransactionType.EXPENSE, 23),
        cat(BuiltInCategoryIds.STATIONERY, "Văn phòng phẩm", TransactionType.EXPENSE, 24),
        cat(BuiltInCategoryIds.SERVICE_FEE, "Phí dịch vụ", TransactionType.EXPENSE, 25),
        cat(BuiltInCategoryIds.INSURANCE, "Bảo hiểm", TransactionType.EXPENSE, 26),
        cat(BuiltInCategoryIds.INSTALLMENT, "Trả góp", TransactionType.EXPENSE, 27),
        cat(BuiltInCategoryIds.DEBT, "Nợ", TransactionType.EXPENSE, 28),
        cat(BuiltInCategoryIds.TAX_FEES, "Thuế/Phí", TransactionType.EXPENSE, 29),
        cat(BuiltInCategoryIds.OTHER_EXPENSE, "Khác", TransactionType.EXPENSE, 30),

        cat(BuiltInCategoryIds.SALARY, "Lương", TransactionType.INCOME, 0),
        cat(BuiltInCategoryIds.BONUS, "Thưởng", TransactionType.INCOME, 1),
        cat(BuiltInCategoryIds.SIDE_JOB, "Làm thêm", TransactionType.INCOME, 2),
        cat(BuiltInCategoryIds.BUSINESS, "Kinh doanh", TransactionType.INCOME, 3),
        cat(BuiltInCategoryIds.FREELANCE, "Freelance", TransactionType.INCOME, 4),
        cat(BuiltInCategoryIds.INVESTMENT, "Đầu tư", TransactionType.INCOME, 5),
        cat(BuiltInCategoryIds.SAVINGS_INTEREST, "Lãi tiết kiệm", TransactionType.INCOME, 6),
        cat(BuiltInCategoryIds.DIVIDENDS, "Cổ tức", TransactionType.INCOME, 7),
        cat(BuiltInCategoryIds.REFUND, "Hoàn tiền", TransactionType.INCOME, 8),
        cat(BuiltInCategoryIds.ITEM_SALES, "Bán đồ", TransactionType.INCOME, 9),
        cat(BuiltInCategoryIds.INCOME_GIFTS, "Quà tặng", TransactionType.INCOME, 10),
        cat(BuiltInCategoryIds.ALLOWANCE, "Trợ cấp", TransactionType.INCOME, 11),
        cat(BuiltInCategoryIds.DEBT_REPAYMENT, "Thu nợ", TransactionType.INCOME, 12),
        cat(BuiltInCategoryIds.OTHER_INCOME, "Khác", TransactionType.INCOME, 13),
    )
}
