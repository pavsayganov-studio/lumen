package app.lumen.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

/**
 * Official symbols. Uzbekistan has no sign (the sum is written so\u02BBm) and Tajikistan uses the abbreviation SM.
 * Amounts are never converted.
 */
enum class Currency(val symbol: String, val before: Boolean, val group: Char, val decimal: Char) {
    EUR("\u20AC", false, '.', ','),
    USD("$", true, ',', '.'),
    RUB("\u20BD", false, '\u00A0', ','),
    BYN("Br", false, '\u00A0', ','),
    KZT("\u20B8", false, '\u00A0', ','),
    UZS("so\u02BBm", false, '\u00A0', ','),
    AZN("\u20BC", false, '\u00A0', ','),
    AMD("\u058F", false, '\u00A0', ','),
    KGS("\u20C0", false, '\u00A0', ','),
    TJS("SM", false, '\u00A0', ','),
}

/** What every menu and picker offers, in this order. The other currencies stay in [Currency] so older saves still read, but are not offered. */
val OFFERED_CURRENCIES = listOf(Currency.RUB, Currency.BYN, Currency.USD, Currency.EUR)

/** Currency for a first launch: Belarusian language or region is BYN, Russian is RUB, English is USD, anything else EUR. */
fun currencyFor(locale: Locale): Currency = when {
    locale.country == "BY" || locale.language == "be" -> Currency.BYN
    locale.language == "ru" -> Currency.RUB
    locale.language == "en" -> Currency.USD
    else -> Currency.EUR
}

/**
 * The official sign, or the ISO code when [hasGlyph] says the phone's font lacks any character of it. [hasGlyph] is asked
 * about one character at a time: an abbreviation such as "Br" or "SM" is several glyphs, never one.
 */
fun Currency.displaySign(hasGlyph: (String) -> Boolean): String {
    var at = 0
    while (at < symbol.length) {
        val point = symbol.codePointAt(at)
        if (!hasGlyph(String(Character.toChars(point)))) return name
        at += Character.charCount(point)
    }
    return symbol
}

/** "Br  BYN"; just "KGS" when the sign shown is the ISO code itself, so it is never written twice. */
fun currencyLabelText(sign: String, iso: String): String = if (sign == iso) iso else "$sign  $iso"

/** "1.332 €", "$1,332.50" or "1 332,50 Br". Negative values get a real minus sign. */
fun formatMoney(
    value: Double,
    currency: Currency,
    digits: Int = if (abs(value % 1.0) < 0.001) 0 else 2,
    /** The sign to print; the screen passes the ISO code when the phone's font lacks the official sign. */
    symbol: String = currency.symbol,
): String {
    val symbols = DecimalFormatSymbols(Locale.ROOT).apply {
        groupingSeparator = currency.group
        decimalSeparator = currency.decimal
    }
    val format = DecimalFormat(if (digits == 0) "#,##0" else "#,##0.00", symbols).apply { roundingMode = RoundingMode.HALF_UP }
    val number = format.format(abs(value))
    val text = if (currency.before) symbol + number else number + "\u00A0" + symbol
    return (if (value < -0.001) "\u2212" else "") + text
}

/** Number for an edit field: at most two decimals, a point, no exponent, no trailing zeros. */
fun plainAmount(value: Double): String =
    if (value.isFinite()) BigDecimal.valueOf(value).setScale(MONEY_DIGITS, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() else ""

/** Decimal places every supported currency has. More are rejected, never rounded away. */
const val MONEY_DIGITS = 2

/** Whole-unit digits allowed; 12 keeps every amount in cents inside an exact Double. */
private const val MAX_WHOLE_DIGITS = 12

/** Why typed text is not an amount. */
enum class MoneyError { Empty, Invalid, Ambiguous, Precision, TooLarge, Currency }

sealed interface MoneyParse {
    data class Ok(val value: Double) : MoneyParse
    data class Rejected(val error: MoneyError) : MoneyParse
}

private const val SPACES = " \u00A0\u2009\u202F"
private val NUMBER = Regex("[0-9.,\u0020\u00A0\u2009\u202F]*[0-9]")
private val FIRST_GROUP = Regex("[1-9][0-9]{0,2}")
private const val SPACE_CLASS = "[\u0020\u00A0\u2009\u202F]"

/** Every sign and ISO code a person may type, with its currency, longest first so "so\u02BBm" is tried before "SM". */
private val TOKENS: List<Pair<String, Currency>> =
    (Currency.entries.map { it.name to it } + Currency.entries.map { it.symbol to it }).sortedByDescending { it.first.length }

private fun String.trimSpaces() = trim { it in SPACES }

private fun rejected(error: MoneyError): MoneyParse = MoneyParse.Rejected(error)

/**
 * The one reader of typed amounts. The web twin is `parseAmount` in money-input.ts; both pass the same cases
 * (MoneyTest.kt and lumen.test.ts), so change one only together with the other.
 *
 * Accepted: an optional minus (- or U+2212), one currency sign or ISO code before or after the number, spaces (regular,
 * no-break, thin, narrow no-break) between digit groups, and "." or "," as the decimal mark. Everything else is rejected
 * with a reason, never turned into some other amount.
 *
 * [currency] makes a typed sign for another currency an error and settles a lone "1,234": it is a thousand-and-more only
 * when the comma or point is that currency's grouping mark. Without a currency such a number is [MoneyError.Ambiguous].
 * [digits] is the decimal places allowed.
 */
fun parseMoney(raw: String, currency: Currency? = null, digits: Int = MONEY_DIGITS): MoneyParse {
    var s = raw.trimSpaces()
    if (s.isEmpty()) return rejected(MoneyError.Empty)
    var negative = false
    var signs = 0
    fun eatSign() {
        if (s.isNotEmpty() && (s[0] == '-' || s[0] == '\u2212')) {
            signs++
            negative = true
            s = s.substring(1).trimSpaces()
        }
    }
    eatSign()
    var token: Currency? = null
    TOKENS.firstOrNull { s.startsWith(it.first, ignoreCase = true) }?.let { (text, typed) ->
        token = typed
        s = s.substring(text.length).trimSpaces()
        if (signs == 0) eatSign()
    }
    TOKENS.firstOrNull { s.endsWith(it.first, ignoreCase = true) }?.let { (text, typed) ->
        if (token != null) return rejected(MoneyError.Invalid)
        token = typed
        s = s.substring(0, s.length - text.length).trimSpaces()
    }
    if (s.isEmpty() || !NUMBER.matches(s)) return rejected(MoneyError.Invalid)

    val hasSpace = s.any { it in SPACES }
    val dots = s.count { it == '.' }
    val commas = s.count { it == ',' }
    var decimal: Char? = null
    var group: Char? = null
    if (dots > 0 && commas > 0) {
        if (hasSpace) return rejected(MoneyError.Invalid)
        val mark = if (s.lastIndexOf('.') > s.lastIndexOf(',')) '.' else ','
        decimal = mark
        group = if (mark == '.') ',' else '.'
        if (s.count { it == mark } != 1) return rejected(MoneyError.Invalid)
    } else if (dots + commas > 1) {
        if (hasSpace) return rejected(MoneyError.Invalid)
        group = if (dots > 0) '.' else ','
    } else if (dots + commas == 1) {
        val mark = if (dots > 0) '.' else ','
        val at = s.indexOf(mark)
        decimal = mark
        if (s.length - at - 1 == 3 && !hasSpace && FIRST_GROUP.matches(s.substring(0, at))) {
            if (currency == null) return rejected(MoneyError.Ambiguous)
            if (mark == currency.group) {
                decimal = null
                group = mark
            }
        }
    }

    var whole = s
    var fraction = ""
    decimal?.let { mark ->
        val at = s.lastIndexOf(mark)
        whole = s.substring(0, at)
        fraction = s.substring(at + 1)
        if (fraction.isEmpty() || !fraction.all { it in '0'..'9' }) return rejected(MoneyError.Invalid)
    }
    var wholeDigits = "0"
    if (whole.isNotEmpty()) {
        if (group != null || hasSpace) {
            val mark = if (hasSpace) SPACE_CLASS else if (group == '.') "\\." else ","
            if (!Regex("[1-9][0-9]{0,2}($mark[0-9]{3})+").matches(whole)) return rejected(MoneyError.Invalid)
            wholeDigits = whole.filter { it in '0'..'9' }
        } else {
            wholeDigits = whole
        }
    }

    if (fraction.length > digits) return rejected(MoneyError.Precision)
    val trimmed = wholeDigits.trimStart('0')
    if (trimmed.length > MAX_WHOLE_DIGITS) return rejected(MoneyError.TooLarge)
    if (token != null && currency != null && token != currency) return rejected(MoneyError.Currency)
    val value = "${trimmed.ifEmpty { "0" }}.${fraction.ifEmpty { "0" }}".toDouble()
    return MoneyParse.Ok(if (negative && value != 0.0) -value else value)
}

/**
 * The amount in [raw] or null when it is not one; see [parseMoney] for the rules and the reason.
 * [unchanged] is the stored value an edit field was filled from: while the text is still exactly what [plainAmount] wrote
 * for it, that value is returned as it is, so opening a record and saving it never rounds an older value away.
 */
fun parseAmount(raw: String, currency: Currency? = null, unchanged: Double? = null): Double? =
    if (unchanged != null && raw.trim() == plainAmount(unchanged)) unchanged else (parseMoney(raw, currency) as? MoneyParse.Ok)?.value
