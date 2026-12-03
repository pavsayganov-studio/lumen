package app.lumen.data

/** A bank account typed in by hand: the bank, the money on it and the currency of that money. */
data class Asset(val id: String, val bank: String, override val amount: Double, override val currency: Currency) : Priced

/** What the Assets total shows: the sum in one currency, and the sums that could not be converted into it. */
class AssetsTotal(val total: Double, val others: List<Pair<Currency, Double>>)

/**
 * The total in [view]: every account converted at [rates] and added up. An account whose currency has no rate yet is not added in;
 * its currency's sum is listed beside the total instead.
 */
fun List<Asset>.totalIn(view: Currency, rates: Rates): AssetsTotal {
    val converted = convertedTo(view, rates)
    val rest = converted.unconverted.groupBy { it.currency }.map { (currency, items) -> currency to items.total() }
    return AssetsTotal(converted.total, rest.sortedBy { it.first.ordinal })
}
