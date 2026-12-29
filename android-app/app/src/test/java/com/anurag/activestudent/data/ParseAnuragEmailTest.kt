package com.anurag.activestudent.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class ParseAnuragEmailTest {
    private val dec2026 = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 29) }
    private val may2027 = Calendar.getInstance().apply { set(2027, Calendar.MAY, 1) }

    @Test fun regularAndLateralEntryShareYearRule() {
        val r = parseAnuragEmail("24eg105r62@anurag.edu.in", dec2026)
        assertEquals("3rd Year", r.yearOfStudy); assertEquals("CSE", r.branch); assertEquals("R", r.section); assertEquals("24", r.batch)
        val le = parseAnuragEmail("24EG505R62@anurag.edu.in", dec2026)
        assertEquals("3rd Year", le.yearOfStudy); assertEquals("CSE (Lateral Entry)", le.branch)
    }

    @Test fun yearBoundaries() {
        assertEquals("1st Year", parseAnuragEmail("26eg112a01@anurag.edu.in", dec2026).yearOfStudy)
        assertEquals("Information Technology", parseAnuragEmail("26eg112a01@anurag.edu.in", dec2026).branch)
        assertEquals("1st Year", parseAnuragEmail("26eg112a01@anurag.edu.in", may2027).yearOfStudy) // academic year starts July
        assertEquals("Alumni", parseAnuragEmail("22eg104b10@anurag.edu.in", dec2026).yearOfStudy)
    }

    @Test fun unknownBranchAndNonStudent() {
        assertEquals("", parseAnuragEmail("24eg108c11@anurag.edu.in", dec2026).branch)
        assertEquals("", parseAnuragEmail("someone@gmail.com", dec2026).batch)
    }

    @Test fun searchKeywordsMatchAnyNameWordAndRollPiece() {
        val kw = searchKeywords("TEJ ROHIT PARUCHURI", "24EG105R02")
        listOf("tej", "ro", "paru", "paruchuri", "24eg", "105r02", "r02").forEach { assert(it in kw) { it } }
        listOf("t", "uchuri", "x").forEach { assert(it !in kw) { it } }
        assertEquals(emptyList<String>(), searchKeywords("", ""))
    }
}
