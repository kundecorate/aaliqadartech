package com.example

import com.example.model.MaterialCalculationEngine
import com.example.model.MaterialCalculationLineItem
import com.example.model.MaterialCalculationRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MaterialCalculationEngineTest {

    @Test
    fun validateToyQuantity_acceptsPositiveWholeNumbers() {
        val one = MaterialCalculationEngine.validateToyQuantity("1")
        assertEquals(1L, one.quantity)
        assertNull(one.errorMessage)

        val batch = MaterialCalculationEngine.validateToyQuantity("  250 ")
        assertEquals(250L, batch.quantity)
        assertNull(batch.errorMessage)
    }

    @Test
    fun validateToyQuantity_rejectsZeroNegativeDecimalAndBlank() {
        val zero = MaterialCalculationEngine.validateToyQuantity("0")
        assertNull(zero.quantity)
        assertNotNull(zero.errorMessage)

        val negative = MaterialCalculationEngine.validateToyQuantity("-5")
        assertNull(negative.quantity)
        assertNotNull(negative.errorMessage)

        val decimal = MaterialCalculationEngine.validateToyQuantity("12.5")
        assertNull(decimal.quantity)
        assertNotNull(decimal.errorMessage)

        val blank = MaterialCalculationEngine.validateToyQuantity("   ")
        assertNull(blank.quantity)
        assertNotNull(blank.errorMessage)
    }

    @Test
    fun validateDivisor_handlesZeroWithFriendlyValidationMessage() {
        val zero = MaterialCalculationEngine.validateDivisor("0")
        assertNull(zero.divisor)
        assertTrue(zero.isZero)
        assertEquals("Cannot divide by zero", zero.validationMessage)

        val zeroDecimal = MaterialCalculationEngine.validateDivisor("0.00")
        assertNull(zeroDecimal.divisor)
        assertTrue(zeroDecimal.isZero)
        assertEquals("Cannot divide by zero", zeroDecimal.validationMessage)
    }

    @Test
    fun validateDivisor_handlesPositiveNegativeBlankAndInvalid() {
        val valid = MaterialCalculationEngine.validateDivisor("100")
        assertEquals(100.0, valid.divisor!!, 0.0001)
        assertFalse(valid.isZero)
        assertNull(valid.validationMessage)

        val validDecimal = MaterialCalculationEngine.validateDivisor("25.5")
        assertEquals(25.5, validDecimal.divisor!!, 0.0001)
        assertNull(validDecimal.validationMessage)

        val negative = MaterialCalculationEngine.validateDivisor("-10")
        assertNull(negative.divisor)
        assertFalse(negative.isZero)
        assertNotNull(negative.validationMessage)

        val blankQuiet = MaterialCalculationEngine.validateDivisor("", showEmptyError = false)
        assertNull(blankQuiet.divisor)
        assertNull(blankQuiet.validationMessage)

        val blankRequired = MaterialCalculationEngine.validateDivisor("", showEmptyError = true)
        assertNull(blankRequired.divisor)
        assertNotNull(blankRequired.validationMessage)
    }

    @Test
    fun computeCumulativeAndDivision_calculatesAccuratelyAndGuardsZero() {
        val cumulative = MaterialCalculationEngine.computeCumulativeTotal(
            qtyPerToyGrams = 35.25,
            toyQuantity = 12L
        )
        assertEquals(423.0, cumulative, 0.0001)

        val skeins = MaterialCalculationEngine.computeDivisionResult(cumulative, 100.0)
        assertNotNull(skeins)
        assertEquals(4.23, skeins!!, 0.0001)

        assertNull(MaterialCalculationEngine.computeDivisionResult(cumulative, 0.0))
        assertNull(MaterialCalculationEngine.computeDivisionResult(cumulative, -2.0))
        assertNull(MaterialCalculationEngine.computeDivisionResult(cumulative, Double.NaN))
    }

    @Test
    fun lineItem_toMap_serializesExpectedFields() {
        val item = MaterialCalculationLineItem(
            materialId = "mat-1",
            colourName = "Soft Pink",
            colourCode = "YRN-101",
            qtyPerToyGrams = 25.0,
            cumulativeTotalGrams = 250.0,
            divisor = 50.0,
            calculatedResult = 5.0
        )
        val map = item.toMap()
        assertEquals("mat-1", map["materialId"])
        assertEquals("Soft Pink", map["colourName"])
        assertEquals("YRN-101", map["colourCode"])
        assertEquals(25.0, map["qtyPerToyGrams"])
        assertEquals(250.0, map["cumulativeTotalGrams"])
        assertEquals(50.0, map["divisor"])
        assertEquals(5.0, map["calculatedResult"])

        val record = MaterialCalculationRecord(
            id = "calc-1",
            toyId = "toy-1",
            toyName = "Bunny",
            toyCode = "CR-01",
            toyQuantity = 10L,
            items = listOf(item),
            totalCumulativeGrams = 250.0,
            calculatedAtMillis = 1_700_000_000_000L
        )
        assertEquals(10L, record.toyQuantity)
        assertEquals(1, record.items.size)
    }
}
