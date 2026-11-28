package com.example.model

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.round

data class ToyQuantityValidation(
    val quantity: Long?,
    val errorMessage: String?
)

data class DivisorValidation(
    val divisor: Double?,
    val isZero: Boolean,
    val validationMessage: String?
)

object MaterialCalculationEngine {
    private val WHOLE_NUMBER_REGEX = Regex("^[0-9]+$")

    fun validateToyQuantity(raw: String): ToyQuantityValidation {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return ToyQuantityValidation(null, "Quantity is required (min 1)")
        }
        if (!WHOLE_NUMBER_REGEX.matches(trimmed)) {
            return ToyQuantityValidation(null, "Enter a positive whole number (minimum 1)")
        }
        val parsed = trimmed.toLongOrNull()
            ?: return ToyQuantityValidation(null, "Enter a valid whole number")
        if (parsed < 1L) {
            return ToyQuantityValidation(null, "Quantity must be at least 1")
        }
        return ToyQuantityValidation(parsed, null)
    }

    fun validateDivisor(raw: String, showEmptyError: Boolean = false): DivisorValidation {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return DivisorValidation(
                divisor = null,
                isZero = false,
                validationMessage = if (showEmptyError) "Enter divisor (> 0)" else null
            )
        }
        val parsed = trimmed.toDoubleOrNull()
        return when {
            parsed == null || parsed.isNaN() || parsed.isInfinite() -> DivisorValidation(
                divisor = null,
                isZero = false,
                validationMessage = "Enter a valid number"
            )
            parsed == 0.0 -> DivisorValidation(
                divisor = null,
                isZero = true,
                validationMessage = "Cannot divide by zero"
            )
            parsed < 0.0 -> DivisorValidation(
                divisor = null,
                isZero = false,
                validationMessage = "Divisor must be greater than 0"
            )
            else -> DivisorValidation(
                divisor = parsed,
                isZero = false,
                validationMessage = null
            )
        }
    }

    fun roundTo4(value: Double): Double =
        round(value * 10_000.0) / 10_000.0

    fun computeCumulativeTotal(qtyPerToyGrams: Double, toyQuantity: Long): Double {
        if (toyQuantity <= 0L || qtyPerToyGrams < 0.0) return 0.0
        return roundTo4(qtyPerToyGrams * toyQuantity.toDouble())
    }

    fun computeDivisionResult(cumulativeTotal: Double, divisor: Double): Double? {
        if (divisor <= 0.0 || divisor.isNaN() || divisor.isInfinite()) return null
        return roundTo4(cumulativeTotal / divisor)
    }

    fun formatQuantity(value: Double): String {
        val formatter = DecimalFormat("#,##0.####")
        return formatter.format(roundTo4(value))
    }

    fun formatTimestamp(millis: Long): String {
        if (millis <= 0L) return "-"
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(millis))
    }
}
