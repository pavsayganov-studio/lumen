package app.lumen.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lumen.R
import app.lumen.data.Category
import app.lumen.data.nextColor
import app.lumen.data.Currency
import app.lumen.data.DashboardMode
import app.lumen.data.Expense
import app.lumen.data.Income
import app.lumen.data.Ledger
import app.lumen.data.Posting
import app.lumen.data.Rates
import app.lumen.data.Tab
import app.lumen.data.ThemeMode
import app.lumen.data.Period
import app.lumen.data.barOrder
import app.lumen.data.byCurrency
import app.lumen.data.convertedTo
import app.lumen.data.create
import app.lumen.data.isFreeName
import app.lumen.data.inCurrency
import app.lumen.data.inPeriod
import app.lumen.data.moved
import app.lumen.data.newestFirst
import app.lumen.data.parseAmount
import app.lumen.data.plainAmount
import app.lumen.data.readBackup
import app.lumen.data.total
import app.lumen.data.visibleIds
import app.lumen.data.writeBackup
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import java.time.YearMonth

@Composable
private fun MonthNote(month: YearMonth, today: LocalDate) {
    val current = YearMonth.from(today)
    val text = when {
        month == current -> {
            val days = month.lengthOfMonth() - today.dayOfMonth
            LocalContext.current.resources.getQuantityString(R.plurals.days_left, days, days)
        }
        month < current -> stringResource(R.string.month_closed)
        else -> stringResource(R.string.month_ahead)
    }
    Text(text, color = palette.muted)
}

/**
 * The dashboard for the chosen period and currency, with the matching history underneath: open by default, newest first, one block per day.
 * Budget mode: a whole month in one currency shows the ring (main currency: left to spend; another currency: spent, ring empty,
 * because the budget is in the main currency only); a date range or Total shows what was spent.
 * Accounting mode: income, expenses and their balance; History then holds the income too.
 */
@Composable
internal fun HomeScreen(
    expenses: List<Expense>,
    income: List<Income>,
    dashboard: DashboardMode,
    rates: Rates,
    budget: Double,
    main: Currency,
    currencies: List<Currency>,
    period: Period,
    shown: Currency?,
    onPeriod: (Period) -> Unit,
    onShown: (Currency?) -> Unit,
    onAdd: () -> Unit,
    onBudget: () -> Unit,
    onDelete: (String) -> Unit,
    onDeleteIncome: (String) -> Unit,
) {
    val today = LocalDate.now()
    val accounting = dashboard == DashboardMode.Accounting
    val inView = remember(expenses, period, shown) { expenses.inPeriod(period).inCurrency(shown) }
    val incomeInView = remember(income, period, shown) { income.inPeriod(period).inCurrency(shown) }
    val entries = remember(inView, incomeInView, accounting) {
        val all: List<Posting> = if (accounting) inView + incomeInView else inView
        all.newestFirst()
    }
    val days = remember(entries) { entries.groupBy { it.date }.toList() }
    val month = period.month
    val hasAny = expenses.isNotEmpty() || (accounting && income.isNotEmpty())
    var historyOpen by rememberSaveable { mutableStateOf(true) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Dimens.sectionPadding) {
        item { ViewBar(period, shown, currencies, onPeriod, onShown) }
        if (accounting) {
            item { AccountingSummary(incomeInView, inView, shown ?: main, rates) }
        } else if (shown != null && month != null) {
            val spent = inView.total()
            item { MonthNote(month, today) }
            if (shown == main && budget > 0) {
                val available = budget - spent
                val over = available < -0.005
                // Whole percent, never rounded across the line: 99.6% is not "100%" while money is left.
                val used = spent / budget * 100
                val percent = (if (over) ceil(used) else floor(used)).toInt()
                item {
                    BudgetRing(
                        spent / budget,
                        money(abs(available)),
                        "$period/$shown",
                        stringResource(if (over) R.string.over_budget else R.string.left_to_spend),
                        over,
                        stringResource(R.string.budget_used, percent),
                    )
                }
                item {
                    Row(Modifier.fillMaxWidth()) {
                        Stat(stringResource(R.string.budget), money(budget), Modifier.weight(1f), onBudget)
                        Stat(stringResource(R.string.spent), money(spent), Modifier.weight(1f))
                    }
                }
            } else if (shown == main) {
                // Without a budget there is nothing to measure against: what was spent, and how to set one. No empty ring.
                item { SpentSummary(listOf(shown to spent)) }
                item { PromptCard(stringResource(R.string.set_budget), stringResource(R.string.set_budget_hint), onBudget) }
            } else {
                // The budget is in the main currency only: another currency gets the same ring, empty, with what was spent.
                item { BudgetRing(0.0, money(spent, shown), "$period/$shown", stringResource(R.string.spent)) }
            }
        } else if (shown != null) {
            item { SpentSummary(listOf(shown to inView.total())) }
        } else {
            item { SpentSummary(inView.byCurrency()) }
        }
        if (!hasAny) item { PromptCard(stringResource(R.string.add_first), stringResource(R.string.add_first_hint), onAdd) }
        if (hasAny && entries.isEmpty()) {
            item { Text(stringResource(R.string.nothing_spent), color = palette.muted, modifier = Modifier.padding(top = 16.dp)) }
        }
        if (entries.isNotEmpty()) {
            item { HistoryHeader(entries.size, historyOpen) { historyOpen = !historyOpen } }
            if (historyOpen) {
                days.forEachIndexed { index, (date, day) ->
                    item(key = "day:$date") { DayHeader(date, first = index == 0) }
                    items(day, key = { (if (it is Income) "i:" else "e:") + it.id }) { entry ->
                        when (entry) {
                            // The comment is optional; without one the category is the title.
                            is Expense -> TxRow(
                                entry.title.ifBlank { categoryName(entry.category) },
                                "\u2212" + money(entry.amount, entry.currency, 2),
                                if (entry.title.isBlank()) null else categoryName(entry.category),
                                modifier = Modifier.lumenEntry(entry.id),
                                trailing = { DeleteLink { onDelete(entry.id) } },
                            )
                            is Income -> TxRow(
                                entry.title.ifBlank { stringResource(R.string.income) },
                                "+" + money(entry.amount, entry.currency, 2),
                                amountColor = palette.good,
                                modifier = Modifier.lumenEntry(entry.id),
                                trailing = { DeleteLink { onDeleteIncome(entry.id) } },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Income on the left in green, expenses on the right in red, the balance below. One currency shows that currency's entries as they are.
 * Total counts every entry in [target] (the main currency) at the saved rates and says how many had no rate yet.
 */
@Composable
private fun AccountingSummary(income: List<Income>, expenses: List<Expense>, target: Currency, rates: Rates) {
    val earned = income.convertedTo(target, rates)
    val spent = expenses.convertedTo(target, rates)
    val skipped = earned.unconverted.size + spent.unconverted.size
    Column(Modifier.fillMaxWidth().padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.balance), color = palette.muted)
        HeroAmount(money(earned.total - spent.total, target))
        Spacer(Modifier.height(Space.xl))
        Row(Modifier.fillMaxWidth()) {
            SummaryColumn(stringResource(R.string.incomes), money(earned.total, target), palette.good, Modifier.weight(1f))
            SummaryColumn(stringResource(R.string.expenses), money(spent.total, target), palette.danger, Modifier.weight(1f))
        }
        if (skipped > 0) Text(stringResource(R.string.no_rate_note, skipped), color = palette.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun SummaryColumn(label: String, amount: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = palette.muted, fontSize = 13.sp, maxLines = 1)
        Text(amount, color = color, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** What was spent, one big figure per currency. Currencies are listed side by side, never added. */
@Composable
private fun SpentSummary(rows: List<Pair<Currency, Double>>) {
    Column(Modifier.fillMaxWidth().padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.spent), color = palette.muted)
        rows.forEach { (currency, amount) -> HeroAmount(money(amount, currency)) }
    }
}

/** The date that opens one day of History; a line separates it from the day before. */
@Composable
private fun DayHeader(date: String, first: Boolean) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        if (!first) HorizontalDivider(color = palette.divider)
        Text(
            shortDate(date),
            color = palette.muted,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = if (first) 0.dp else 10.dp),
        )
    }
}

@Composable
private fun HistoryHeader(count: Int, open: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 18.dp).heightIn(min = Dimens.touch).clickable(role = Role.Button, onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Heading(stringResource(R.string.history), 22.sp, Modifier.weight(1f))
        Text(count.toString(), color = palette.muted)
        Text(if (open) "  \u25B4" else "  \u25BE", color = palette.muted)
    }
}

private fun themeText(mode: ThemeMode): Int = when (mode) {
    ThemeMode.Auto -> R.string.theme_auto
    ThemeMode.Light -> R.string.theme_light
    ThemeMode.Dark -> R.string.theme_dark
}

private fun dashboardText(mode: DashboardMode): Int = when (mode) {
    DashboardMode.Budget -> R.string.dashboard_budget
    DashboardMode.Accounting -> R.string.dashboard_accounting
}

@Composable
internal fun SettingsScreen(
    currency: Currency,
    theme: ThemeMode,
    ledger: Ledger,
    dashboard: DashboardMode,
    hiddenTabs: Set<Tab>,
    tabOrder: List<Tab>,
    rates: Rates,
    onCurrency: (Currency) -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onDashboard: (DashboardMode) -> Unit,
    onHiddenTabs: (Set<Tab>) -> Unit,
    onTabOrder: (List<Tab>) -> Unit,
    onRestore: (Ledger) -> Unit,
) {
    val context = LocalContext.current
    var status by remember { mutableStateOf<Int?>(null) }
    var pending by remember { mutableStateOf<Ledger?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) status = if (writeBackup(context, uri, ledger, LocalDate.now())) R.string.backup_done else R.string.backup_failed
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val read = readBackup(context, uri, currency)
            if (read == null) status = R.string.restore_invalid else pending = read
        }
    }
    Detail(stringResource(R.string.nav_settings)) {
        Text(stringResource(R.string.settings_blurb), color = palette.muted)
        Heading(stringResource(R.string.currency), 18.sp, Modifier.padding(top = 20.dp))
        Text(stringResource(R.string.currency_help), color = palette.muted, fontSize = 13.sp)
        CurrencyPicker(currency, onCurrency, Modifier.padding(top = 10.dp), wide = true)
        Text(stringResource(R.string.rates_help), color = palette.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
        Text(
            if (rates.updated > 0) stringResource(R.string.rates_updated, shortDate(rates.updatedOn.toString())) else stringResource(R.string.rates_never),
            color = palette.muted,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 10.dp),
        )
        Heading(stringResource(R.string.dashboard), 18.sp, Modifier.padding(top = 20.dp))
        Text(stringResource(R.string.dashboard_help), color = palette.muted, fontSize = 13.sp)
        val dashboardNames = DashboardMode.entries.associateWith { stringResource(dashboardText(it)) }
        MenuButton(
            dashboardNames.getValue(dashboard),
            DashboardMode.entries,
            { dashboardNames.getValue(it) },
            { it == dashboard },
            stringResource(R.string.dashboard),
            onDashboard,
            Modifier.padding(top = 10.dp),
            wide = true,
        )
        Heading(stringResource(R.string.bottom_bar), 18.sp, Modifier.padding(top = 20.dp))
        Text(stringResource(R.string.bottom_bar_help), color = palette.muted, fontSize = 13.sp)
        barOrder(tabOrder).forEach { tab ->
            val name = stringResource(tab.label())
            val place = tabOrder.indexOf(tab)
            Row(verticalAlignment = Alignment.CenterVertically) {
                CheckRow(name, tab !in hiddenTabs, enabled = !tab.locked, modifier = Modifier.weight(1f)) { on ->
                    onHiddenTabs(if (on) hiddenTabs - tab else hiddenTabs + tab)
                }
                if (tab.locked) {
                    // Home and Settings stay put; the space keeps every check box in one column.
                    Spacer(Modifier.width(Dimens.touch * 2))
                } else {
                    IconAction(R.drawable.ic_arrow_up, stringResource(R.string.move_up_named, name), enabled = place > 0) { onTabOrder(tabOrder.moved(tab, -1)) }
                    IconAction(R.drawable.ic_arrow_down, stringResource(R.string.move_down_named, name), enabled = place < tabOrder.lastIndex) { onTabOrder(tabOrder.moved(tab, 1)) }
                }
            }
        }
        Heading(stringResource(R.string.theme), 18.sp, Modifier.padding(top = 20.dp))
        val themeNames = ThemeMode.entries.associateWith { stringResource(themeText(it)) }
        MenuButton(
            themeNames.getValue(theme),
            ThemeMode.entries,
            { themeNames.getValue(it) },
            { it == theme },
            stringResource(R.string.theme),
            onTheme,
            Modifier.padding(top = 10.dp),
            wide = true,
        )
        Heading(stringResource(R.string.backup), 18.sp, Modifier.padding(top = 20.dp))
        Text(stringResource(R.string.backup_help), color = palette.muted, fontSize = 13.sp)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Choice(stringResource(R.string.backup_save), false, Modifier.weight(1f)) { save.launch("lumen-${LocalDate.now()}.json") }
            Choice(stringResource(R.string.backup_restore), false, Modifier.weight(1f)) { open.launch(arrayOf("*/*")) }
        }
        status?.let { Text(stringResource(it), color = palette.muted, modifier = Modifier.padding(top = 10.dp)) }
    }
    pending?.let { incoming ->
        FormDialog(
            stringResource(R.string.restore_title),
            stringResource(R.string.restore),
            { onRestore(incoming); status = R.string.restore_done; pending = null },
            { pending = null },
            destructive = true,
        ) { Text(stringResource(R.string.restore_ask), color = palette.muted) }
    }
}

@Composable
internal fun AddScreen(
    categories: List<Category>,
    startCurrency: Currency,
    currencies: List<Currency>,
    accounting: Boolean,
    onClose: () -> Unit,
    onNewCategory: (Category) -> Unit,
    onRenameCategory: (id: String, name: String) -> Unit,
    onRecolorCategory: (id: String, color: Long) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSave: (comment: String, amount: Double, category: String, currency: Currency) -> Unit,
    onSaveIncome: (comment: String, amount: Double, currency: Currency) -> Unit,
) {
    // The form keeps its state while a category is being edited: the editor is drawn in its place, not on a new screen.
    var comment by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var currency by rememberSaveable { mutableStateOf(startCurrency) }
    var isIncome by rememberSaveable { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    // Income is entered in Accounting mode only; Budget mode has the expense form alone.
    val asIncome = accounting && isIncome
    val named = categories.visibleIds().map { it to categoryName(it) }
    val toEdit = named.firstOrNull { it.first == editing }
    if (toEdit != null) {
        BackHandler { editing = null }
        val shownColor = categoryColor(toEdit.first).toArgb().toLong() and 0xFFFFFFFFL
        CategoryEditor(
            initial = toEdit.second,
            initialColor = shownColor,
            taken = named.filter { it.first != toEdit.first }.map { it.second },
            onSave = { name, color ->
                // Only what changed is stored: a built-in whose name was left alone keeps following the phone's language.
                if (name != toEdit.second) onRenameCategory(toEdit.first, name)
                if (color != shownColor) onRecolorCategory(toEdit.first, color)
                editing = null
            },
            onClose = { editing = null },
        )
    } else {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Dimens.screen).padding(bottom = Dimens.barSpace)) {
            CloseLink(onClose)
            Heading(stringResource(if (asIncome) R.string.new_income else R.string.new_expense), 28.sp, Modifier.padding(vertical = 12.dp))
            if (accounting) {
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Choice(stringResource(R.string.expense), !asIncome, Modifier.weight(1f)) { isIncome = false }
                    Choice(stringResource(R.string.income), asIncome, Modifier.weight(1f)) { isIncome = true }
                }
            }
            AmountField(amount, { amount = it }, currency, currencies, amountError(amount, currency, AmountRule.Positive)) { currency = it }
            Spacer(Modifier.height(8.dp))
            Field(comment, stringResource(R.string.comment), { comment = it })
            Spacer(Modifier.height(12.dp))
            if (!asIncome) {
                Text(stringResource(R.string.category), color = palette.muted)
                named.forEach { (id, name) ->
                    val selected = id == category
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier.weight(1f).selectable(selected, role = Role.RadioButton) { category = id }.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(if (selected) 16.dp else 10.dp).clip(CircleShape).background(categoryColor(id)))
                            Spacer(Modifier.width(Space.s))
                            Text(name, color = if (selected) palette.ink else palette.muted, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                        }
                        IconAction(R.drawable.ic_edit, stringResource(R.string.edit_named, name)) { editing = id }
                        IconAction(R.drawable.ic_delete, stringResource(R.string.delete_named, name)) { deleting = id }
                    }
                }
                Text(
                    "+  " + stringResource(R.string.new_category),
                    color = palette.accent,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.touch).clickable { adding = true }.padding(vertical = 12.dp),
                )
                Spacer(Modifier.height(12.dp))
            }
            val value = parseAmount(amount, currency)?.takeIf { it > 0 }
            val chosen = category
            LumenButton(
                onClick = {
                    if (value != null && asIncome) onSaveIncome(comment.trim(), value, currency)
                    if (value != null && !asIncome && chosen != null) onSave(comment.trim(), value, chosen, currency)
                },
                enabled = value != null && (asIncome || chosen != null),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(if (asIncome) R.string.save_income else R.string.save_expense)) }
        }
    }
    if (adding) {
        NewCategoryDialog(
            categories,
            taken = named.map { it.second },
            onCreate = { created -> onNewCategory(created); category = created.id; adding = false },
            onDismiss = { adding = false },
        )
    }
    named.firstOrNull { it.first == deleting }?.let { (id, name) ->
        FormDialog(
            stringResource(R.string.delete_named, name),
            stringResource(R.string.delete),
            { if (category == id) category = null; onDeleteCategory(id); deleting = null },
            { deleting = null },
            destructive = true,
        ) { Text(stringResource(R.string.delete_category_ask), color = palette.muted) }
    }
}

/** The category editing screen: the name, and Save. A category is named by what is shown, so the name must differ from the others shown. */
@Composable
private fun CategoryEditor(initial: String, initialColor: Long, taken: List<String>, onSave: (String, Long) -> Unit, onClose: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    var color by rememberSaveable { mutableStateOf(initialColor) }
    val free = isFreeName(name, taken)
    FormScreen(stringResource(R.string.edit_category), onClose) {
        Field(name, stringResource(R.string.category_name), { name = it.take(30) })
        if (name.isNotBlank() && !free) Text(stringResource(R.string.category_exists), color = palette.danger, fontSize = 13.sp)
        ColorPicker(color) { color = it }
        LumenButton(onClick = { if (free) onSave(name.trim(), color) }, enabled = free, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.save)) }
    }
}

@Composable
private fun NewCategoryDialog(categories: List<Category>, taken: List<String>, onCreate: (Category) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val free = isFreeName(name, taken)
    val clash = name.isNotBlank() && !free
    var color by rememberSaveable { mutableStateOf(categories.nextColor()) }
    FormDialog(
        stringResource(R.string.new_category),
        stringResource(R.string.save),
        { if (free) onCreate(categories.create("c${System.currentTimeMillis()}", name, color)) },
        onDismiss,
        confirmEnabled = free,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.gap)) {
            Box(Modifier.size(20.dp).clip(CircleShape).background(Color(color)))
            Field(name, stringResource(R.string.category_name), { name = it.take(30) }, modifier = Modifier.weight(1f))
        }
        Text(
            if (clash) stringResource(R.string.category_exists) else "${name.length}/30",
            color = if (clash) palette.danger else palette.muted,
            fontSize = 13.sp,
        )
        ColorPicker(color) { color = it }
    }
}

@Composable
internal fun BudgetScreen(current: Double, currency: Currency, onClose: () -> Unit, onSave: (Double) -> Unit) {
    var text by rememberSaveable { mutableStateOf(if (current > 0) plainAmount(current) else "") }
    FormScreen(stringResource(R.string.monthly_budget), onClose) {
        Field(text, stringResource(R.string.budget), { text = it }, KeyboardType.Decimal, error = amountError(text, currency, AmountRule.Positive))
        LumenButton(
            onClick = {
                val value = parseAmount(text, currency, unchanged = current)
                if (value != null && value > 0) onSave(value)
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.save)) }
    }
}
