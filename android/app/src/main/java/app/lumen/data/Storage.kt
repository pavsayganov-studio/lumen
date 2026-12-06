package app.lumen.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private const val PREFS = "lumen"
private const val KEY_EXPENSES = "extra" // same key as earlier versions, so entries already saved stay
private const val KEY_PROJECTS = "projects"
private const val KEY_BUDGET = "budget"
private const val KEY_CURRENCY = "currency"
private const val KEY_THEME = "theme"
private const val KEY_CATEGORIES = "categories"
private const val KEY_ASSETS = "assets"
private const val KEY_INCOME = "income"
private const val KEY_CURRENCIES = "currencies" // the ticked currencies, ISO codes joined with commas
private const val KEY_DASHBOARD = "dashboard"
private const val KEY_HIDDEN_TABS = "hidden_tabs" // only the hidden ones, so a tab added later is shown
private const val KEY_TAB_ORDER = "tab_order" // the movable tabs, in the order of the bar
private const val KEY_RATES = "rates"

/** Saved text that could not be read is copied under this prefix first, so the next save never destroys it. */
private const val UNREADABLE = "unreadable_"

private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

/** Data saved before currencies were stored per expense has none; it was all in the phone's one currency. */
internal fun currencyOr(name: String?, fallback: Currency): Currency =
    runCatching { Currency.valueOf(name ?: "") }.getOrDefault(fallback)

internal fun expensesToJson(expenses: List<Expense>): JSONArray = JSONArray().also { array ->
    expenses.forEach { e ->
        array.put(
            JSONObject()
                .put("id", e.id)
                .put("title", e.title)
                .put("amount", e.amount)
                .put("date", e.date)
                .put("category", e.category)
                .put("currency", e.currency.name)
                .putOpt("projectId", e.projectId)
                .putOpt("planRef", e.planRef),
        )
    }
}

internal fun expensesFromJson(array: JSONArray, fallback: Currency): List<Expense> = List(array.length()) { i ->
    val o = array.getJSONObject(i)
    Expense(
        o.getString("id"),
        o.getString("title"),
        o.getDouble("amount"),
        o.getString("date"),
        o.getString("category"),
        currencyOr(o.optString("currency"), fallback),
        o.optString("projectId").ifEmpty { null },
        o.optString("planRef").ifEmpty { null },
    )
}.distinctBy { it.id } // ids are list keys; a repeated one would crash the list

internal fun projectsToJson(projects: List<Project>): JSONArray = JSONArray().also { array ->
    projects.forEach { p ->
        val plan = JSONArray().also { rows ->
            p.plan.forEach { r -> rows.put(JSONObject().put("id", r.id).put("title", r.title).put("amount", r.amount).put("date", r.date)) }
        }
        array.put(
            JSONObject()
                .put("id", p.id)
                .put("name", p.name)
                .put("kind", p.kind.name)
                .put("price", p.price)
                .put("currency", p.currency.name)
                .putOpt("deadline", p.deadline)
                .put("plan", plan),
        )
    }
}

internal fun projectsFromJson(array: JSONArray, fallback: Currency): List<Project> = List(array.length()) { i ->
    val o = array.getJSONObject(i)
    val rows = o.optJSONArray("plan") ?: JSONArray()
    Project(
        o.getString("id"),
        o.getString("name"),
        runCatching { ProjectKind.valueOf(o.getString("kind")) }.getOrDefault(ProjectKind.Other),
        o.getDouble("price"),
        currencyOr(o.optString("currency"), fallback),
        o.optString("deadline").ifEmpty { null },
        List(rows.length()) { j ->
            val r = rows.getJSONObject(j)
            PlanItem(r.getString("id"), r.getString("title"), r.getDouble("amount"), r.getString("date"))
        }.distinctBy { it.id },
    )
}.distinctBy { it.id }

/**
 * The saved list. Text that cannot be read is copied to `unreadable_<key>` first. When only some records are damaged the sound ones
 * are kept (and saved back by the next change), so one bad record never makes the whole list disappear.
 */
private fun <T> readList(context: Context, key: String, parse: (JSONArray) -> List<T>): List<T> {
    val raw = prefs(context).getString(key, null) ?: return emptyList()
    fun keepCopy() = prefs(context).edit().putString(UNREADABLE + key, raw).apply()
    val array = runCatching { JSONArray(raw) }.getOrElse {
        keepCopy()
        return emptyList()
    }
    return runCatching { parse(array) }.getOrElse {
        keepCopy()
        val sound = JSONArray()
        for (i in 0 until array.length()) {
            val record = array.opt(i)
            if (runCatching { parse(JSONArray().put(record)) }.isSuccess) sound.put(record)
        }
        runCatching { parse(sound) }.getOrDefault(emptyList())
    }
}

/** [fallback] is the currency of entries saved before each one carried its own. */
fun loadExpenses(context: Context, fallback: Currency): List<Expense> =
    readList(context, KEY_EXPENSES) { expensesFromJson(it, fallback) }

fun saveExpenses(context: Context, expenses: List<Expense>) {
    prefs(context).edit().putString(KEY_EXPENSES, expensesToJson(expenses).toString()).apply()
}

fun loadProjects(context: Context, fallback: Currency): List<Project> =
    readList(context, KEY_PROJECTS) { projectsFromJson(it, fallback) }

fun saveProjects(context: Context, projects: List<Project>) {
    prefs(context).edit().putString(KEY_PROJECTS, projectsToJson(projects).toString()).apply()
}

internal fun categoriesToJson(categories: List<Category>): JSONArray = JSONArray().also { array ->
    categories.forEach { c -> array.put(JSONObject().put("id", c.id).put("name", c.name).put("color", c.color).put("removed", c.removed)) }
}

internal fun categoriesFromJson(array: JSONArray): List<Category> = List(array.length()) { i ->
    val o = array.getJSONObject(i)
    Category(o.getString("id"), o.getString("name"), o.getLong("color"), o.optBoolean("removed", false))
}.distinctBy { it.id }

fun loadCategories(context: Context): List<Category> = readList(context, KEY_CATEGORIES, ::categoriesFromJson)

fun saveCategories(context: Context, categories: List<Category>) {
    prefs(context).edit().putString(KEY_CATEGORIES, categoriesToJson(categories).toString()).apply()
}

internal fun assetsToJson(assets: List<Asset>): JSONArray = JSONArray().also { array ->
    assets.forEach { a ->
        array.put(JSONObject().put("id", a.id).put("bank", a.bank).put("amount", a.amount).put("currency", a.currency.name))
    }
}

/** Every asset is saved with its currency, so there is no fallback: an unknown one makes the text unreadable, and it is kept. */
internal fun assetsFromJson(array: JSONArray): List<Asset> = List(array.length()) { i ->
    val o = array.getJSONObject(i)
    Asset(o.getString("id"), o.getString("bank"), o.getDouble("amount"), Currency.valueOf(o.getString("currency")))
}.distinctBy { it.id }

fun loadAssets(context: Context): List<Asset> = readList(context, KEY_ASSETS, ::assetsFromJson)

fun saveAssets(context: Context, assets: List<Asset>) {
    prefs(context).edit().putString(KEY_ASSETS, assetsToJson(assets).toString()).apply()
}

internal fun incomeToJson(income: List<Income>): JSONArray = JSONArray().also { array ->
    income.forEach { i ->
        array.put(JSONObject().put("id", i.id).put("title", i.title).put("amount", i.amount).put("date", i.date).put("currency", i.currency.name))
    }
}

internal fun incomeFromJson(array: JSONArray, fallback: Currency): List<Income> = List(array.length()) { i ->
    val o = array.getJSONObject(i)
    Income(o.getString("id"), o.getString("title"), o.getDouble("amount"), o.getString("date"), currencyOr(o.optString("currency"), fallback))
}.distinctBy { it.id }

fun loadIncome(context: Context, fallback: Currency): List<Income> = readList(context, KEY_INCOME) { incomeFromJson(it, fallback) }

fun saveIncome(context: Context, income: List<Income>) {
    prefs(context).edit().putString(KEY_INCOME, incomeToJson(income).toString()).apply()
}

/** Monthly budget, in the main currency; 0 until the person sets one. */
fun loadBudget(context: Context): Double = prefs(context).getString(KEY_BUDGET, null)?.toDoubleOrNull() ?: 0.0

fun saveBudget(context: Context, budget: Double) {
    prefs(context).edit().putString(KEY_BUDGET, budget.toString()).apply()
}

/** The saved choice. On the first launch the phone's language decides, and that is saved so it never shifts later. */
fun loadCurrency(context: Context): Currency {
    val saved = runCatching { Currency.valueOf(prefs(context).getString(KEY_CURRENCY, null) ?: "") }.getOrNull()
    return saved ?: currencyFor(Locale.getDefault()).also { saveCurrency(context, it) }
}

fun saveCurrency(context: Context, currency: Currency) {
    prefs(context).edit().putString(KEY_CURRENCY, currency.name).apply()
}

fun loadTheme(context: Context): ThemeMode =
    runCatching { ThemeMode.valueOf(prefs(context).getString(KEY_THEME, null) ?: "") }.getOrDefault(ThemeMode.Auto)

fun saveTheme(context: Context, mode: ThemeMode) {
    prefs(context).edit().putString(KEY_THEME, mode.name).apply()
}

/** The currencies ticked in Settings, or null until they were saved once. */
fun loadEnabledCurrencies(context: Context): Set<Currency>? =
    prefs(context).getString(KEY_CURRENCIES, null)?.split(',')?.mapNotNull { name -> Currency.entries.firstOrNull { it.name == name } }?.toSet()

fun saveEnabledCurrencies(context: Context, currencies: Set<Currency>) {
    prefs(context).edit().putString(KEY_CURRENCIES, Currency.entries.filter { it in currencies }.joinToString(",") { it.name }).apply()
}

fun loadDashboard(context: Context): DashboardMode =
    runCatching { DashboardMode.valueOf(prefs(context).getString(KEY_DASHBOARD, null) ?: "") }.getOrDefault(DashboardMode.Budget)

fun saveDashboard(context: Context, mode: DashboardMode) {
    prefs(context).edit().putString(KEY_DASHBOARD, mode.name).apply()
}

/** The tabs the person switched off. A locked tab is never in the set. */
fun loadHiddenTabs(context: Context): Set<Tab> {
    val names = prefs(context).getString(KEY_HIDDEN_TABS, null)?.split(',').orEmpty()
    return Tab.entries.filter { it.name in names && !it.locked }.toSet()
}

fun saveHiddenTabs(context: Context, hidden: Set<Tab>) {
    prefs(context).edit().putString(KEY_HIDDEN_TABS, Tab.entries.filter { it in hidden && !it.locked }.joinToString(",") { it.name }).apply()
}

/** The movable tabs in the saved order. Unknown names are dropped and a tab missing from the list is added at the end, so a bad value heals itself. */
fun loadTabOrder(context: Context): List<Tab> {
    val saved = prefs(context).getString(KEY_TAB_ORDER, null)?.split(',').orEmpty()
        .mapNotNull { name -> Tab.entries.firstOrNull { it.name == name } }
        .filter { !it.locked }
        .distinct()
    return saved + Tab.entries.filter { !it.locked && it !in saved }
}

fun saveTabOrder(context: Context, order: List<Tab>) {
    prefs(context).edit().putString(KEY_TAB_ORDER, order.filter { !it.locked }.joinToString(",") { it.name }).apply()
}

/** Rates can be fetched again, so unreadable text is simply dropped instead of kept like ledger data. */
fun loadRates(context: Context): Rates {
    val raw = prefs(context).getString(KEY_RATES, null) ?: return NO_RATES
    return runCatching { ratesFromJson(JSONObject(raw)) }.getOrDefault(NO_RATES)
}

fun saveRates(context: Context, rates: Rates) {
    prefs(context).edit().putString(KEY_RATES, ratesToJson(rates).toString()).apply()
}
