package app.lumen.ui

import android.graphics.Color as AndroidColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.lumen.data.Currency
import app.lumen.data.DashboardMode
import app.lumen.data.Expense
import app.lumen.data.Income
import app.lumen.data.Ledger
import app.lumen.data.OFFERED_CURRENCIES
import app.lumen.data.Period
import app.lumen.data.Project
import app.lumen.data.ThemeMode
import app.lumen.data.barOrder
import app.lumen.data.deleted
import app.lumen.data.detachFrom
import app.lumen.data.loadAssets
import app.lumen.data.loadBudget
import app.lumen.data.loadCategories
import app.lumen.data.loadCurrency
import app.lumen.data.loadDashboard
import app.lumen.data.loadExpenses
import app.lumen.data.loadHiddenTabs
import app.lumen.data.loadIncome
import app.lumen.data.loadProjects
import app.lumen.data.loadRates
import app.lumen.data.loadTabOrder
import app.lumen.data.loadTheme
import app.lumen.data.paymentFor
import app.lumen.data.refreshRates
import app.lumen.data.recolored
import app.lumen.data.renamed
import app.lumen.data.saveAssets
import app.lumen.data.saveBudget
import app.lumen.data.saveCategories
import app.lumen.data.saveCurrency
import app.lumen.data.saveDashboard
import app.lumen.data.saveExpenses
import app.lumen.data.saveHiddenTabs
import app.lumen.data.saveIncome
import app.lumen.data.saveProjects
import app.lumen.data.saveRates
import app.lumen.data.saveTabOrder
import app.lumen.data.saveTheme
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class Screen { Home, Projects, Project, ProjectEdit, Assets, AssetEdit, Settings, Add, Budget }

/** Screens that show the floating Add button: the sections. The forms have a Save button of their own where it would sit. */
private val ADD_SCREENS = setOf(Screen.Home, Screen.Projects, Screen.Assets, Screen.Settings)

/** The period survives a screen rotation as its text form. */
private val PeriodSaver = Saver<Period, Any>(save = { it.toString() }, restore = { Period.parse(it as String) })

@Composable
fun LumenApp() {
    val context = LocalContext.current
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    // The main currency: the budget is in it, new expenses start in it, and entries saved without a currency belong to it.
    var currency by remember { mutableStateOf(loadCurrency(context)) }
    // What Home shows; not saved. Whole current month, in the main currency.
    var period by rememberSaveable(stateSaver = PeriodSaver) { mutableStateOf(Period.month(YearMonth.now())) }
    // A currency name, or empty for Total (every currency, side by side).
    var viewCode by rememberSaveable { mutableStateOf(currency.name) }
    var openProject by rememberSaveable { mutableStateOf<String?>(null) }
    // The currency of the Assets total; null follows the main currency.
    var assetsCode by rememberSaveable { mutableStateOf<String?>(null) }
    var openAsset by rememberSaveable { mutableStateOf<String?>(null) }
    var budget by remember { mutableStateOf(loadBudget(context)) }
    var expenses by remember { mutableStateOf(loadExpenses(context, currency)) }
    var projects by remember { mutableStateOf(loadProjects(context, currency)) }
    var categories by remember { mutableStateOf(loadCategories(context)) }
    var assets by remember { mutableStateOf(loadAssets(context)) }
    var income by remember { mutableStateOf(loadIncome(context, currency)) }
    var themeMode by remember { mutableStateOf(loadTheme(context)) }
    var dashboard by remember { mutableStateOf(loadDashboard(context)) }
    var hiddenTabs by remember { mutableStateOf(loadHiddenTabs(context)) }
    var tabOrder by remember { mutableStateOf(loadTabOrder(context)) }
    // Rates are fetched while the app is open, when they are a day old or a currency that is offered, is the main one or is in use has none.
    // There is no background work.
    var rates by remember { mutableStateOf(loadRates(context)) }
    val wanted = remember(currency, expenses, projects, assets, income) {
        (OFFERED_CURRENCIES + currency + expenses.map { it.currency } + projects.map { it.currency } + assets.map { it.currency } + income.map { it.currency }).toSet()
    }
    LaunchedEffect(wanted) {
        val now = System.currentTimeMillis()
        if (rates.needsUpdate(wanted, now)) {
            val fresh = withContext(Dispatchers.IO) { refreshRates(wanted, rates, now) }
            if (fresh != null) {
                rates = fresh
                saveRates(context, fresh)
            }
        }
    }
    LaunchedEffect(expenses) { saveExpenses(context, expenses) }
    LaunchedEffect(projects) { saveProjects(context, projects) }
    LaunchedEffect(categories) { saveCategories(context, categories) }
    LaunchedEffect(assets) { saveAssets(context, assets) }
    LaunchedEffect(income) { saveIncome(context, income) }

    val dark = when (themeMode) {
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
        ThemeMode.Auto -> isSystemInDarkTheme()
    }
    val activity = LocalActivity.current as? ComponentActivity
    DisposableEffect(activity, dark) {
        // Edge-to-edge is forced from API 35; the icons must match the theme behind them.
        val bars = if (dark) SystemBarStyle.dark(AndroidColor.TRANSPARENT) else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        activity?.enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        onDispose {}
    }

    // A project that is gone (deleted, or never opened) falls back to the list.
    val open = projects.firstOrNull { it.id == openProject }
    val shown = if (screen == Screen.Project && open == null) Screen.Projects else screen
    val back = {
        screen = when (shown) {
            Screen.ProjectEdit -> if (open != null) Screen.Project else Screen.Projects
            Screen.Project -> Screen.Projects
            Screen.AssetEdit -> Screen.Assets
            else -> Screen.Home
        }
    }
    BackHandler(enabled = shown != Screen.Home, onBack = back)

    val selectedTab = when (shown) {
        Screen.Budget -> Screen.Home
        Screen.Project, Screen.ProjectEdit -> Screen.Projects
        Screen.AssetEdit -> Screen.Assets
        Screen.Add -> null
        else -> shown
    }
    val deleteExpense = { id: String ->
        expenses = expenses.filterNot { it.id == id }
        FinancialFeedback.changed()
    }
    val currencies = OFFERED_CURRENCIES
    // A currency that is not offered (an older save in tenge, say) falls back to Total (Home) or the main currency (Assets).
    val view = currencies.firstOrNull { it.name == viewCode }
    val onShown = { picked: Currency? -> viewCode = picked?.name ?: "" }
    val assetsView = currencies.firstOrNull { it.name == assetsCode } ?: currency
    // Back on Home the new entry must be in view; Total already shows every currency.
    val addedIn = { added: Currency -> if (view != null) viewCode = added.name; screen = Screen.Home }

    LumenTheme(dark, currency, categories) {
        val p = palette
        // Background first, then the safe-area padding: the color runs under the system bars,
        // the content stays clear of them and of the keyboard.
        // The content fills the screen and the bar floats above it on glass. With the keyboard open the content ends
        // above the bar instead, so the field being typed in is never under it.
        val backdrop = rememberBackdrop()
        val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
        Box(Modifier.fillMaxSize().background(p.bg).safeDrawingPadding()) {
            Box(Modifier.fillMaxSize().backdropSource(backdrop).background(p.bg).padding(bottom = if (typing) Dimens.barSpace else 0.dp)) {
                when (shown) {
                    Screen.Home -> HomeScreen(
                        expenses, income, dashboard, rates, budget, currency, currencies, period, view,
                        onPeriod = { period = it },
                        onShown = onShown,
                        onAdd = { screen = Screen.Add },
                        onBudget = { screen = Screen.Budget },
                        onDelete = deleteExpense,
                        onDeleteIncome = { id ->
                            income = income.filterNot { it.id == id }
                            FinancialFeedback.changed()
                        },
                    )
                    Screen.Assets -> AssetsScreen(
                        assets,
                        assetsView,
                        currencies,
                        rates,
                        onView = { assetsCode = it.name },
                        onOpen = { openAsset = it; screen = Screen.AssetEdit },
                        onNew = { openAsset = null; screen = Screen.AssetEdit },
                    )
                    Screen.AssetEdit -> AssetEditor(
                        assets.firstOrNull { it.id == openAsset },
                        currency,
                        currencies,
                        back,
                        onDelete = { assets = assets.filterNot { it.id == openAsset }; screen = Screen.Assets },
                    ) { saved ->
                        assets = if (assets.any { it.id == saved.id }) assets.map { if (it.id == saved.id) saved else it } else assets + saved
                        screen = Screen.Assets
                    }
                    Screen.Settings -> SettingsScreen(
                        currency,
                        themeMode,
                        Ledger(budget, expenses, projects, categories, assets, income),
                        dashboard,
                        hiddenTabs,
                        tabOrder,
                        rates,
                        onCurrency = { picked -> currency = picked; saveCurrency(context, picked) },
                        onTheme = { themeMode = it; saveTheme(context, it) },
                        onDashboard = { dashboard = it; saveDashboard(context, it) },
                        onHiddenTabs = { hiddenTabs = it; saveHiddenTabs(context, it) },
                        onTabOrder = { tabOrder = it; saveTabOrder(context, it) },
                        onRestore = { restored ->
                            budget = restored.budget
                            saveBudget(context, restored.budget)
                            expenses = restored.expenses
                            projects = restored.projects
                            categories = restored.categories
                            assets = restored.assets
                            income = restored.income
                        },
                    )
                    Screen.Add -> AddScreen(
                        categories,
                        startCurrency = currency,
                        currencies = currencies,
                        accounting = dashboard == DashboardMode.Accounting,
                        onClose = back,
                        onNewCategory = { categories = categories + it },
                        onRenameCategory = { id, name -> categories = categories.renamed(id, name) },
                        onRecolorCategory = { id, color -> categories = categories.recolored(id, color) },
                        onDeleteCategory = { id -> categories = categories.deleted(id) },
                        onSave = { comment, amount, category, spentIn ->
                            val id = "x${System.currentTimeMillis()}"
                            expenses = expenses + Expense(id, comment, amount, LocalDate.now().toString(), category, spentIn)
                            FinancialFeedback.changed(id)
                            addedIn(spentIn)
                        },
                        onSaveIncome = { comment, amount, receivedIn ->
                            val id = "i${System.currentTimeMillis()}"
                            income = income + Income(id, comment, amount, LocalDate.now().toString(), receivedIn)
                            FinancialFeedback.changed(id)
                            addedIn(receivedIn)
                        },
                    )
                    Screen.Budget -> BudgetScreen(budget, currency, back) { value ->
                        budget = value
                        saveBudget(context, value)
                        FinancialFeedback.changed()
                        screen = Screen.Home
                    }
                    Screen.Projects -> ProjectsScreen(
                        projects,
                        expenses,
                        onOpen = { openProject = it; screen = Screen.Project },
                        onNew = { openProject = null; screen = Screen.ProjectEdit },
                    )
                    Screen.ProjectEdit -> ProjectEditor(open, view ?: currency, currencies, back) { saved: Project ->
                        projects = if (projects.any { it.id == saved.id }) projects.map { if (it.id == saved.id) saved else it } else projects + saved
                        openProject = saved.id
                        screen = Screen.Project
                    }
                    Screen.Project -> open?.let { project ->
                        WithCurrency(project.currency) {
                            ProjectScreen(
                                project,
                                expenses,
                                onClose = back,
                                onEdit = { screen = Screen.ProjectEdit },
                                onDelete = {
                                    projects = projects.filterNot { it.id == project.id }
                                    expenses = expenses.detachFrom(project.id)
                                    openProject = null
                                    screen = Screen.Projects
                                },
                                onSave = { saved -> projects = projects.map { if (it.id == saved.id) saved else it } },
                                onPay = { amount, row ->
                                    val id = "x${System.currentTimeMillis()}"
                                    expenses = expenses + paymentFor(project, amount, LocalDate.now(), id, row)
                                    FinancialFeedback.changed(id)
                                },
                                onDeletePayment = deleteExpense,
                            )
                        }
                    }
                }
            }
            if (shown in ADD_SCREENS) {
                AddButton({ screen = Screen.Add }, Modifier.align(Alignment.BottomEnd).padding(end = Dimens.screen, bottom = Dimens.barSpace + Space.xxs))
            }
            BottomBar(selectedTab, barOrder(tabOrder).filter { it !in hiddenTabs }, backdrop, Modifier.align(Alignment.BottomCenter), onSelect = { screen = it })
        }
    }
}
