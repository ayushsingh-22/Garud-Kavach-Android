package com.garudkavach.core.network.api

import com.garudkavach.core.network.model.Expense
import com.garudkavach.core.network.model.ExpenseRequest
import com.garudkavach.core.network.model.FinanceOverview
import com.garudkavach.core.network.model.FinanceReport
import com.garudkavach.core.network.model.Invoice
import com.garudkavach.core.network.model.Payroll
import com.garudkavach.core.network.model.StatusUpdate
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Finance + SuperAdmin — `RequireRole("superadmin", "finance")`. */
interface FinanceApi {
    @GET("api/finance/invoices")
    suspend fun getInvoices(@Query("status") status: String? = null): List<Invoice>

    @GET("api/finance/invoices/{id}")
    suspend fun getInvoiceDetail(@Path("id") id: Int): Invoice

    @PUT("api/finance/invoices/{id}")
    suspend fun updateInvoiceStatus(@Path("id") id: Int, @Body body: StatusUpdate)

    @GET("api/finance/reports")
    suspend fun getReports(@Query("month") month: String): FinanceReport

    @GET("api/finance/overview")
    suspend fun getOverview(@Query("month") month: String): FinanceOverview

    @POST("api/finance/expenses")
    suspend fun createExpense(@Body body: ExpenseRequest): Expense

    @GET("api/finance/expenses")
    suspend fun getExpenses(): List<Expense>

    @GET("api/finance/expenses/{id}")
    suspend fun getExpenseDetail(@Path("id") id: Int): Expense

    @GET("api/finance/payroll")
    suspend fun getPayrollForFinance(@Query("month") month: String? = null): List<Payroll>

    @GET("api/finance/payroll/{id}")
    suspend fun getPayrollDetail(@Path("id") id: Int): Payroll

    @PUT("api/finance/payroll/{id}")
    suspend fun updatePayrollStatus(@Path("id") id: Int, @Body body: StatusUpdate)
}
