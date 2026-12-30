package fi.jspit.expensecalculator.i18n

import fi.jspit.expensecalculator.domain.round
import fi.jspit.expensecalculator.domain.toPercent
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

enum class Language(val code: String, val locale: Locale) {
    EN("en", Locale.UK),
    FI("fi", Locale.of("fi", "FI")),
    ;

    companion object {
        fun of(code: String?): Language = entries.firstOrNull { it.code == code } ?: EN

        /** The language of the operating system if supported, otherwise English. */
        fun system(): Language = if (Locale.getDefault().language == "fi") FI else EN
    }
}

/**
 * Number and date formatting for one language. Money is shown in euros with two decimals: `1 234,50 €` in Finnish
 * and `€1,234.50` in English. Values are rounded half away from zero only here, never in calculations.
 */
class Formats(val language: Language) {
    private val group = if (language == Language.FI) '\u00A0' else ','
    private val decimal = if (language == Language.FI) ',' else '.'

    private fun grouped(value: BigDecimal, decimals: Int): String {
        val pattern = if (decimals == 0) "#,##0" else "#,##0." + "0".repeat(decimals)
        val format = DecimalFormat(pattern, DecimalFormatSymbols(Locale.ROOT)).apply {
            roundingMode = RoundingMode.HALF_UP
            isParseBigDecimal = true
        }
        // Plain hyphen-minus and a no-break space keep the text printable in PDFs and readable by screen readers.
        return format.format(value.setScale(decimals, RoundingMode.HALF_UP))
            .map { c -> when (c) { ',' -> group; '.' -> decimal; else -> c } }
            .joinToString("")
    }

    /** `1 234,50 €` (fi) or `€1,234.50` (en). */
    fun money(value: BigDecimal, decimals: Int = 2): String {
        val rounded = if (decimals == 2) value.round() else value.setScale(decimals, RoundingMode.HALF_UP)
        val negative = rounded.signum() < 0
        val digits = grouped(rounded.abs(), decimals)
        val sign = if (negative) "-" else ""
        return if (language == Language.FI) "$sign$digits\u00A0€" else "$sign€$digits"
    }

    /** A cost per unit with two to four decimals: `38,43 €`, `1,1357 €`. */
    fun unitCost(value: BigDecimal): String {
        val rounded = value.setScale(4, RoundingMode.HALF_UP)
        return money(rounded, rounded.stripTrailingZeros().scale().coerceIn(2, 4))
    }

    /** A plain number of hours or units, grouped, without trailing zeros: `1 850`, `162,5`. */
    fun number(value: BigDecimal): String = grouped(value, value.stripTrailingZeros().scale().coerceIn(0, 4))

    /** Money without decimals, for chart axes and compact cards. */
    fun moneyShort(value: BigDecimal): String = money(value, 0)

    /** A signed difference: `+120,00 €` / `-35,50 €`. */
    fun moneyDifference(value: BigDecimal): String = if (value.round().signum() > 0) "+" + money(value) else money(value)

    /** A ratio as a percentage: 0.255 → `25,5 %` (fi) or `25.5%` (en). */
    fun percentOfRatio(ratio: BigDecimal, decimals: Int = 1): String = percent(ratio.toPercent(decimals), decimals)

    /** A percentage value: 25.5 → `25,5 %` (fi) or `25.5%` (en). Trailing zeros are dropped up to [decimals]. */
    fun percent(value: BigDecimal, decimals: Int = 2): String {
        val scaled = value.setScale(decimals, RoundingMode.HALF_UP).stripTrailingZeros()
        val shown = grouped(scaled, maxOf(scaled.scale(), 0))
        return if (language == Language.FI) "$shown\u00A0%" else "$shown%"
    }

    /** A number for an input field, without grouping: 1234.5 → `1234,50` / `1234.50`. */
    fun input(value: BigDecimal, decimals: Int = 2): String =
        value.setScale(decimals, RoundingMode.HALF_UP).toPlainString().replace('.', decimal)

    /** A percentage for an input field, without trailing zeros: 25.50 → `25,5`. */
    fun percentInput(value: BigDecimal): String =
        value.stripTrailingZeros().let { if (it.scale() < 0) it.setScale(0) else it }.toPlainString().replace('.', decimal)

    fun count(value: BigDecimal): String = grouped(value.setScale(0, RoundingMode.CEILING), 0)

    fun monthName(month: Int, short: Boolean = false): String =
        java.time.Month.of(month).getDisplayName(if (short) TextStyle.SHORT_STANDALONE else TextStyle.FULL_STANDALONE, language.locale)
            .replaceFirstChar { it.titlecase(language.locale) }
            .trimEnd('.')

    fun date(value: LocalDate): String =
        value.format(DateTimeFormatter.ofPattern(if (language == Language.FI) "d.M.yyyy" else "d MMM yyyy", language.locale))

    fun dateTime(value: LocalDateTime): String =
        value.format(
            DateTimeFormatter.ofPattern(if (language == Language.FI) "d.M.yyyy 'klo' H.mm" else "d MMM yyyy, HH:mm", language.locale),
        )
}

/** Why a number could not be read. */
enum class NumberError { EMPTY, INVALID, NEGATIVE, TOO_LARGE, TOO_MANY_DECIMALS }

sealed interface Parsed {
    data class Ok(val value: BigDecimal) : Parsed
    data class Error(val reason: NumberError) : Parsed
}

object Numbers {
    private val spaces = Regex("[\\s\u00A0\u202F']")
    private val enGrouping = Regex("^-?\\d{1,3}(,\\d{3})+(\\.\\d+)?$")
    private val plain = Regex("^-?\\d+(\\.\\d+)?$")

    /**
     * Reads a number typed by a person or found in a CSV file. Accepts `1234.5`, `1234,5`, `1 234,50`, `1,234.50`,
     * a leading `€` or trailing `€` / `%`. With both separators, the last one is the decimal separator. A lone comma
     * is a decimal comma, except for English grouping such as `1,234` or `12,345,678`.
     */
    fun parse(
        text: String,
        language: Language,
        maxDecimals: Int,
        max: BigDecimal,
        allowNegative: Boolean = false,
    ): Parsed {
        var s = text.trim().removePrefix("€").removeSuffix("€").removeSuffix("%").replace(spaces, "")
        s = s.replace('\u2212', '-')
        if (s.isEmpty()) return Parsed.Error(NumberError.EMPTY)
        val lastComma = s.lastIndexOf(',')
        val lastDot = s.lastIndexOf('.')
        s = when {
            lastComma >= 0 && lastDot >= 0 ->
                if (lastComma > lastDot) s.replace(".", "").replace(',', '.') else s.replace(",", "")
            lastComma >= 0 ->
                if (language == Language.EN && enGrouping.matches(s)) s.replace(",", "") else s.replace(',', '.')
            else -> s
        }
        if (!plain.matches(s)) return Parsed.Error(NumberError.INVALID)
        val value = BigDecimal(s)
        if (value.signum() < 0 && !allowNegative) return Parsed.Error(NumberError.NEGATIVE)
        if (value.abs() > max) return Parsed.Error(NumberError.TOO_LARGE)
        if (value.stripTrailingZeros().scale() > maxDecimals) return Parsed.Error(NumberError.TOO_MANY_DECIMALS)
        return Parsed.Ok(value)
    }
}
