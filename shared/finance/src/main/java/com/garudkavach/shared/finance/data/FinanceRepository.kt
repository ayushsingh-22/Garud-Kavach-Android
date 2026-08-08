package com.garudkavach.shared.finance.data

import com.garudkavach.core.common.dispatcher.DispatcherProvider
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.network.api.FinanceApi
import com.garudkavach.core.network.model.*
import com.garudkavach.core.network.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

interface FinanceRepository {
    suspend fun overview(month: String): AppResult<FinanceOverview>
    suspend fun invoices(status: String?): AppResult<List<Invoice>>
    suspend fun invoice(id: Int): AppResult<Invoice>
    suspend fun updateInvoice(id: Int, status: String): AppResult<Unit>
    suspend fun expenses(): AppResult<List<Expense>>
    suspend fun expense(id: Int): AppResult<Expense>
    suspend fun createExpense(request: ExpenseRequest): AppResult<Expense>
    suspend fun payroll(month: String): AppResult<List<Payroll>>
    suspend fun payrollDetail(id: Int): AppResult<Payroll>
    suspend fun updatePayroll(id: Int, status: String): AppResult<Unit>
}

@Singleton
class DefaultFinanceRepository @Inject constructor(private val api: FinanceApi, private val dispatchers: DispatcherProvider) : FinanceRepository {
    override suspend fun overview(month: String) = safeApiCall(dispatchers) { api.getOverview(month) }
    override suspend fun invoices(status: String?) = safeApiCall(dispatchers) { api.getInvoices(status) }
    override suspend fun invoice(id: Int) = safeApiCall(dispatchers) { api.getInvoiceDetail(id) }
    override suspend fun updateInvoice(id: Int, status: String) = safeApiCall(dispatchers) { api.updateInvoiceStatus(id, StatusUpdate(status)) }
    override suspend fun expenses() = safeApiCall(dispatchers) { api.getExpenses() }
    override suspend fun expense(id: Int) = safeApiCall(dispatchers) { api.getExpenseDetail(id) }
    override suspend fun createExpense(request: ExpenseRequest) = safeApiCall(dispatchers) { api.createExpense(request) }
    override suspend fun payroll(month: String) = safeApiCall(dispatchers) { api.getPayrollForFinance(month) }
    override suspend fun payrollDetail(id: Int) = safeApiCall(dispatchers) { api.getPayrollDetail(id) }
    override suspend fun updatePayroll(id: Int, status: String) = safeApiCall(dispatchers) { api.updatePayrollStatus(id, StatusUpdate(status)) }
}
