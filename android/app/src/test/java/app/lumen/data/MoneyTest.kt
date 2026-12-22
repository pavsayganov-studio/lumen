package app.lumen.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure JVM tests of the money rules. The cases in [PARSE_CASES] are the same ones lumen.test.ts runs on the web. */
class MoneyTest {
    private class Case(val raw: String, val currency: Currency?, val digits: Int, val value: Double?, val error: MoneyError?)

    private companion object {
        fun ok(raw: String, currency: Currency?, value: Double, digits: Int = MONEY_DIGITS) = Case(raw, currency, digits, value, null)

        fun bad(raw: String, currency: Currency?, error: MoneyError, digits: Int = MONEY_DIGITS) = Case(raw, currency, digits, null, error)

        val PARSE_CASES = listOf(
        ok("1,234.56", null, 1234.56),
        ok("1.234,56", null, 1234.56),
        ok("12 345,67", null, 12345.67),
        ok("12\u00a0345,67", null, 12345.67),
        ok("12\u202f345,67", null, 12345.67),
        ok("12\u2009345,67", null, 12345.67),
        ok("1,234,567.89", null, 1234567.89),
        ok("1.234.567,89", null, 1234567.89),
        ok("1,234,567", null, 1234567.0),
        ok("1.234.567", null, 1234567.0),
        ok("1 234", null, 1234.0),
        ok("1 000 000", null, 1000000.0),
        ok("12,5", null, 12.5),
        ok("12.5", null, 12.5),
        ok("0,5", null, 0.5),
        ok(".5", null, 0.5),
        ok(",5", null, 0.5),
        ok("0", null, 0.0),
        ok("-0", null, 0.0),
        ok("1234", null, 1234.0),
        ok("007", null, 7.0),
        ok("  42  ", null, 42.0),
        ok("999999999999.99", null, 999999999999.99),
        ok("-500", null, -500.0),
        ok("\u2212500", null, -500.0),
        ok("-12,50", null, -12.5),
        ok("-$12.50", Currency.USD, -12.5),
        ok("$-12.50", Currency.USD, -12.5),
        ok("- 5", null, -5.0),
        ok("$1,250.00", null, 1250.0),
        ok("$1,250.00", Currency.USD, 1250.0),
        ok("1.250,00 \u20ac", Currency.EUR, 1250.0),
        ok("1 250,75 \u20bd", Currency.RUB, 1250.75),
        ok("1 250,75 Br", Currency.BYN, 1250.75),
        ok("Br 1 250,75", Currency.BYN, 1250.75),
        ok("1 250,75 br", Currency.BYN, 1250.75),
        ok("1 250,75 BYN", Currency.BYN, 1250.75),
        ok("1 250,75 \u20b8", Currency.KZT, 1250.75),
        ok("1 250,75 so\u02bbm", Currency.UZS, 1250.75),
        ok("1 250,75 \u20bc", Currency.AZN, 1250.75),
        ok("1 250,75 \u058f", Currency.AMD, 1250.75),
        ok("1 250,75 \u20c0", Currency.KGS, 1250.75),
        ok("1 250,75 KGS", Currency.KGS, 1250.75),
        ok("1 250,75 SM", Currency.TJS, 1250.75),
        ok("1 250,75 TJS", Currency.TJS, 1250.75),
        ok("5 Br", null, 5.0),
        ok("1,234", Currency.USD, 1234.0),
        ok("1.234", Currency.EUR, 1234.0),
        bad("1,234", Currency.BYN, MoneyError.Precision),
        bad("1.234", Currency.BYN, MoneyError.Precision),
        bad("1.234", Currency.USD, MoneyError.Precision),
        bad("1,234", Currency.EUR, MoneyError.Precision),
        bad("12,345", Currency.BYN, MoneyError.Precision),
        bad("1234,567", Currency.BYN, MoneyError.Precision),
        bad("0.123", Currency.EUR, MoneyError.Precision),
        bad("0,125", Currency.BYN, MoneyError.Precision),
        bad("1,234", null, MoneyError.Ambiguous),
        bad("1.234", null, MoneyError.Ambiguous),
        bad("12,345", null, MoneyError.Ambiguous),
        bad("1 234,567", Currency.BYN, MoneyError.Precision),
        ok("1234,5678", null, 1234.5678, digits = 4),
        bad("12,5", null, MoneyError.Precision, digits = 0),
        ok("12", null, 12.0, digits = 0),
        bad("", null, MoneyError.Empty),
        bad("   ", null, MoneyError.Empty),
        bad("12abc34", null, MoneyError.Invalid),
        bad("abc", null, MoneyError.Invalid),
        bad("1,2,3", null, MoneyError.Invalid),
        bad("1.2.3", null, MoneyError.Invalid),
        bad("1 2345", null, MoneyError.Invalid),
        bad("1 23", null, MoneyError.Invalid),
        bad("12 345 67", null, MoneyError.Invalid),
        bad("5-", null, MoneyError.Invalid),
        bad("--5", null, MoneyError.Invalid),
        bad("+5", null, MoneyError.Invalid),
        bad("5.", null, MoneyError.Invalid),
        bad(",", null, MoneyError.Invalid),
        bad("$", null, MoneyError.Invalid),
        bad("Br", null, MoneyError.Invalid),
        bad("1,234.567,89", null, MoneyError.Invalid),
        bad("1.234,56.7", null, MoneyError.Invalid),
        bad("1,23.456", null, MoneyError.Invalid),
        bad("1 234.567,89", null, MoneyError.Invalid),
        bad("1 234,567,89", null, MoneyError.Invalid),
        bad("\u0663\u0664\u0665", null, MoneyError.Invalid),
        bad("1e5", null, MoneyError.Invalid),
        bad("Infinity", null, MoneyError.Invalid),
        bad("NaN", null, MoneyError.Invalid),
        bad("\t5", null, MoneyError.Invalid),
        bad("5\n", null, MoneyError.Invalid),
        bad("$5 \u20ac", null, MoneyError.Invalid),
        bad("-$-5", Currency.USD, MoneyError.Invalid),
        bad("12 .5", null, MoneyError.Invalid),
        bad("1,000.5.0", null, MoneyError.Invalid),
        bad("$5", Currency.BYN, MoneyError.Currency),
        bad("5 \u20ac", Currency.USD, MoneyError.Currency),
        bad("5 Br", Currency.RUB, MoneyError.Currency),
        bad("5 KGS", Currency.TJS, MoneyError.Currency),
        bad("1000000000000", null, MoneyError.TooLarge),
        bad("1,000,000,000,000.00", null, MoneyError.TooLarge),
        bad("123456789012345", null, MoneyError.TooLarge),
        bad("0.001", null, MoneyError.Precision),
        bad("0,005", Currency.BYN, MoneyError.Precision),
        )
    }

    @Test
    fun parsesEveryCaseLikeTheWeb() {
        val failures = PARSE_CASES.mapNotNull { case ->
            val got = parseMoney(case.raw, case.currency, case.digits)
            val same = if (case.value != null) got == MoneyParse.Ok(case.value) else got == MoneyParse.Rejected(case.error!!)
            if (same) null else "\"${case.raw}\" ${case.currency}: expected ${case.value ?: case.error}, got $got"
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun parseAmountKeepsTheValueOrReturnsNull() {
        assertEquals(1250.75, parseAmount("1 250,75 Br", Currency.BYN)!!, 0.0)
        assertEquals(-500.0, parseAmount("-500")!!, 0.0)
        assertEquals(null, parseAmount("12abc34"))
        assertEquals(null, parseAmount("$5", Currency.BYN))
    }

    @Test
    fun formatsEachCurrencyInItsUsualPlace() {
        assertEquals("$1,250.75", formatMoney(1250.75, Currency.USD))
        assertEquals("1.250,75\u00A0\u20AC", formatMoney(1250.75, Currency.EUR))
        assertEquals("1\u00A0250,75\u00A0\u20BD", formatMoney(1250.75, Currency.RUB))
        assertEquals("1\u00A0250,75\u00A0Br", formatMoney(1250.75, Currency.BYN))
        assertEquals("1\u00A0250,75\u00A0SM", formatMoney(1250.75, Currency.TJS))
        assertEquals("\u2212$12", formatMoney(-12.0, Currency.USD))
    }

    @Test
    fun signFallsBackToTheIsoCodeOnlyWhenACharacterIsMissing() {
        assertEquals("Br", Currency.BYN.displaySign { true })
        assertEquals("SM", Currency.TJS.displaySign { true })
        assertEquals("so\u02BBm", Currency.UZS.displaySign { true })
        assertEquals("\u20C0", Currency.KGS.displaySign { true })
        assertEquals("KGS", Currency.KGS.displaySign { it != "\u20C0" })
        assertEquals("UZS", Currency.UZS.displaySign { it != "\u02BB" })
        assertEquals("BYN", Currency.BYN.displaySign { it != "r" })
    }

    @Test
    fun theIsoCodeIsNeverWrittenTwice() {
        assertEquals("Br  BYN", currencyLabelText("Br", "BYN"))
        assertEquals("KGS", currencyLabelText("KGS", "KGS"))
    }

    @Test
    fun editFieldTextHasAtMostTwoDecimalsAndNoExponent() {
        assertEquals("1250.75", plainAmount(1250.75))
        assertEquals("10000000.5", plainAmount(10000000.5))
        assertEquals("333.33", plainAmount(1000.0 / 3))
        assertEquals("100", plainAmount(100.0))
        assertEquals("0", plainAmount(0.0))
        assertEquals(1250.75, parseAmount(plainAmount(1250.75), Currency.EUR)!!, 0.0)
        assertEquals("", plainAmount(Double.NaN))
    }

    @Test
    fun anUntouchedFieldKeepsTheStoredValueExactly() {
        val older = 1000.0 / 3
        assertEquals(older, parseAmount(plainAmount(older), Currency.BYN, unchanged = older)!!, 0.0)
        assertEquals(333.33, parseAmount("333.33", Currency.BYN)!!, 0.0)
        assertEquals(12.0, parseAmount("12", Currency.BYN, unchanged = 12.5)!!, 0.0)
        assertEquals(null, parseAmount("12abc", Currency.BYN, unchanged = 12.0))
        assertEquals(null, parseAmount("\$5", Currency.BYN, unchanged = 12.0))
    }

    @Test
    fun everyCurrencyRefusesTheSignOfEveryOtherCurrency() {
        for (field in Currency.entries) {
            assertEquals(MoneyParse.Ok(5.0), parseMoney("5 " + field.symbol, field))
            assertEquals(MoneyParse.Ok(5.0), parseMoney("5 " + field.name, field))
            for (other in Currency.entries.filter { it != field }) {
                assertEquals(MoneyParse.Rejected(MoneyError.Currency), parseMoney("5 " + other.symbol, field))
                assertEquals(MoneyParse.Rejected(MoneyError.Currency), parseMoney("5 " + other.name, field))
            }
        }
    }

    @Test
    fun theIsoCodeFallbackReadsNormallyInAnAmount() {
        assertEquals("1\u00A0250,75\u00A0KGS", formatMoney(1250.75, Currency.KGS, symbol = "KGS"))
        assertEquals("1\u00A0250,75\u00A0BYN", formatMoney(1250.75, Currency.BYN, symbol = "BYN"))
    }
}
