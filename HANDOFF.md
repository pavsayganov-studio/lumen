# Handoff

Lumen is a TanStack Start app. State lives in Zustand (`src/lib/store.ts`) and is persisted in `localStorage` under `lumen-budget-v1`. There is no server ledger.

## Money

`src/lib/finance.ts` is the ledger. Amounts are in the chosen currency in the UI and cents inside the helpers. There is no sample data; the app uses the real date. `budgetOf` carries the latest earlier budget forward and is 0 when none was set. `CURRENCIES` holds the symbols (€, $, ₽, Br); `setCurrency` is called by the store and `formatMoney` reads it.

## First launch

The app opens empty: Home asks for a monthly budget and a first transaction. Persisted store version 2 drops sample data saved by earlier versions (`start` was `demo`, or missing) and keeps the person's own data, language, theme and currency. Rendering waits for the saved data to load.

Posted spending, the ring, and the trend ignore future plan rows. Only Upcoming merges them in.

## Backup

`src/lib/backup.ts`

1. JSON snapshot, version 1.
2. Gzip.
3. Open: SHA-256 prefix stored beside the gzip, then base64url. Prefix `LUMEN1.`
4. Locked: PBKDF2-SHA256, 120,000 iterations, 16-byte salt, AES-GCM 12-byte IV. Prefix `LUMEN1P.`

Restore replaces accounts, transactions, budgets, allocations, projects, month and insight layout. It does not change the language, theme or currency.

## Projects

`Project` in `src/lib/finance.ts` (the UI says Projects; the ids still say goal). Kinds: home, car, trip, other. Optional: `deadline`, `notes`, `items` (planned costs with dates), `paidBefore` (installments paid before tracking).

`scheduleRows` is the one list of what a project expects to pay: installment rows (`plan:{projectId}:{date}`) and cost rows (`item:{projectId}:{itemId}`). A row is paid when a transaction has the same `projectId` and `planRef`, or, for installments, when its index is below `paidBefore`. Nothing is assumed paid by date.

`planBills` turns unpaid rows into synthetic expenses (id equals `planRef`) for Upcoming. Unpaid rows keep showing after their date (Due), and rows missed in earlier months are carried into the current month. Opening one goes to the project screen; its Pay button opens the transaction editor with a draft. Paying stores a real transaction.

`projectPlan(project, today, txns)`: saving up counts `saved + tagged transfers`, or tagged expenses if that is more. Installments use the loan formula with paid rows. `needMonthly` is the amount that reaches the price by `deadline`.

## Language

`src/lib/i18n.ts`. `localeMode` is `auto | en | ru | be`. Auto reads `navigator.language` after mount so the server and the first client render stay English and do not mismatch. Category ids stay English. Display names come from `catLabel`.

## Android

`android/`, `.github/workflows/android.yml` (pull requests and manual) and `.github/workflows/release.yml` (tag `vX.Y.Z`, signed APK, GitHub release). Code: `data/` (model, projects, money, storage, backup) and `ui/` (theme, dimens, components, controls, nav bar, screens). Strings: `res/values`, `values-ru`, `values-be`. Versions: `android/gradle/libs.versions.toml`. The release keystore is never in git: secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.

Version 0.2.0 (rules in `AGENTS.md`, look in `DESIGN.md`):

- Bottom bar: Home, Projects, raised accent Add button, Insights, Settings. It stays visible on Add, Budget and the project editors.
- Home is the dashboard of the selected month. Tap the month title to pick a month and year; Insights follows the same month. History moved under the dashboard, collapsed by default; expanded it lists all expenses newest first and deletes in place. The History tab is gone.
- Projects tab (`data/Projects.kt`, `ui/ProjectScreens.kt`): price, optional target date, schedule of dated payments. Pay records a real expense with `projectId` and `planRef`; balance due = price minus recorded payments; nothing is paid by date. Split the balance replaces unpaid rows with N monthly payments. Deleting a payment un-pays its row; deleting a project keeps its payments.
- Storage: SharedPreferences `lumen`. Unreadable saved text is copied to `unreadable_<key>` before any save, so a bad parse can no longer wipe the data. Ids are de-duplicated on load (they are list keys). `allowBackup` stays false.
- Backup (Settings): readable JSON file through the system file picker. `{app, version: 1, exported, budget, expenses, projects}`. Restore asks first, then replaces budget, expenses and projects. Not encrypted. Not interchangeable with the web `LUMEN1` code.
- Default currency on first launch: Belarusian language or region BY gives BYN, Russian RUB, English USD, else EUR; saved once. Web does the same through `defaultCurrency` when no currency was saved. Phones that never chose a currency and run Russian or English change from the old EUR default; nothing is converted.
- Web: `keepStorage()` asks the browser for persistent storage after the data loads.
- Not built here: Android compiles only in CI. Run **Android APK** by hand on this branch before tagging `v0.2.0`.
- Known trade-off: with the keyboard open on the Add screen the bar sits above the keyboard and takes some room.

## Play Protect

Play Protect scans apps installed outside Google Play. It knows an APK by its hash, so every new release is unseen and it asks "Send app for security check" or "App scan recommended"; Google says appeals do not remove that prompt, and Scan app clears only that build. Code cannot switch it off. What the repo does: one package (`app.lumen`), one release key, release APKs only, only `INTERNET` declared (WorkManager, with its boot receiver and `WAKE_LOCK`, was removed), `targetSdk` inside the supported window (the "built for an older Android" warning starts more than two API levels behind).

What removes the prompt is being known to Google: Android developer verification (required on certified devices from September 2026 in Brazil, Indonesia, Singapore and Thailand, worldwide from 2027) or Google Play. A free limited distribution account in the Android Developer Console needs no government ID (a Google Account with 2-step verification and a payments profile) and allows up to 50 authorized devices. Registration:
1. Console, Package names, Register package name `app.lumen`; enter the release certificate's SHA-256 (Build Release run summary, "Signing certificate SHA-256").
2. The Console shows an ownership snippet. Save it as the repository variable `ADI_REGISTRATION_SNIPPET` (Settings, Secrets and variables, Actions, Variables). Build Release writes it to `assets/adi-registration.properties` and checks that it is in the APK.
3. Run Build Release by hand (Publish off) and upload that APK in the Console to prove key ownership.
4. Authorize the phone in the Console (scan its QR code on the phone).

Always install the release APK, never a debug one, and never change the key or package: an update with a different key cannot install over the old app and uninstalling erases the data.

## Android: currencies, periods, categories (after 0.2.0, not released)

Rules are in `AGENTS.md`; look in `DESIGN.md`. Android only: the web client is unchanged and still has four currencies, one budget currency, months only and the fixed categories. Web parity is a separate patch.

- Currencies: KZT, UZS, AZN, AMD, KGS, TJS added to `Currency` (`data/Money.kt`) next to EUR, USD, RUB, BYN. `Currency.sign()` falls back to the ISO code when the font lacks the glyph.
- Each `Expense` and `Project` has a `currency`. Storage and backup write it; reading a record without one (older saves, backup version 1) uses the main currency from Settings. Backup is now version 2 and also holds `categories`.
- Home and Insights: `ViewBar` = period title (left) + currency menu (right). State lives in `LumenApp` (`period`, `viewCode`), shared and not saved. `viewCode` is a currency name or empty for Total. After saving an expense in another currency Home switches to that currency, so the expense is in view.
- Home: a whole month in one currency shows the ring. The main currency keeps the Budget/Spent/Available figures; another currency shows the ring empty with what was spent, because the budget is in the main currency only. A date range or Total shows Spent only (Total: one line per currency). History is the expenses in view.
- Period: `data/Period.kt`; a range is picked in `DateRangePicker` (Material 3), opened from the month dialog ("Date range").
- Categories: `Category` in `data/Model.kt`, key `categories` in SharedPreferences, created on the Add screen, deletable while unused. `LocalCategories` feeds `categoryName` and `categoryColor`.
- Projects: the currency is chosen when a project is created and fixed afterwards; payments inherit it.
- Not built here: Android compiles only in CI. Run **Android APK** by hand on this branch. Check on a phone: the date range dialog fits small screens (it is 480dp tall), and the KGS sign (U+20C0) on an older phone shows as KGS.
- Known gaps: budgets are one number in the main currency; no per-currency budget. No recolor of a category.
- Known, not ours: on main, 8 tests in `scripts/grok-pwa-plugin.test.mjs` already fail (they expect the template's default og:title and
  app name, but the project bakes the identity "Lumen"). The patch gate reports them and does not block on them. Fix them in their own patch.

## Android: assets, category editing, history by day (after 0.2.0, not released)

Rules are in `AGENTS.md`; look in `DESIGN.md`. Android only; the web client is unchanged.

- Assets tab replaces Insights (the Russian label was "Обзор"). `Asset` (`data/Assets.kt`): bank, amount, currency, saved under key `assets`
  and in the backup (version 3; older files load without assets). Total on top in the chosen currency (main by default, not saved) with the
  "As of" date. **No exchange rates yet**, so nothing is converted: the total adds up the accounts in that currency and the rest are listed as
  not converted. Next: background rate updates. Google Finance has no public API, so the source is still to be chosen; fetching rates needs
  the INTERNET permission and sends only currency codes, never ledger data.
- Add expense: the currency is a narrow drop-down inside the amount field and starts in the main currency (Settings), not in the Home view.
  "Name" became an optional "Comment" (`Expense.title`, may be empty). No category is selected at first and one is required.
- Categories: pencil opens the editor inside `AddScreen` (so the form keeps what was typed), trash asks and deletes. Built-ins can be renamed
  and deleted too: they get an entry in `categories` (`name`, `removed`). A deleted category stays on file and in History.
- Home: History is open by default and grouped by day (newest first, a hairline between days). The History count follows the view.
- Settings: main currency and theme are drop-downs (`MenuButton`).
- CI: **Android APK** by hand takes build type (debug or release), version name and version code, and uploads
  `lumen-<name>-<code>-<type>.apk` with its SHA-256 and a run summary. Defaults live in `app/build.gradle.kts` (`-PversionName`, `-PversionCode`).
  The tag workflow marks a hyphenated tag as a pre-release.
- Toolchain: AGP 9.5.1 (needs Gradle 9.6.0 or newer), Kotlin Compose plugin 2.4.21, Gradle 9.9.1 (wrapper properties only; the wrapper jar and
  scripts are unchanged).
- Not built here: Android compiles only in CI. Run **Android APK** by hand on main. Check on a phone: the drop-down inside the amount field, the
  pencil and trash targets, History with many days, and the Assets total with accounts in two currencies.

## Android: ticked currencies, rates, dashboard modes, bar tabs, floating Add (after 0.2.0, not released)

Rules are in `AGENTS.md`; look in `DESIGN.md`. Android only; the web client is unchanged.

- Settings: **Currencies** (checkboxes, main currency locked on), **Home dashboard** (Budget or Accounting), **Bottom bar** (tabs, Settings locked on). Saved as phone settings under keys `currencies`, `dashboard`, `hidden_tabs`; not in the backup. First load of this version ticks the main currency and every currency already in use.
- Rates: `data/Rates.kt` (`Rates` per 1 USD, `convertedTo`, `parseQuote`, `refreshRates`), `Rates.needsUpdate`, fetched from a `LaunchedEffect` in `LumenApp` while the app is open (rates a day old, or a ticked currency has none; no background work). Source: the `data-last-price` attribute of `google.com/finance/quote/USD-XXX`. **Unofficial and not tested against the live site from here**; if Google changes the page or shows a consent page (EU) the rates stay empty, Settings says "Rates are not loaded yet" and totals list unconverted currencies. A replacement source only needs `fetchQuote`.
- Accounting: `Income` (`data/Model.kt`; `Posting` is the sealed supertype of `Expense` and `Income`, `Priced` also covers `Asset`), key `income`, backup version 4. `AccountingSummary` in `ui/Screens.kt`. History merges income and expenses by day.
- Bottom bar: `Tab` enum (`data/Model.kt`), `BottomBar(selected, hidden, onSelect)` in `ui/NavBar.kt`. Add is `AddButton`, drawn by `LumenApp` over the section screens (`ADD_SCREENS`).
- Strings: new keys in en, ru, be.
- CI: `.github/workflows/build-debug.yml`, `build-release.yml` and the composite action `.github/actions/build-android/action.yml` replace `android.yml` and `release.yml`. Run **Build Debug** by hand on main after an Android patch.
- Not built here: Android compiles only in CI. Checked here: the data layer (`Model`, `Rates`, `Assets`, `Storage`, `Backup`) compiled with kotlinc against stubs and its logic ran; the workflows passed actionlint. Compose code was not compiled. Check on a phone: the Settings checkboxes, the Accounting columns with long amounts, the floating Add button over the last list row, Assets tap-to-switch, and a rate update with the phone online (Settings shows the date).

## Android: security pass, needed currencies (after 0.2.0, not released)

Rules are in `AGENTS.md`; look in `DESIGN.md`. Android only; the web client is unchanged.

- Audit of `android/`: no reflection, dynamic loading, shell calls, WebView, clipboard or device identifiers; the one network call is the rate lookup. What looked
  like a surprise was WorkManager: per developer.android.com it uses `RECEIVE_BOOT_COMPLETED` and `WAKE_LOCK` (and `ACCESS_NETWORK_STATE`), so the merged manifest asked for
  more than the one line in `AndroidManifest.xml` said. It is removed (`data/RateUpdates.kt`, the dependency, `ACCESS_NETWORK_STATE`). Rates now refresh when the app is
  open: the totals only show on screen, so nothing is lost except a refresh while the app is closed. A failed fetch is tried again the next time the app opens.
- CI: actions pinned to commit SHAs (the release job holds the signing key); release notes add the signing certificate's SHA-256.
- Home: the currency button in the upper-right corner shows the ISO code only (`CurrencyMenu`).
- Settings: **Needed currencies** is one drop-down (`MenuButton` with `checklist = true`): check box, full name (`Currency.nameRes()`, `cur_*` strings in en, ru, be), ISO code at the right. The button lists the ticked codes.
- Play Protect is unchanged: none of this removes the prompt; the registration steps above do.
- Not built here: Android compiles only in CI. Run **Build Debug** by hand on main. Check on a phone: the menu with ten rows on a small screen, the button with all ten ticked
  (the list is cut with an ellipsis, the arrow stays), TalkBack announcing ticked rows, and the Settings "Rates updated" date after opening the app online.

## Android: forms, bottom bar order, hardening (after 0.2.0, not released)

Rules are in `AGENTS.md`; look in `DESIGN.md`. Android only, plus the web favicon.

- Icon (`ic_launcher_*`, `public/favicon.svg`): the old arcs ended at 140 and 30 degrees with the orange segment at 45 to 85, so the ring was lopsided and the gaps unequal. Now the cyan arc is 141 to 39 degrees, the orange one 65 to 115, gaps equal, symmetric about the vertical axis. `BudgetRing` had a 16dp track under a 22dp fill and started at 140 degrees; now one width, start at the top.
- Bottom bar: `Tab` (`Home(true)`, `Settings(true)`), `barOrder`, `moved` in `data/Model.kt`, `loadTabOrder`/`saveTabOrder` (key `tab_order`) in `Storage.kt`, rows with arrows in Settings. `BottomBar(selected, tabs, onSelect)` now takes the final list.
- Forms: `FormScreen`, `FormDialog(destructive, confirmEnabled)`, `MenuButton(title)`, `IconAction(enabled)`, `Dimens.gap`. `CurrencyChoices` is gone; the project editor uses drop-downs.
- Hardening: `data/Limits.kt`, `Ledger.isSound`, `network_security_config.xml`, `readList` salvage.
- Not done: web security headers and a CSP (they need a nonce setup in the server renderer and a hosting decision), `FLAG_SECURE` (it would block your own screenshots), minification (a renamed APK reads worse to scanners).
- Not built here: Android compiles only in CI. Run **Build Debug** on main. Check on a phone: the icon on the launcher, the Home ring at 0%, 50% and 100%, the arrows in Settings, the project editor, the new-category dialog in light and dark, TalkBack on the arrows.

## Android: project saved amount, four currencies, icon (after 0.2.0, not released)

Rules are in `AGENTS.md`; look in `DESIGN.md`. Android only, plus the web favicon.

- Projects: `Project.saved` (default 0, key `saved` in the project JSON, backup version 5; older saves and backups load with 0). Typed in the project editor or by a tap on
  Saved on the project screen (`SavedDialog`). It is not a payment: balance due stays price minus recorded payments. The project screen draws `ProjectRings` (price, saved,
  paid, nested) and `ProjectTotals`. The web project already had a saved amount; the rings are not on the web.
- Currencies: every menu and picker offers `OFFERED_CURRENCIES` = RUB, BYN, USD, EUR. The Needed currencies setting is gone (with `loadEnabledCurrencies`, `seedCurrencies`, `Currency.nameRes()`,
  the `cur_*` strings and the checklist mode of `MenuButton`); the stored key `currencies` is simply no longer read. Rates are fetched for the four, the main currency and every
  currency in use; Settings keeps a note (`rates_help`) that only currency codes are sent. An amount in KZT, UZS, AZN, AMD, KGS or TJS from an older save is still shown and
  counted under Total, but cannot be picked.
- Icon (`ic_launcher_*`, `public/favicon.svg`): the ring starts at 6 o'clock; cyan is the first 85%, orange the last 15% (about 4 to 6 o'clock). It is no longer mirror-symmetric.
  The PWA home-screen PNG in `public/__grok/` is platform plumbing and was not touched.
- Not built here: Android compiles only in CI. Run **Build Debug** by hand on main. Check on a phone: the rings with 0, half and full saved, a long price in the middle,
  the Saved tap target, the currency menus (four rows), the icon on the launcher and in themed (monochrome) mode.

## Category colors and the glass bar (after 0.2.0, not released)

Colors: `CATEGORY_SWATCHES`, `recolored` (Model.kt), `ColorPicker` (CategoryColors.kt); `categoryColor` prefers the stored color, 0 means the built-in one. Recoloring a built-in does not store a name, so it stays translated. Bar: rules in DESIGN.md; a new scrolling screen must add `Dimens.barSpace` at its end (web: use `.phone-scroll`).

Verification status: `CategoryTest` logic ran with kotlinc and a JUnit stub; the Compose code (Glass.kt above all) was not compiled: Android build pending CI. Blur, scrolling under the bar and the keyboard case need a phone.

## Home screen (after 0.2.0, not released)

Layout rules are in DESIGN.md. Calculations are unchanged; what is shown changed: no "Available" stat (it repeated the ring), no ring without a budget, percent used under the figure, Accounting shows the balance first. Android `BudgetRing` (Components.kt) sizes itself with `BoxWithConstraints`; web `BudgetRing` (widgets.tsx) scales to its container. The web `available` string is now unused by Home but still used elsewhere or kept for translations.

Verification status: not compiled for Android (pending CI verification) and not seen on a screen. Check long amounts (7 digits and more) and large font sizes first.

## Financial change animations (after 0.2.0, not released)

`FinancialFeedback` (Android, `Feedback.kt`) and `src/lib/feedback.ts` hold the one signal: call `changed(id)` right after data changes because of the person, never on restore or load. Readers: `lumenEntry` / `.lumen-enter` (new row), `lumenAmountChange` / `.lumen-money-updated` (ring amount), the ring share. Web calls `changed` inside the store actions; Android calls it in `LumenApp`.

Verification status: the signal is tested on the web. The Android side was not compiled here; Android build: pending CI verification. No device or browser check of how it feels.

## Motion foundation (after 0.2.0, not released)

Tokens, press scales and the reduced-motion policy are in DESIGN.md. Android `LumenMotion` / `lumenPressFeedback` (`Motion.kt`), `LumenButton` and `IconAction` (`Controls.kt`), `AddButton` (`NavBar.kt`); web tokens and `.lumen-*` classes in `src/styles.css`; `src/lib/motion-tokens.test.ts` guards the two. New buttons use `LumenButton` (Android) or `.lumen-action` (web), never a bare `Button`. Nothing animates data yet: ring, progress, list inserts and amount changes are the next patch.

Verification status: the parity test runs on the web side only. The Android edits (Motion.kt, `LumenButton`, the nine button call sites, `IconAction`, `AddButton`, `Choice`) were not compiled here; Android build: pending CI verification. The `clickable(interactionSource, indication = LocalIndication.current)` overloads and `ButtonDefaults.shape` are the lines to look at first if CI fails. No device check of the press feel has been done.

## Design foundation (after 0.2.0, not released)

Tokens, contrast and rules are in DESIGN.md. Android `Palette` (Theme.kt) is the source; `src/styles.css` carries the same hex values and `src/lib/design-tokens.test.ts` (run from the repo root, part of `npm test`) fails on drift or on a contrast below the table. New UI reads `palette.*` / `var(--color-*)`, never a hex or ink at an alpha; a new token needs a current use. Money uses `HeroAmount` / `FinancialAmountStyle` / `.lumen-money`.

Verification status: the token test runs on the web side only. The Android edits (Palette, Typography.kt, the call sites) were not compiled here; Android build: pending CI verification. No device or screenshot check has been done: the Light cards (now lighter than the background instead of darker), the Light ring gradient and the dark glass of the web Add pill need a look on a phone and in a browser before 0016.

## Money input and currency signs (after 0.2.0, not released)

One parser per platform, one case table: `parseAmount` in `src/lib/money-input.ts` and `parseMoney` in `Money.kt` run the same cases (`src/lib/money-input.test.ts`, `android/app/src/test/java/app/lumen/data/MoneyTest.kt`). Change both together.

Rules: optional minus (- or U+2212); one currency sign or ISO code before or after; spaces (U+0020, U+00A0, U+2009, U+202F) only as 3-digit grouping; `.` or `,` as the decimal mark when the other is the grouping mark, or when it occurs once and is not followed by exactly three digits. A lone separator followed by exactly three digits (`1,234`) is grouping only when it is the selected currency's grouping mark (USD `,`, EUR `.`); with no currency it is refused as ambiguous; for a currency that groups with a space it is a decimal mark and the third decimal is refused. At most two decimals (`MONEY_DIGITS`) and 12 whole digits. A typed sign for another currency is refused in every field, with the currency of the thing being edited: Add and Assets use the selected currency; the Android budget uses the main currency (the budget has no other); every project field (editor, Saved, payment, cost) uses `Project.currency`, which an existing project keeps (the editor's drop-down is only for a new one); the web has one active currency.

Field rules, kept apart from parsing (`AmountRule` on Android, the checks beside `readAmount` on the web): expense, income, project price, payment and cost must be above zero; project Saved may be zero, never negative; an Android asset balance may be zero or negative; the budget must be above zero (Android) and may be set to zero on the web.

Opening a record never rewrites its amount: an edit field is filled with at most two decimals, and while the text is still exactly that, the stored value is saved as it was (`parseAmount(..., unchanged)` on Android, `sameAmount` / `readAmount({ original })` on the web), so an older value with more decimals is not rounded by a visit. No migration, nothing is rewritten at startup.

Android `Currency.sign()` asks the font about one character at a time (`displaySign`); `Paint.hasGlyph` on a whole abbreviation such as Br is unreliable. `currencyLabelText` never writes the ISO code twice. `plainAmount` rounds to two decimals and never prints an exponent, so an edit field always reads back.

Not changed: storage (amounts are still `Double` / `number`), the offered currencies (RUB, BYN, USD, EUR), the web currency model. Not verified here: the Android build and `MoneyTest` under Gradle (Kotlin sources were compiled and run with kotlinc 2.4.21 and a JUnit stub only). After applying, run the Android APK workflow on main, then `./gradlew testDebugUnitTest`.

## Spec 0.3.0 (docs only, nothing built)

`docs/ai/` holds the 0.3.0 spec, strings and phase plan; the owner's decisions are in `docs/ai/DECISIONS.md`. Next: phase P1 (Pages build, PWA essentials).

## Checks

`npm run typecheck`, `npm test` and `npm run build`. The first launch must show an empty Home with the budget and first-transaction prompts.
