package com.example.budget.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.budget.data.createTestDatabase
import com.example.budget.data.local.BudgetDatabase
import com.example.budget.data.repository.TransactionRepository
import com.example.budget.domain.model.HomeListItem
import com.example.budget.domain.model.Transaction
import com.example.budget.domain.model.TransactionType
import com.example.budget.ui.navigation.BudgetRoutes
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeViewModelTest {
    private lateinit var database: BudgetDatabase
    private lateinit var transactionRepository: TransactionRepository
    private lateinit var viewModel: HomeViewModel
    private var foodId: Long = 0
    private var partTimeId: Long = 0

    private val currentMonth: YearMonth = YearMonth.now()

    @Before
    fun setUp() {
        database = createTestDatabase()
        transactionRepository = TransactionRepository(database.transactionDao())
        runBlocking {
            foodId = database.categoryDao().getActiveByType(TransactionType.EXPENSE)
                .first { it.name == "Food" }.id
            partTimeId = database.categoryDao().getActiveByType(TransactionType.INCOME)
                .first { it.name == "Part-time" }.id
        }
        viewModel = HomeViewModel(transactionRepository, SavedStateHandle())
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        database.close()
    }

    private suspend fun insert(
        type: TransactionType,
        amountMinor: Long,
        date: LocalDate,
        note: String = "",
        createdAtMillis: Long = 1,
    ): Long = transactionRepository.insertTransaction(
        Transaction(
            id = 0,
            type = type,
            amountMinor = amountMinor,
            categoryId = if (type == TransactionType.EXPENSE) foodId else partTimeId,
            note = note,
            date = date,
            createdAtMillis = createdAtMillis,
        ),
    )

    private suspend fun awaitState(predicate: (HomeUiState) -> Boolean): HomeUiState =
        withTimeout(5_000) { viewModel.uiState.first(predicate) }

    @Test
    fun emptyMonth_showsZeroSummaryAndNoItems() = runBlocking {
        val state = awaitState { !it.isLoading && it.month == currentMonth }

        assertEquals(0L, state.summary.incomeMinor)
        assertEquals(0L, state.summary.expensesMinor)
        assertEquals(0L, state.summary.netMinor)
        assertTrue(state.items.isEmpty())
    }

    @Test
    fun currentMonth_aggregatesSummaryAndGroupsByDateNewestFirst() = runBlocking {
        val first = currentMonth.atDay(1)
        val second = currentMonth.atDay(2)
        val olderId = insert(TransactionType.EXPENSE, 420, first, note = "Misc")
        val newerId = insert(TransactionType.INCOME, 18600, second, note = "Gig", createdAtMillis = 2)
        val sameDayId = insert(TransactionType.EXPENSE, 1500, second, note = "Lunch", createdAtMillis = 3)

        val state = awaitState {
            !it.isLoading && it.month == currentMonth && it.items.isNotEmpty()
        }

        assertEquals(18600L, state.summary.incomeMinor)
        assertEquals(1920L, state.summary.expensesMinor)
        assertEquals(16680L, state.summary.netMinor)

        assertEquals(5, state.items.size)
        assertEquals(HomeListItem.DayHeader(second, 1500, 18600), state.items[0])
        val secondDayEntries = (state.items[1] as HomeListItem.Entry).transaction.transaction
        assertEquals(sameDayId, secondDayEntries.id)
        assertEquals(newerId, (state.items[2] as HomeListItem.Entry).transaction.transaction.id)
        assertEquals(HomeListItem.DayHeader(first, 420, 0), state.items[3])
        assertEquals(olderId, (state.items[4] as HomeListItem.Entry).transaction.transaction.id)
    }

    @Test
    fun negativeBalance_isShownAsNetMinor() = runBlocking {
        insert(TransactionType.EXPENSE, 5000, currentMonth.atDay(1))

        val state = awaitState {
            !it.isLoading && it.month == currentMonth && it.items.isNotEmpty()
        }

        assertEquals(-5000L, state.summary.netMinor)
    }

    @Test
    fun selectingPreviousMonth_showsOnlyThatMonthsEntries() = runBlocking {
        val previousMonth = currentMonth.minusMonths(1)
        insert(TransactionType.EXPENSE, 1000, currentMonth.atDay(1), note = "Current")
        insert(TransactionType.EXPENSE, 2000, previousMonth.atDay(15), note = "Previous")
        awaitState { !it.isLoading && it.month == currentMonth && it.items.isNotEmpty() }

        viewModel.onMonthSelected(previousMonth)
        val state = awaitState { !it.isLoading && it.month == previousMonth && it.items.isNotEmpty() }

        assertEquals(previousMonth, state.month)
        assertEquals(2000L, state.summary.expensesMinor)
        assertEquals(0L, state.summary.incomeMinor)
        val entries = state.items.filterIsInstance<HomeListItem.Entry>()
        assertEquals(1, entries.size)
        assertEquals("Previous", entries.single().transaction.transaction.note)

        viewModel.onMonthSelected(currentMonth)
        val back = awaitState { !it.isLoading && it.month == currentMonth && it.items.isNotEmpty() }
        assertEquals(1000L, back.summary.expensesMinor)
    }

    @Test
    fun selectingFutureMonth_isIgnored() = runBlocking {
        awaitState { !it.isLoading && it.month == currentMonth }

        viewModel.onMonthSelected(currentMonth.plusMonths(1))

        assertFalse(viewModel.uiState.value.month.isAfter(currentMonth))
        assertEquals(currentMonth, viewModel.uiState.value.month)
    }

    @Test
    fun entryToggle_expandsOneEntryAtATime() = runBlocking {
        val first = insert(TransactionType.EXPENSE, 500, currentMonth.atDay(1))
        val second = insert(TransactionType.EXPENSE, 700, currentMonth.atDay(2))
        awaitState { !it.isLoading && it.month == currentMonth && it.items.isNotEmpty() }

        viewModel.onEntryToggle(first)
        var state = awaitState { it.expandedEntryId == first }
        assertEquals(first, state.expandedEntryId)

        viewModel.onEntryToggle(second)
        state = awaitState { it.expandedEntryId == second }
        assertEquals(second, state.expandedEntryId)

        viewModel.onEntryToggle(second)
        state = awaitState { it.expandedEntryId == null }
        assertNull(state.expandedEntryId)
    }

    @Test
    fun deleteEntry_removesItAndUndoRestoresTheSameEntry() = runBlocking {
        val id = insert(TransactionType.EXPENSE, 1500, currentMonth.atDay(1), note = "Lunch")
        awaitState { !it.isLoading && it.month == currentMonth && it.items.isNotEmpty() }
        viewModel.onEntryToggle(id)
        awaitState { it.expandedEntryId == id }
        val transaction = transactionRepository.getTransaction(id)!!

        viewModel.onDeleteEntry(transaction)
        val afterDelete = awaitState { state ->
            state.pendingUndo?.id == id &&
                state.items.filterIsInstance<HomeListItem.Entry>()
                    .none { it.transaction.transaction.id == id } &&
                state.summary.expensesMinor == 0L
        }
        assertNull(afterDelete.expandedEntryId)
        assertEquals(0L, afterDelete.summary.expensesMinor)

        viewModel.onUndoDelete()
        val afterUndo = awaitState { state ->
            state.pendingUndo == null &&
                state.items.filterIsInstance<HomeListItem.Entry>()
                    .any { it.transaction.transaction.id == id } &&
                state.summary.expensesMinor == 1500L
        }
        assertEquals(1500L, afterUndo.summary.expensesMinor)
    }

    @Test
    fun undoDismissed_clearsPendingUndoWithoutRestoring() = runBlocking {
        val id = insert(TransactionType.EXPENSE, 800, currentMonth.atDay(1))
        awaitState { !it.isLoading && it.month == currentMonth && it.items.isNotEmpty() }
        val transaction = transactionRepository.getTransaction(id)!!

        viewModel.onDeleteEntry(transaction)
        awaitState { it.pendingUndo?.id == id }

        viewModel.onUndoDismissed()
        val state = awaitState { ui ->
            ui.pendingUndo == null && ui.items.filterIsInstance<HomeListItem.Entry>()
                .none { it.transaction.transaction.id == id }
        }

        assertTrue(state.items.filterIsInstance<HomeListItem.Entry>().none { it.transaction.transaction.id == id })
        assertNull(transactionRepository.getTransaction(id))
    }

    @Test
    fun monthArgument_opensHomeOnThatMonth() = runBlocking {
        val previousMonth = currentMonth.minusMonths(1)
        val argumentViewModel = HomeViewModel(
            transactionRepository,
            SavedStateHandle(mapOf(BudgetRoutes.HOME_MONTH_ARG to previousMonth.toString())),
        )

        val state = withTimeout(5_000) {
            argumentViewModel.uiState.first { !it.isLoading && it.month == previousMonth }
        }

        assertEquals(previousMonth, state.month)
        argumentViewModel.viewModelScope.cancel()
    }

    @Test
    fun changingMonth_collapsesExpandedEntry() = runBlocking {
        val id = insert(TransactionType.EXPENSE, 500, currentMonth.atDay(1))
        awaitState { !it.isLoading && it.month == currentMonth && it.items.isNotEmpty() }
        viewModel.onEntryToggle(id)
        awaitState { it.expandedEntryId == id }

        val previousMonth = currentMonth.minusMonths(1)
        viewModel.onMonthSelected(previousMonth)

        val state = awaitState { !it.isLoading && it.month == previousMonth }
        assertNull(state.expandedEntryId)
    }
}
