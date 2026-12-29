package com.anurag.activestudent.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NormalizePhoneTest {
    @Test fun indianNumbersInAnyCommonFormat() {
        listOf("9876543210", "+91 98765 43210", "+91-9876543210", "09876543210", "0091 9876543210", "919876543210")
            .forEach { assertEquals(it, "919876543210", normalizePhone(it)) }
    }

    @Test fun otherCountriesKeepTheirCode() = assertEquals("14155550123", normalizePhone("+1 (415) 555-0123"))

    @Test fun rejectsNonNumbers() {
        listOf("", "12345", "abc", "1234567890", "+0 12345678901").forEach { assertNull(it, normalizePhone(it)) }
    }

    @Test fun prettyPrintsIndianNumbers() = assertEquals("+91 98765 43210", prettyPhone("919876543210"))
}
