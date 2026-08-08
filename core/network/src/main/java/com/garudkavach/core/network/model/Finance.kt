package com.garudkavach.core.network.model

import kotlinx.serialization.Serializable

@Serializable
data class Invoice(
    val id: Int,
    val queryId: Int? = null,
    val clientName: String? = null,
    val clientEmail: String? = null,
    val clientPhone: String? = null,
    val service: String? = null,
    val amount: Double,
    val status: String,
    val issuedAt: String,
    val paidAt: String? = null,
    val paymentRef: String? = null,
    val numGuards: Int? = null,
    val durationType: String? = null,
    val durationValue: Double? = null,
    val cameraRequired: Boolean? = null,
    val vehicleRequired: Boolean? = null,
    val firstAid: Boolean? = null,
    val walkieTalkie: Boolean? = null,
    val bulletProof: Boolean? = null,
    val fireSafety: Boolean? = null,
    val cost: Double? = null,
    val message: String? = null,
)

@Serializable
data class Expense(
    val id: Int,
    val category: String? = null,
    val description: String? = null,
    val amount: Double,
    val expenseDate: String,
    val addedBy: Int? = null,
    val addedById: Int? = null,
    val addedByName: String? = null,
    val addedByEmail: String? = null,
    val createdAt: String,
)

@Serializable
data class ExpenseRequest(
    val category: String? = null,
    val description: String? = null,
    val amount: Double,
    val expenseDate: String,
)

@Serializable
data class PayrollShiftSummary(
    val id: Int,
    val date: String,
    val startTime: String? = null,
    val endTime: String? = null,
    val actualHours: Double = 0.0,
    val overtimeHours: Double = 0.0,
    val paidHours: Double = 0.0,
    val status: String,
    val clientName: String? = null,
)

@Serializable
data class Payroll(
    val id: Int? = null,
    val guardId: Int,
    val guardName: String? = null,
    val guardPhone: String? = null,
    val guardEmail: String? = null,
    val month: String,
    val totalHours: Double,
    val overtimeHours: Double,
    val paidHours: Double,
    val ratePerHour: Double,
    val totalPay: Double,
    val status: String,
    val shifts: List<PayrollShiftSummary> = emptyList(),
)

@Serializable data class StatusUpdate(val status: String)

@Serializable data class FinanceTrend(val month: String, val revenue: Double, val expenses: Double, val profit: Double)
@Serializable data class FinanceTransaction(val id: Int, val type: String, val description: String, val amount: Double, val status: String, val date: String, val category: String)
@Serializable data class CategoryBreakdown(val category: String, val amount: Double)

@Serializable
data class FinanceOverview(
    val currentMonth: String,
    val revenue: Double,
    val expenses: Double,
    val profit: Double,
    val trends: List<FinanceTrend> = emptyList(),
    val trendMonths: Int,
    val recentTransactions: List<FinanceTransaction> = emptyList(),
    val categoryBreakdown: List<CategoryBreakdown> = emptyList(),
    val catScope: String,
    val outstandingAmount: Double,
    val outstandingCount: Int,
    val totalCollected: Double,
)

@Serializable data class FinanceReport(val month: String, val revenue: Double, val expenses: Double, val profit: Double)
