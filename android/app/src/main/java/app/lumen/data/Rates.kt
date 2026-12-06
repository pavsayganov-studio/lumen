package app.lumen.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private const val DAY_MS = 24L * 60 * 60 * 1000

/**
 * Exchange rates: how many units of each currency make 1 USD (USD itself is 1). [updated] is when they were fetched, in epoch
 * milliseconds; 0 when never. Rates only turn display totals into one currency. Saved amounts are never converted.
 */
class Rates(val perUsd: Map<Currency, Double>, val updated: Long) {
    /** [amount] of [from] in [to], or null when either currency has no rate yet. */
    fun convert(amount: Double, from: Currency, to: Currency): Double? {
        if (from == to) return amount
        val a = perUsd[from] ?: return null
        val b = perUsd[to] ?: return null
        return amount / a * b
    }

    /** True when every one of [currencies] can be converted. */
    fun covers(currencies: Collection<Currency>): Boolean = currencies.all { it == Currency.USD || it in perUsd }

    /** True when the rates are a day old or more, or [currencies] are not all covered. */
    fun needsUpdate(currencies: Collection<Currency>, now: Long): Boolean = !covers(currencies) || now - updated >= DAY_MS

    /** The day the rates were fetched, in the phone's time zone. */
    val updatedOn: LocalDate get() = Instant.ofEpochMilli(updated).atZone(ZoneId.systemDefault()).toLocalDate()
}

val NO_RATES = Rates(emptyMap(), 0L)

/** [total] in the target currency of every item that has a rate; [unconverted] are the items that have none. */
class Converted(val total: Double, val unconverted: List<Priced>)

fun List<Priced>.convertedTo(target: Currency, rates: Rates): Converted {
    var total = 0.0
    val missing = ArrayList<Priced>()
    forEach { item ->
        val value = rates.convert(item.amount, item.currency, target)
        if (value == null) missing.add(item) else total += value
    }
    return Converted(total, missing)
}

/** What the first launch of this version enables: the main currency and every currency already in use. */
fun seedCurrencies(main: Currency, used: Collection<Currency>): Set<Currency> = used.toSet() + main

internal fun ratesToJson(rates: Rates): JSONObject = JSONObject()
    .put("updated", rates.updated)
    .put("perUsd", JSONObject().also { o -> rates.perUsd.forEach { (currency, value) -> o.put(currency.name, value) } })

/** A currency this version does not know is skipped, so newer files still load. */
internal fun ratesFromJson(o: JSONObject): Rates {
    val saved = o.getJSONObject("perUsd")
    val known = Currency.entries.mapNotNull { c -> saved.optDouble(c.name).takeIf { it > 0 }?.let { c to it } }
    return Rates(known.toMap(), o.getLong("updated"))
}

// Google Finance has no public API. A quote page carries the rate in a data-last-price attribute.
private const val QUOTE_URL = "https://www.google.com/finance/quote/%s-%s?hl=en"
private val LAST_PRICE = Regex("data-last-price=\"([0-9.,]+)\"")

/** The rate on a Google Finance quote page, or null when the page has none. */
internal fun parseQuote(html: String): Double? =
    LAST_PRICE.find(html)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull()?.takeIf { it > 0 }

/** How many [to] make one [from], from Google Finance; null on any failure. Only the two currency codes leave the phone. */
internal fun fetchQuote(from: Currency, to: Currency): Double? = runCatching {
    val connection = URL(QUOTE_URL.format(from.name, to.name)).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 15_000
        connection.readTimeout = 15_000
        connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) Lumen")
        connection.setRequestProperty("Accept-Language", "en")
        if (connection.responseCode == HttpURLConnection.HTTP_OK) connection.inputStream.use { readCapped(it, MAX_PAGE_BYTES) }?.decodeToString()?.let(::parseQuote) else null
    } finally {
        connection.disconnect()
    }
}.getOrNull()

/**
 * Rates of [currencies] against USD. A rate that cannot be fetched keeps its [previous] value. Null when none could be fetched,
 * so the caller keeps what it has. [quote] is the source, replaceable in tests.
 */
fun refreshRates(
    currencies: Set<Currency>,
    previous: Rates,
    now: Long,
    quote: (from: Currency, to: Currency) -> Double? = ::fetchQuote,
): Rates? {
    val wanted = currencies.filter { it != Currency.USD }
    val fresh = wanted.mapNotNull { c -> quote(Currency.USD, c)?.let { c to it } }.toMap()
    if (wanted.isNotEmpty() && fresh.isEmpty()) return null
    return Rates(previous.perUsd + fresh + (Currency.USD to 1.0), now)
}
