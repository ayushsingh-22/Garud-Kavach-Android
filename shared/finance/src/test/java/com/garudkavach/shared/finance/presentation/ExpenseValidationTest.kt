package com.garudkavach.shared.finance.presentation

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExpenseValidationTest {
    private val today = LocalDate.parse("2026-07-27")

    @Test fun `valid expense passes`() = assertNull(validateExpense(ExpenseDraft("Travel", "Fuel", "1500", "2026-07-27"), today))

    @Test
    fun `future expense is rejected`() {
        assertEquals(
            "Expense date cannot be in the future.",
            validateExpense(ExpenseDraft("Travel", "Fuel", "1500", "2026-07-28"), today),
        )
    }

    @Test
    fun `zero expense is rejected`() {
        assertEquals(
            "Amount must be greater than zero.",
            validateExpense(ExpenseDraft("Travel", "Fuel", "0", "2026-07-27"), today),
        )
    }
}
