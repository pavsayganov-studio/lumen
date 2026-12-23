package app.lumen.data

/** An amount in its own currency. Saved amounts are never converted; only display totals use [Rates]. */
interface Priced {
    val amount: Double

    /** The currency of [amount]. */
    val currency: Currency
}

/** An expense or an income: an amount that happened on a day. */
sealed interface Posting : Priced {
    val id: String

    /** ISO date, yyyy-MM-dd. */
    val date: String
}

data class Expense(
    override val id: String,
    val title: String,
    override val amount: Double,
    override val date: String,
    val category: String,
    override val currency: Currency,
    /** Set when this expense is a payment for a project. */
    val projectId: String? = null,
    /** Set when the payment settles one planned row of that project (the row's id). */
    val planRef: String? = null,
) : Posting

/** Money received. Used by the Accounting dashboard; like an expense it has its own currency, but no category. */
data class Income(
    override val id: String,
    val title: String,
    override val amount: Double,
    override val date: String,
    override val currency: Currency,
) : Posting

/** Stable ids saved with each expense. The UI maps them to names in the phone's language. */
val CATEGORIES = listOf(
    "Housing", "Savings", "Transportation", "Food & Drink", "Shopping", "Entertainment", "Health",
)

/**
 * A category the person created, or a built-in one (the English ids in [CATEGORIES]) they renamed ([name]) or deleted ([removed]).
 * A deleted category stays on file, so expenses that used it keep their name in History. [color] is ARGB.
 */
data class Category(val id: String, val name: String, val color: Long, val removed: Boolean = false)

/** Handed out to new categories in turn; none repeats a built-in color. */
private val CATEGORY_COLORS = listOf(0xFFFF7A7AL, 0xFFB8E65CL, 0xFFFF9EC7L, 0xFFD2A679L, 0xFF5CC8FFL, 0xFFFF9F45L)

/** The colors a person can give a category, in picker order. They include the built-in ones, so there is a way back. */
val CATEGORY_SWATCHES = listOf(
    0xFFFF7A7AL, 0xFFFF9F45L, 0xFFF6C445L, 0xFFB8E65CL,
    0xFF34D399L, 0xFF2EE6C7L, 0xFF5CC8FFL, 0xFF4C8DFFL,
    0xFF8B7CFFL, 0xFFE15CF0L, 0xFFFF9EC7L, 0xFFD2A679L,
)

/** The color a new category starts with, until the person picks another. */
fun List<Category>.nextColor(): Long = CATEGORY_COLORS[size % CATEGORY_COLORS.size]

fun List<Category>.create(id: String, name: String, color: Long = nextColor()) = Category(id, name.trim(), color)

/** The ids the Add screen offers: built-in ones first, then the ones the person created, without the deleted. */
fun List<Category>.visibleIds(): List<String> {
    val gone = filter { it.removed }.map { it.id }.toSet()
    return (CATEGORIES + map { it.id }.filter { it !in CATEGORIES }).filter { it !in gone }
}

fun List<Category>.renamed(id: String, name: String): List<Category> = edit(id) { it.copy(name = name.trim()) }

fun List<Category>.deleted(id: String): List<Category> = edit(id) { it.copy(removed = true) }

/** A built-in category that only gets a color keeps its empty name, so it goes on following the phone's language. */
fun List<Category>.recolored(id: String, color: Long): List<Category> = edit(id) { it.copy(color = color) }

/** A built-in category has no entry until it is first renamed or deleted. */
private fun List<Category>.edit(id: String, change: (Category) -> Category): List<Category> =
    if (any { it.id == id }) map { if (it.id == id) change(it) else it } else this + change(Category(id, "", 0L))

/** A name is free when it is not blank and not among [taken] (the names shown now), ignoring case. */
fun isFreeName(name: String, taken: List<String>): Boolean {
    val clean = name.trim()
    return clean.isNotEmpty() && taken.none { it.equals(clean, ignoreCase = true) }
}

enum class ThemeMode { Auto, Light, Dark }

/** What Home shows: the monthly budget, or income and expenses with their balance. */
enum class DashboardMode { Budget, Accounting }

/** The sections of the bottom bar. A [locked] one is always shown and does not move: Home is first and Settings last. */
enum class Tab(val locked: Boolean = false) { Home(true), Projects, Assets, Settings(true) }

/** The bar from left to right before anything is hidden: Home, the other tabs in [order], Settings. */
fun barOrder(order: List<Tab>): List<Tab> = listOf(Tab.Home) + order.filter { !it.locked } + Tab.Settings

/** [tab] moved [by] places among the movable tabs; the list itself when it cannot move that far. */
fun List<Tab>.moved(tab: Tab, by: Int): List<Tab> {
    val from = indexOf(tab)
    val to = from + by
    if (from < 0 || to !in indices) return this
    return toMutableList().also { it.add(to, it.removeAt(from)) }
}

/** The sum of the amounts as they are: use it on one currency only. */
fun List<Priced>.total(): Double = sumOf { it.amount }

/** Entries dated inside [period]. */
fun <T : Posting> List<T>.inPeriod(period: Period): List<T> = filter { period.contains(it.date) }

/** One currency's entries, or all of them when [currency] is null (Total). */
fun <T : Priced> List<T>.inCurrency(currency: Currency?): List<T> =
    if (currency == null) this else filter { it.currency == currency }

/** Sum per currency, in the order of [Currency]. Currencies are never added together here. */
fun List<Priced>.byCurrency(): List<Pair<Currency, Double>> =
    groupBy { it.currency }.map { (currency, items) -> currency to items.total() }.sortedBy { it.first.ordinal }

/** Newest date first; on the same day the entry added last comes first. */
fun <T : Posting> List<T>.newestFirst(): List<T> = asReversed().sortedByDescending { it.date }
