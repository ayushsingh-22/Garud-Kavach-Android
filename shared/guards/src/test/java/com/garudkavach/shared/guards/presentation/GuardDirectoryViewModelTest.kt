package com.garudkavach.shared.guards.presentation

import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.GuardStatus
import com.garudkavach.shared.guards.data.GuardDraft
import com.garudkavach.shared.guards.data.GuardPhoto
import com.garudkavach.shared.guards.data.GuardRepository
import java.time.LocalDate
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
class GuardDirectoryViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `filters combine status expiry and search accurately`() {
        val guards = listOf(
            sampleGuard(1, "Aarav", GuardStatus.ACTIVE, "2026-08-10T00:00:00Z"),
            sampleGuard(2, "Aarav", GuardStatus.INACTIVE, "2027-08-10T00:00:00Z"),
            sampleGuard(3, "Kabir", GuardStatus.ACTIVE, null),
        )
        val today = LocalDate.of(2026, 7, 27)

        assertEquals(listOf(1), filterGuards(guards, "aarav", GuardListFilter.ACTIVE, today).map { it.id })
        assertEquals(listOf(1), filterGuards(guards, "", GuardListFilter.EXPIRING, today).map { it.id })
    }

    @Test
    fun `create adds returned guard and closes editor`() = runTest(dispatcher) {
        val repository = FakeGuardRepository(listOf(sampleGuard(1)))
        repository.createdGuard = sampleGuard(2, "New Guard")
        val viewModel = GuardDirectoryViewModel(repository)
        advanceUntilIdle()

        viewModel.openCreate()
        viewModel.saveGuard(validDraft(), null)
        advanceUntilIdle()

        assertEquals(listOf(1, 2), viewModel.uiState.value.guards.map { it.id })
        assertFalse(viewModel.uiState.value.editorOpen)
        assertEquals(2, viewModel.uiState.value.selectedGuardId)
    }

    @Test
    fun `invalid create remains local and does not call repository`() = runTest(dispatcher) {
        val repository = FakeGuardRepository(emptyList())
        val viewModel = GuardDirectoryViewModel(repository)
        advanceUntilIdle()

        viewModel.openCreate()
        viewModel.saveGuard(GuardDraft(name = "", hourlyRate = "bad"), null)
        advanceUntilIdle()

        assertEquals(0, repository.createCalls)
        assertFalse(viewModel.uiState.value.formErrors.isValid)
        assertEquals(true, viewModel.uiState.value.editorOpen)
    }

    @Test
    fun `assignment updates directory after successful backend call`() = runTest(dispatcher) {
        val repository = FakeGuardRepository(listOf(sampleGuard(9)))
        val viewModel = GuardDirectoryViewModel(repository)
        advanceUntilIdle()

        viewModel.requestAssignment(9)
        viewModel.assignToQuery(44)
        advanceUntilIdle()

        assertEquals(44, viewModel.uiState.value.guards.single().assignedQueryId)
        assertNull(viewModel.uiState.value.assignGuardId)
        assertEquals(9 to 44, repository.lastAssignment)
    }
}

private class FakeGuardRepository(
    private val initialGuards: List<Guard>,
) : GuardRepository {
    var createdGuard: Guard = sampleGuard(99)
    var createCalls = 0
    var lastAssignment: Pair<Int, Int>? = null

    override suspend fun getGuards(): AppResult<List<Guard>> = AppResult.Success(initialGuards)

    override suspend fun createGuard(draft: GuardDraft, photo: GuardPhoto?): AppResult<Guard> {
        createCalls++
        return AppResult.Success(createdGuard)
    }

    override suspend fun updateGuard(id: Int, draft: GuardDraft, photo: GuardPhoto?): AppResult<Guard> =
        AppResult.Success(sampleGuard(id, draft.name, draft.status))

    override suspend fun deleteGuard(id: Int): AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun assignGuard(id: Int, queryId: Int): AppResult<Unit> {
        lastAssignment = id to queryId
        return AppResult.Success(Unit)
    }
}

private fun validDraft() = GuardDraft(
    name = "New Guard",
    licenseExpiry = LocalDate.now().plusYears(1).toString(),
    hourlyRate = "200",
)

private fun sampleGuard(
    id: Int,
    name: String = "Guard $id",
    status: GuardStatus = GuardStatus.ACTIVE,
    expiry: String? = "2027-07-27T00:00:00Z",
): Guard = Guard(
    id = id,
    name = name,
    licenseExpiry = expiry,
    status = status,
    hourlyRate = 200.0,
)
