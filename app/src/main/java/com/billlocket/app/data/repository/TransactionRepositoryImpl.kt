package com.billlocket.app.data.repository

import com.billlocket.app.perf.FlowMetric
import com.billlocket.app.perf.PerfFlags
import com.billlocket.app.perf.PerfStats
import com.billlocket.app.perf.PerfTrace
import com.billlocket.app.perf.countEmissions
import com.billlocket.app.data.local.model.MapPhotoRow
import com.billlocket.app.data.local.model.WidgetPhotoRow
import com.billlocket.app.data.local.SearchText
import com.billlocket.app.data.local.dao.AccountDao
import com.billlocket.app.data.local.dao.CategoryDao
import com.billlocket.app.data.local.dao.TransactionDao
import com.billlocket.app.data.local.dao.ProjectionDao
import com.billlocket.app.data.local.entity.TransactionEntity
import com.billlocket.app.data.local.entity.TransactionImageEntity
import com.billlocket.app.data.local.entity.TransactionSearchEntity
import com.billlocket.app.data.local.model.TransactionSummary as TransactionSummaryRow
import com.billlocket.app.domain.model.*
import com.billlocket.app.domain.port.Clock
import com.billlocket.app.domain.port.IdGenerator
import com.billlocket.app.domain.repository.SettingsRepository
import com.billlocket.app.domain.repository.TransactionRepository
import com.billlocket.app.domain.result.DomainFailure
import com.billlocket.app.domain.result.Outcome
import com.billlocket.app.domain.validation.ValidateCreateTransaction
import com.billlocket.app.locale.FinancialNameLocalizer
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@Singleton
class TransactionRepositoryImpl @Inject constructor(
    private val transactionDao: TransactionDao,
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val projectionDao: ProjectionDao,
    private val settingsRepository: SettingsRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock,
    private val financialNames: FinancialNameLocalizer,
) : TransactionRepository {
    private val validator = ValidateCreateTransaction()

    override fun observe(id: TransactionId): Flow<TransactionDetails?> =
        transactionDao.observeDetail(id.value).map { it?.toDomain() }

    override fun observeCalendar(range: DateRange, filter: TransactionFilter): Flow<List<CalendarDaySummary>> =
        if (PerfFlags.sqlAggregation) observeCalendarSql(range, filter) else observeCalendarLegacy(range, filter)

    /**
     * O4 (docs/04-do-luong/21): SQLite sums each day and returns only image URIs, instead of loading every
     * transaction of the month with its images and grouping in Kotlin. Room re-runs the queries on
     * every write to these tables; `distinctUntilChanged` drops the re-emissions whose result did not
     * change (e.g. a write in another month), so Home does not re-render or reload the selected day.
     */
    private fun observeCalendarSql(range: DateRange, filter: TransactionFilter): Flow<List<CalendarDaySummary>> {
        val args = arrayOf(range.startEpochDay, range.endInclusiveEpochDay)
        val totals = transactionDao.observeCalendarDayTotals(
            args[0], args[1], filter.type?.name, filter.accountId?.value, filter.categoryId?.value,
        )
        val thumbnails = transactionDao.observeCalendarThumbnails(
            args[0], args[1], filter.type?.name, filter.accountId?.value, filter.categoryId?.value,
        )
        return combine(totals, thumbnails) { days, images ->
            val currency = settingsRepository.settings.first().currency
            PerfTrace.blocking(PerfTrace.CALENDAR_PROCESS) {
                val uris = images.groupBy({ it.epochDay }, { it.contentUri })
                days.map { day ->
                    CalendarDaySummary(
                        epochDay = day.epochDay,
                        income = Money(day.incomeMinor, currency),
                        expense = Money(day.expenseMinor, currency),
                        transactionCount = day.transactionCount,
                        thumbnailUris = uris[day.epochDay].orEmpty().take(4),
                    )
                }
            }
        }.countEmissions(FlowMetric.CALENDAR, distinct = true)
    }

    /** Original implementation, kept as the "before" (PerfFlags.sqlAggregation = false). */
    private fun observeCalendarLegacy(range: DateRange, filter: TransactionFilter): Flow<List<CalendarDaySummary>> =
        transactionDao.observeCalendarRange(
            range.startEpochDay,
            range.endInclusiveEpochDay,
            filter.type?.name,
            filter.accountId?.value,
        ).map { rows ->
            val currency = settingsRepository.settings.first().currency
            PerfTrace.blocking(PerfTrace.CALENDAR_PROCESS) {
                rows.map { it.toDomain() }
                    .filter { filter.categoryId == null || it.categoryId == filter.categoryId }
                    .groupBy { it.occurred.localDateEpochDay }
                    .map { (day, transactions) ->
                        CalendarDaySummary(
                            epochDay = day,
                            income = Money(transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount.minorUnits }, currency),
                            expense = Money(transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount.minorUnits }, currency),
                            transactionCount = transactions.size,
                            thumbnailUris = transactions.flatMap { it.images }.sortedBy { it.position }.map { it.mediaUri }.take(4),
                        )
                    }
                    .sortedBy { it.epochDay }
            }
        }.countEmissions(FlowMetric.CALENDAR, distinct = false)

    override fun observeRecapTransactions(range: DateRange): Flow<List<TransactionDetails>> =
        transactionDao.observeCalendarRange(
            range.startEpochDay,
            range.endInclusiveEpochDay,
            type = null,
            accountId = null,
        ).map { rows ->
            val today = java.time.Instant.ofEpochMilli(clock.nowEpochMillis())
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate()
                .toEpochDay()
            rows.map { it.toDomain() }
                .filter { it.occurred.localDateEpochDay <= today }
                .sortedWith(
                    compareByDescending<TransactionDetails> { it.occurred.epochMillis }
                        .thenByDescending { it.id.value },
                )
        }

    override fun observeMapPhotos(filter: TransactionFilter): Flow<List<MapPhoto>> =
        if (PerfFlags.sqlAggregation) observeMapPhotosSql(filter) else observeMapPhotosLegacy(filter)

    /**
     * H7 (docs/04-do-luong/21): loads only located images via dedicated range/unbounded queries, caches
     * localized category names via Flow instead of calling `categoryDao.listAll()` on each
     * emission, and drops unchanged emissions with `distinctUntilChanged`.
     */
    private fun observeMapPhotosSql(filter: TransactionFilter): Flow<List<MapPhoto>> {
        val rowsFlow = if (filter.range != null) {
            transactionDao.observeMapPhotosInRange(
                fromDay = filter.range.startEpochDay,
                toDay = filter.range.endInclusiveEpochDay,
                type = filter.type?.name,
                accountId = filter.accountId?.value,
                categoryId = filter.categoryId?.value,
            )
        } else {
            transactionDao.observeMapPhotosAll(
                type = filter.type?.name,
                accountId = filter.accountId?.value,
                categoryId = filter.categoryId?.value,
            )
        }
        val noteQuery = filter.noteQuery?.trim()?.takeIf { it.isNotEmpty() }
        return rowsFlow.combine(observeCategoryNames()) { rows, categoryNames ->
            PerfTrace.blocking(PerfTrace.MAP_PROCESS) {
                rows.asSequence()
                    .filter { row -> noteQuery == null || row.note.orEmpty().contains(noteQuery, ignoreCase = true) }
                    .map { row -> row.toMapPhoto(categoryNames) }
                    .toList()
            }
        }.countEmissions(FlowMetric.MAP_PHOTOS, distinct = true)
    }

    /** Original map implementation, kept behind PerfFlags.sqlAggregation = false. */
    private fun observeMapPhotosLegacy(filter: TransactionFilter): Flow<List<MapPhoto>> =
        transactionDao.observeCalendarRange(
            filter.range?.startEpochDay ?: -365_243_219_162L,
            filter.range?.endInclusiveEpochDay ?: 365_241_780_471L,
            filter.type?.name,
            filter.accountId?.value,
        ).combine(financialNames.languageChanges) { rows, _ ->
            val categoryNames = categoryDao.listAll().associate { it.id to financialNames.categoryName(it.id, it.name) }
            PerfTrace.blocking(PerfTrace.MAP_PROCESS) {
                rows.map { it.toDomain() }
                    .filter { it.matches(filter) }
                    .flatMap { transaction ->
                        transaction.images.mapNotNull { image ->
                            image.location?.let { location ->
                                MapPhoto(
                                    image.id,
                                    transaction.id,
                                    image.mediaUri,
                                    location,
                                    transaction.amount,
                                    categoryNames[transaction.categoryId.value].orEmpty(),
                                    transaction.occurred,
                                )
                            }
                        }
                    }
            }
        }.countEmissions(FlowMetric.MAP_PHOTOS, distinct = false)

    override fun observeWidgetPhoto(selection: WidgetSelection): Flow<WidgetPhoto?> =
        if (PerfFlags.sqlAggregation) observeWidgetPhotoSql(selection) else observeWidgetPhotoLegacy(selection)

    /**
     * H4 (docs/04-do-luong/21): replaces full-table `observeActive()` + `categoryDao.listAll()` with an
     * indexed LIMIT 1 lookup and `distinctUntilChanged`. Uses a lightweight table-invalidation
     * trigger so `clock.nowEpochMillis()` stays fresh across emissions.
     */
    private fun observeWidgetPhotoSql(selection: WidgetSelection): Flow<WidgetPhoto?> =
        transactionDao.observeWidgetPhotoTrigger()
            .combine(financialNames.languageChanges) { _, _ ->
                val now = clock.nowEpochMillis()
                val row = if (selection.transactionId != null) {
                    transactionDao.widgetPhotoById(selection.transactionId.value, now)
                } else {
                    transactionDao.widgetPhotoCandidatesAtOrBefore(now, 1).firstOrNull()
                }
                PerfTrace.blocking(PerfTrace.WIDGET_PHOTO_PROCESS) {
                    row?.toWidgetPhoto(financialNames)
                }
            }
            .countEmissions(FlowMetric.WIDGET_PHOTO, distinct = true)

    /** Original widget photo implementation, kept behind PerfFlags.sqlAggregation = false. */
    private fun observeWidgetPhotoLegacy(selection: WidgetSelection): Flow<WidgetPhoto?> =
        transactionDao.observeActive().combine(financialNames.languageChanges) { rows, _ ->
            val now = clock.nowEpochMillis()
            val categoryNames = categoryDao.listAll().associate { it.id to financialNames.categoryName(it.id, it.name) }
            PerfTrace.blocking(PerfTrace.WIDGET_PHOTO_PROCESS) {
                rows.asSequence()
                    .map { it.toDomain() }
                    .filter { it.occurred.epochMillis <= now }
                    .filter { selection.transactionId == null || it.id == selection.transactionId }
                    .mapNotNull { transaction ->
                        transaction.images.firstOrNull()?.let { image ->
                            WidgetPhoto(
                                transaction.id,
                                image.id,
                                image.mediaUri,
                                transaction.amount,
                                categoryNames[transaction.categoryId.value].orEmpty(),
                            )
                        }
                    }
                    .firstOrNull()
            }
        }.countEmissions(FlowMetric.WIDGET_PHOTO, distinct = false)

    override suspend fun widgetPhotoCandidates(limit: Int): List<WidgetPhoto> = PerfTrace.suspending(PerfTrace.WIDGET_CANDIDATES) {
        val now = clock.nowEpochMillis()
        val bounded = limit.coerceIn(1, 100)
        if (PerfFlags.sqlAggregation) {
            transactionDao.widgetPhotoCandidatesAtOrBefore(now, bounded).map { it.toWidgetPhoto(financialNames) }
        } else {
            val categoryIdsByTransaction = transactionDao.listActive()
                .associate { it.transaction.id to it.transaction.categoryId }
            projectionDao.widgetCandidates(bounded)
                .filter { it.occurredAt <= now }
                .map { row ->
                    WidgetPhoto(
                        transactionId = TransactionId(row.transactionId),
                        imageId = TransactionImageId(row.imageId),
                        mediaUri = row.contentUri,
                        amount = Money(row.amountMinor, CurrencyCode.of(row.currencyCode)),
                        categoryName = financialNames.categoryName(
                            categoryIdsByTransaction[row.transactionId].orEmpty(),
                            row.categoryName,
                        ),
                    )
                }
        }
    }

    private fun observeCategoryNames(): Flow<Map<String, String>> =
        categoryDao.observeAll()
            .combine(financialNames.languageChanges) { categories, _ ->
                categories.associate { it.id to financialNames.categoryName(it.id, it.name) }
            }
            .distinctUntilChanged()

    override suspend fun page(filter: TransactionFilter, page: PageRequest): Outcome<Page<TransactionSummary>> =
        persistenceOutcome("page_transactions") { PerfTrace.suspending(PerfTrace.PAGE) {
            val mode = PerfFlags.modeLabel
            val start = System.nanoTime()
            val result = if (PerfFlags.optimizedQueries) pageSql(filter, page) else pageLegacy(filter, page)
            PerfStats.record(if (filter.noteQuery.isNullOrBlank()) "page" else "search", mode, (System.nanoTime() - start) / 1_000_000, result.items.size)
            result
        } }

    /** O1 (docs/04-do-luong/21): filter, order and LIMIT in SQLite; only `limit + 1` rows are read. */
    private suspend fun pageSql(filter: TransactionFilter, page: PageRequest): Page<TransactionSummary> {
        val accounts = accountDao.listAll().associate { it.id to financialNames.accountName(it.id, it.name) }
        val categories = categoryDao.listAll().associate { it.id to financialNames.categoryName(it.id, it.name) }
        val rows = transactionDao.pageRows(TransactionPageQuery.build(filter, page, useFts = PerfFlags.ftsSearch))
        return PerfTrace.blocking(PerfTrace.PAGE_PROCESS) {
            val selected = rows.take(page.limit)
            val summaries = selected.map { row ->
                TransactionSummary(
                    id = TransactionId(row.id),
                    type = TransactionType.valueOf(row.type),
                    amount = Money(row.amountMinor, CurrencyCode.of(row.currencyCode)),
                    categoryName = categories[row.categoryId].orEmpty(),
                    accountName = accounts[row.accountId].orEmpty(),
                    note = row.note,
                    occurred = InstantAtZone(row.occurredAt, row.localDateEpochDay, row.zoneId),
                    representativeImageUri = row.thumbnailUri,
                )
            }
            val next =
                if (rows.size > page.limit && selected.isNotEmpty()) {
                    val last = selected.last()
                    PageRequest(page.limit, PageCursor(last.occurredAt, last.id))
                } else null
            Page(summaries, next)
        }
    }

    /** Original implementation, kept as the "before" for measurements (PerfFlags.optimizedQueries = false). */
    private suspend fun pageLegacy(filter: TransactionFilter, page: PageRequest): Page<TransactionSummary> {
            val accounts = accountDao.listAll().associate { it.id to financialNames.accountName(it.id, it.name) }
            val categories = categoryDao.listAll().associate { it.id to financialNames.categoryName(it.id, it.name) }
            val rows = transactionDao.listActive()
            return PerfTrace.blocking(PerfTrace.PAGE_PROCESS) {
                val matching =
                    rows.map { it.toDomain() }
                        .filter { it.matches(filter) }
                        .filter { row ->
                            page.before?.let { cursor ->
                                row.occurred.epochMillis < cursor.epochMillis ||
                                    (row.occurred.epochMillis == cursor.epochMillis && row.id.value < cursor.id)
                            } ?: true
                        }
                        .sortedWith(compareByDescending<TransactionDetails> { it.occurred.epochMillis }.thenByDescending { it.id.value })
                val selected = matching.take(page.limit)
                val summaries = selected.map { it.toSummary(accounts, categories) }
                val next =
                    if (matching.size > page.limit && selected.isNotEmpty()) {
                        val last = selected.last()
                        PageRequest(page.limit, PageCursor(last.occurred.epochMillis, last.id.value))
                    } else null
                Page(summaries, next)
            }
    }

    override suspend fun create(command: CreateTransactionCommand): Outcome<TransactionId> {
        val fresh = freshCommand(command) ?: return missingReference(command)
        when (val valid = validator(fresh, settingsRepository.settings.first().currency, clock.nowEpochMillis())) {
            is Outcome.Failure -> return valid
            is Outcome.Success -> Unit
        }
        return persistenceOutcome("create_transaction") {
            val id = TransactionId(idGenerator.nextId())
            val now = clock.nowEpochMillis()
            transactionDao.create(fresh.toEntity(id, now, now), fresh.toImageEntities(id, now), TransactionSearchEntity(id.value, SearchText.normalize(fresh.note)))
            id
        }
    }

    override suspend fun update(command: UpdateTransactionCommand): Outcome<Unit> {
        val existing = transactionDao.findEntity(command.id.value)
            ?: return Outcome.Failure(DomainFailure.NotFound("transaction", command.id.value))
        val freshCreate = freshCommand(command.asCreateCommand()) ?: return missingReference(command.asCreateCommand())
        when (val valid = validator(freshCreate, settingsRepository.settings.first().currency, clock.nowEpochMillis())) {
            is Outcome.Failure -> return valid
            is Outcome.Success -> Unit
        }
        return persistenceOutcome("update_transaction") {
            val now = clock.nowEpochMillis()
            transactionDao.replace(
                freshCreate.toEntity(command.id, existing.createdAt, now).copy(deletedAt = existing.deletedAt),
                freshCreate.toImageEntities(command.id, now),
                TransactionSearchEntity(command.id.value, SearchText.normalize(freshCreate.note)),
            )
        }
    }

    override suspend fun markDeleted(id: TransactionId, deletedAt: Long): Outcome<DeletedTransaction> =
        persistenceOutcome("delete_transaction") {
            check(transactionDao.softDelete(id.value, deletedAt) == 1)
            DeletedTransaction(id, deletedAt)
        }

    override suspend fun restore(id: TransactionId): Outcome<Unit> =
        persistenceOutcome("restore_transaction") { check(transactionDao.restore(id.value, clock.nowEpochMillis()) == 1) }

    override suspend fun purgeDeleted(id: TransactionId): Outcome<PurgedTransactionMedia> {
        val row = transactionDao.detail(id.value) ?: return Outcome.Failure(DomainFailure.NotFound("transaction", id.value))
        if (row.transaction.deletedAt == null) return Outcome.Failure(DomainFailure.Conflict("transaction_not_deleted"))
        return persistenceOutcome("purge_transaction") {
            val media = row.images.map { it.contentUri }
            check(transactionDao.hardDelete(id.value) == 1)
            PurgedTransactionMedia(media)
        }
    }

    private suspend fun freshCommand(command: CreateTransactionCommand): CreateTransactionCommand? {
        val account = accountDao.findById(command.account.id.value) ?: return null
        val category = categoryDao.findById(command.category.id.value) ?: return null
        return command.copy(
            account = AccountRef(AccountId(account.id), AccountType.valueOf(account.type), !account.isArchived, CurrencyCode.of(account.currencyCode)),
            category = CategoryRef(CategoryId(category.id), TransactionType.valueOf(category.transactionType), !category.isArchived),
        )
    }

    private suspend fun missingReference(command: CreateTransactionCommand): Outcome.Failure =
        if (accountDao.findById(command.account.id.value) == null) {
            Outcome.Failure(DomainFailure.NotFound("account", command.account.id.value))
        } else Outcome.Failure(DomainFailure.NotFound("category", command.category.id.value))
}

internal fun String.toFtsMatchQuery(): String? =
    Regex("[\\p{L}\\p{N}]+")
        .findAll(this)
        .map { match -> "\"${match.value}\"*" }
        .toList()
        .takeIf { it.isNotEmpty() }
        ?.joinToString(" AND ")

private fun TransactionDetails.matches(filter: TransactionFilter): Boolean =
    (filter.range == null || occurred.localDateEpochDay in filter.range.startEpochDay..filter.range.endInclusiveEpochDay) &&
        (filter.type == null || type == filter.type) &&
        (filter.accountId == null || accountId == filter.accountId) &&
        (filter.categoryId == null || categoryId == filter.categoryId) &&
        (filter.noteQuery.isNullOrBlank() || note.orEmpty().contains(filter.noteQuery.trim(), ignoreCase = true))

private fun TransactionDetails.toSummary(accounts: Map<String, String>, categories: Map<String, String>) =
    TransactionSummary(id, type, amount, categories[categoryId.value].orEmpty(), accounts[accountId.value].orEmpty(), note, occurred, images.firstOrNull()?.mediaUri)

internal fun WidgetPhotoRow.toWidgetPhoto(financialNames: FinancialNameLocalizer) =
    WidgetPhoto(
        transactionId = TransactionId(transactionId),
        imageId = TransactionImageId(imageId),
        mediaUri = contentUri,
        amount = Money(amountMinor, CurrencyCode.of(currencyCode)),
        categoryName = financialNames.categoryName(categoryId, categoryName),
    )

internal fun MapPhotoRow.toMapPhoto(categoryNames: Map<String, String>) =
    MapPhoto(
        imageId = TransactionImageId(imageId),
        transactionId = TransactionId(transactionId),
        mediaUri = contentUri,
        location = PhotoLocation(
            point = GeoPoint(latitude, requireNotNull(longitude)),
            source = LocationSource.valueOf(requireNotNull(locationSource)),
            confirmedAtEpochMillis = requireNotNull(locationConfirmedAt),
            accuracyMeters = accuracyMeters,
            placeName = placeName,
        ),
        amount = Money(amountMinor, CurrencyCode.of(currencyCode)),
        categoryName = categoryNames[categoryId].orEmpty(),
        occurred = InstantAtZone(occurredAt, localDateEpochDay, zoneId),
    )

private fun CreateTransactionCommand.toEntity(id: TransactionId, createdAt: Long, updatedAt: Long) =
    TransactionEntity(
        id.value, type.name, amount.minorUnits, amount.currency.value, category.id.value, account.id.value,
        note?.trim()?.takeIf { it.isNotEmpty() }, occurred.epochMillis, occurred.localDateEpochDay, occurred.zoneId,
        createdAt, updatedAt, null,
    )

private fun CreateTransactionCommand.toImageEntities(transactionId: TransactionId, now: Long) =
    images.mapIndexed { position, image ->
        TransactionImageEntity(
            image.id.value, transactionId.value, image.mediaUri, position, image.mimeType, image.widthPx, image.heightPx,
            image.sizeBytes, image.capturedAt, image.location?.point?.latitude, image.location?.point?.longitude,
            image.location?.accuracyMeters, image.location?.placeName, image.location?.source?.name,
            image.location?.confirmedAtEpochMillis, now, now,
        )
    }
