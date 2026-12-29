package com.djphy.quotemate.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Customer(
    val id: String,
    val name: String,
    val phone: String,
    val gstin: String = "",
)

data class BusinessProfile(
    val name: String = "",
    val address: String = "",
    val phone: String = "",
    val gstin: String = "",
    val bankName: String = "",
    val accountNumber: String = "",
    val ifsc: String = "",
    val terms: String = DEFAULT_TERMS,
    val advancePercent: Int = 70,
    val quoteValidDays: Int = 15,
    /** Name of the PDF style. Kept as text because the styles themselves belong to the document module. */
    val documentStyle: String = "",
) {
    val isComplete: Boolean get() = name.isNotBlank()

    /** Only a GST-registered business may charge GST or issue a tax invoice. */
    val isGstRegistered: Boolean get() = Gstin.isValid(gstin)

    companion object {
        const val DEFAULT_TERMS = "70% advance on confirmation, 30% on delivery."
    }
}

object Gstin {
    private val Pattern = Regex("""\d{2}[A-Z]{5}\d{4}[A-Z][1-9A-Z]Z[0-9A-Z]""")

    fun isValid(value: String): Boolean = Pattern.matches(value)

    /** The first two digits of a GSTIN are the state code. */
    fun stateCode(value: String): String? = value.takeIf(::isValid)?.take(2)

    fun normalise(value: String): String = value.filter { it.isLetterOrDigit() }.uppercase().take(15)
}
