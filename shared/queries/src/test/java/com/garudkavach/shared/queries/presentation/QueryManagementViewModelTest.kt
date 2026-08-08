package com.garudkavach.shared.queries.presentation

import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.network.model.AutoAssignResult
import com.garudkavach.core.network.model.BookingQuery
import com.garudkavach.core.network.model.QueryStatus
import com.garudkavach.core.network.model.UpdateStatusResponse
import com.garudkavach.shared.queries.data.QueryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QueryManagementViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial load exposes backend queries`() = runTest(dispatcher) {
        val repository = FakeQueryRepository(queries = listOf(sampleQuery(1), sampleQuery(2)))
        val viewModel = QueryManagementViewModel(repository)

        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(listOf(1, 2), viewModel.uiState.value.queries.map { it.id })
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `search and status filters are combined`() {
        val queries = listOf(
            sampleQuery(1, name = "Riya", status = QueryStatus.PENDING),
            sampleQuery(2, name = "Riya", status = QueryStatus.RESOLVED),
            sampleQuery(3, name = "Kabir", status = QueryStatus.PENDING),
        )

        val result = filterQueries(queries, searchText = "riya", status = QueryStatus.PENDING)

        assertEquals(listOf(1), result.map { it.id })
    }

    @Test
    fun `status update merges returned assignment and clears mutation`() = runTest(dispatcher) {
        val repository = FakeQueryRepository(queries = listOf(sampleQuery(10)))
        repository.updateResult = AppResult.Success(
            UpdateStatusResponse(
                status = "success",
                assignedGuards = listOf(com.garudkavach.core.network.model.AssignedGuard(4, "Dev")),
                assignMessage = "Assigned one guard",
            ),
        )
        val viewModel = QueryManagementViewModel(repository)
        advanceUntilIdle()

        viewModel.updateStatus(10, QueryStatus.RESOLVED)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(QueryStatus.RESOLVED, state.queries.single().status)
        assertEquals("Dev", state.queries.single().assignedGuards.single().guardName)
        assertEquals("Assigned one guard", state.noticeMessage)
        assertNull(state.mutatingQueryId)
    }
}

private class FakeQueryRepository(
    private val queries: List<BookingQuery>,
) : QueryRepository {
    var updateResult: AppResult<UpdateStatusResponse> = AppResult.Success(UpdateStatusResponse("success"))
    var assignResult: AppResult<AutoAssignResult> = AppResult.Success(AutoAssignResult(emptyList(), "Assigned"))

    override suspend fun getQueries(): AppResult<List<BookingQuery>> = AppResult.Success(queries)

    override suspend fun updateStatus(
        queryId: Int,
        status: QueryStatus,
    ): AppResult<UpdateStatusResponse> = updateResult

    override suspend fun autoAssign(queryId: Int): AppResult<AutoAssignResult> = assignResult
}

private fun sampleQuery(
    id: Int,
    name: String = "Test Customer",
    status: QueryStatus = QueryStatus.PENDING,
): BookingQuery = BookingQuery(
    id = id,
    name = name,
    serviceType = "Residential Security",
    submittedAt = "2026-07-27T08:30:00Z",
    status = status,
)
