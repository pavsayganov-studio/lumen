# Lumen: agent rules

Local-first monthly budget. Money stays on the device: no server ledger, no sign-in, no database in use
(`.grok/app-env.json`: auth off, `deploy.database` false).

Two clients:
- **Web PWA** in `src/` (TanStack Start, Vite, Zustand). The full product. Details: `HANDOFF.md`.
- **Android** in `android/` (Jetpack Compose). A smaller mirror: month dashboard with history, projects, assets, add expense,
  backup file. Languages (en, ru, be), currency and theme work.

Design system: `DESIGN.md`. Read it before touching UI on either client.

## Commands
- `npm run dev` · `npm run typecheck` · `npm run build` · `npm test` · `npm run lint`
- `npm run pack` → `repomix-output.xml` (everything except the lockfile, generated files, binaries, the Android wrapper and the auth, database and multiplayer plumbing). `npm run pack:android` → Android only.
- Android: `cd android && ./gradlew assembleDebug`. CI has two workflows that share the composite action `.github/actions/build-android`:
  **Build Debug** runs on Android pull requests and by hand (optional version name and code: `-PversionName`, `-PversionCode`; the defaults are
  in `app/build.gradle.kts`). **Build Release** builds the signed APK: by hand it is only an artifact (tick Publish to also create the release);
  pushing tag `vX.Y.Z` publishes it. The version name comes from the tag, the version code is the default in `app/build.gradle.kts`, so raise
  it before tagging. Release notes are generated, with the typed notes and the checksum in front; a hyphen in the name (`v0.3.0-rc1`) makes a pre-release.
- Only CI can build Android. Say so when it was not built; never claim an Android change works from reading alone.

## Where things live
- Web ledger: `src/lib/finance.ts` (cents inside, euros in the UI). State: `src/lib/store.ts`, localStorage key `lumen-budget-v1`.
- Web backup / language: `src/lib/backup.ts`, `src/lib/i18n.ts`. UI: `src/components/lumen/`.
- Android: `android/app/src/main/java/app/lumen/`
  - `data/`: `Model` (expense, category), `Period`, `Projects` (project math), `Money`, `Storage` (SharedPreferences), `Assets` (bank accounts, their total), `Backup` (JSON file).
  - `ui/`: `Theme`, `Dimens`, `Components`, `Controls` (fields, dialogs, pickers), `NavBar`, `Screens`, `ProjectScreens`, `AssetScreens`, `LumenApp` (state + navigation).
- Android versions: only `android/gradle/libs.versions.toml`. Gradle itself: `android/gradle/wrapper/gradle-wrapper.properties`.
  The app's own `versionName` and `versionCode` defaults: `android/app/build.gradle.kts`.
- Platform plumbing, leave alone unless asked: `public/__grok/`, `server/`, `scripts/grok-pwa-*`, `scripts/app-env-plugin.mjs`,
  `scripts/with-app-env.mjs`, `scripts/migrate.mjs`, `scripts/migration-plan.mjs`, `scripts/check-auth-invariant.mjs`,
  `src/lib/{auth,app-data,multiplayer,db.ts,preview-*}`.

## Invariants
- No sample data anywhere. The app opens empty on the real date and Home asks for a budget and a first transaction.
  Data saved before store version 2 that was sample data is dropped on load (`migrate` in `store.ts`). A new budget is 0.
- Currency (EUR, USD, RUB, BYN) changes the symbol only; amounts are never converted. `CURRENCIES` in `finance.ts` is the one table.
  First-launch default from the device language tag: Belarusian language or region BY → BYN, Russian → RUB, English → USD, anything else EUR.
  Web `defaultCurrency` (`finance.ts`), Android `currencyFor` (`Money.kt`). Saved once, so it never shifts when the language changes.
- Android currencies (`Currency` in `Money.kt`, the one table): EUR, USD, RUB, BYN, KZT ₸, UZS soʻm, AZN ₼, AMD ֏, KGS ⃀ (U+20C0), TJS SM.
  Uzbekistan has no official sign (the sum is written soʻm); Tajikistan uses the abbreviation SM. A sign the phone's font cannot draw is
  shown as the ISO code instead (`Currency.sign()`, `Components.kt`; the font is asked per character, `displaySign` in `Money.kt`, and the ISO
  code is never written twice). The web still has the first four only.
- Motion comes from `LumenMotion` (Android) and `--motion-*` / `--ease-*` (web), never a literal duration or curve; buttons are `LumenButton` / `.lumen-action`.
  Animation never delays saving or navigation and never changes a stored value.
- Colors come from the semantic tokens (Android `palette.*`, web `var(--color-*)`), never a hex or ink at an alpha; `design-tokens.test.ts` keeps both
  platforms and the contrast table in step. Money is set in tabular numerals (`HeroAmount`, `FinancialAmountStyle`, `.lumen-money`).
- Typed amounts go through one strict parser per platform (`parseAmount`, `money-input.ts`; `parseMoney`, `Money.kt`) with one shared case table.
  Never read an amount with a regex that drops characters, never round away a third decimal, never take a sign for another currency as the
  selected one. Edit fields are filled with `amountInput` (web) or `plainAmount` (Android): two decimals at most, no exponent. The currency
  passed to the parser is that of the edited thing (`Project.currency` for a project, never the Home view); while a field still shows what it
  was filled with, the stored value is kept (`unchanged` / `original`), so a visit never rounds an older amount.
- Android amounts carry their own currency: `Expense.currency`, and `Project.currency`, chosen when the project is created (its payments use it).
  Saved amounts are never converted. Budget-mode Total lists each currency side by side. Only display totals use exchange rates (`Rates`,
  `data/Rates.kt`): the Assets total and the Accounting dashboard. Settings holds the main currency: new expenses start in it, the budget is in
  it, and saved entries with no `currency` field (older versions) are read as being in it.
- Android offered currencies (`OFFERED_CURRENCIES`, `Money.kt`): RUB, BYN, USD, EUR, in that order, always. Every currency menu and picker offers these four and
  nothing else (Home menu, Assets, the main currency in Settings, the currency inside an amount field, the new-project drop-down); there is no setting for
  it. The other six stay in `Currency` so older saves read and show. An amount in one of them is still counted and listed side by side under Total, but
  cannot be picked; a view in such a currency falls back to Total (Home) or the main currency (Assets).
- Android exchange rates: `Rates` = units per 1 USD, saved under key `rates` (not in the backup). Fetched only while the app is open
  (`LaunchedEffect` in `LumenApp`): when the saved rates are a day old or more, or a currency that is offered, is the main one or is in use has none (`Rates.needsUpdate`). Each
  of those currencies reads `https://www.google.com/finance/quote/USD-XXX` (the `data-last-price` attribute; Google Finance has no public API,
  so this can break). Only currency codes are sent. A rate that fails keeps its old value and is tried again the next time the app opens.
  There is no background work: no WorkManager, no boot receiver, no wake lock. An amount without a rate is never guessed: it is listed
  beside the total (Assets) or counted in a note (Accounting). The app itself asks for `INTERNET` only.
- Android Home dashboard mode (Settings, key `dashboard`): **Budget** (the ring, Budget / Spent / Available) or **Accounting**: income in green on the
  left, expenses in red on the right, the balance below (`AccountingSummary`, `Screens.kt`). One currency shows its own entries; Total converts to
  the main currency at the saved rates. Income (`Income`, key `income`, backup version 4) is entered on the Add screen in Accounting mode only
  (Expense / Income switch) and shows in History with a green plus. The ring and Budget figures stay Budget-mode only.
- Android Home shows one period and one currency (`ViewBar`, `Controls.kt`). Period: the current calendar month by default, or a
  date range from the calendar (`Period`). Currency: Total or any offered currency; its button shows the ISO code only, never a sign.
  Neither is saved.
  History lists only what is in view. A whole month in one currency shows the ring: in the main currency with Budget, Spent and
  Available, in any other currency empty with what was spent (the budget is in the main currency only). A date range or Total shows
  Spent only.
- Android categories: the built-in English ids plus categories the person creates (`Category`: id `c<millis>`, the name as typed, a color
  from a fixed list). Saved under key `categories` and in the backup. Names are unique ignoring case among the categories shown.
  Built-in names come from `categoryName`; custom ones are shown as typed. Any category can be renamed (pencil on the Add screen opens the
  editor) or deleted (trash, asks first). A renamed built-in has an entry with the new name; a deleted category stays on file with
  `removed = true`, so it leaves the Add screen but expenses that used it keep their name in History. None is selected when Add opens.
- Android expense: amount with its currency in a drop-down inside the field (starts in the main currency), an optional Comment (`Expense.title`,
  may be empty; History then shows the category as the title) and a required category.
- Languages: Russian on a Russian device, Belarusian on a Belarusian one, English otherwise. Web: `i18n.ts`. Android: `res/values*/strings.xml`.
  Every new Android string goes into all three files.
- Themes: Dark and Light (Cloud Dancer `#F0EEE9`, never pure white), Auto follows the phone. Web: `data-theme` on `<html>`.
  Android: `Palette` in `ui/Theme.kt`.
- Bottom bar: Home, Transactions, Accounts, Projects, Settings (web, `navbar.tsx`).
  Android: Home first, Settings last (both always there, locked), and Projects and Assets between them: each can be switched off (key `hidden_tabs`)
  and moved with the arrows in Settings (key `tab_order`, `loadTabOrder` repairs unknown or missing names). The bar is on every screen, the
  editors included. Add is a round accent button (`AddButton`, `ui/NavBar.kt`) floating in the lower-right corner of the four section screens, above
  the bar, whichever tabs are shown; it is not a tab and cannot be switched off. The Add screen, the forms (Budget, Project editor, Asset editor) and
  the project screen do not show it. Section lists end with `Dimens.fabClearance` so the button never covers the last row.
- Android Home is the dashboard for the chosen period and currency plus the History section for the same view, open by default.
  History lists those expenses newest first, one block per day (a date, then that day's rows, a hairline between days), and deletes in place.
- Android assets (`data/Assets.kt`, `ui/AssetScreens.kt`): bank accounts typed in by hand (`Asset`: bank, amount, currency), shown on the
  Assets tab under the total and its "As of" date; a tap opens the account card. The total is in the chosen currency (the main one until
  another is picked; not saved). The total converts every account at the saved rates; an account whose currency has no rate yet is not added in
  and is listed beside the total as not converted. Tapping the total moves to the next offered currency (the drop-down does the same). Saved under
  key `assets` and in the backup.
- Android drop-downs (`MenuButton`, `Controls.kt`): the one control for a value picked from a short list. Used for the Home currency menu,
  the Assets currency, the main currency, the dashboard mode and the theme in Settings, and the currency inside an amount field (`AmountField`).
- Projects: `scheduleRows` (web) and `Project.rows` (Android) are the single list of planned payments. A row is paid only by a
  recorded transaction with the same `planRef` (web also `paidBefore` for old installments). Never assume payment by date;
  unpaid rows stay Due. Balance due = price − recorded payments.
- Android projects: kinds Home, Car, Trip, Other; price; optional target date; schedule = `PlanItem`s. "Split the balance" replaces
  the unpaid rows with N monthly payments (cents exact); "Add planned cost" adds one dated row. A payment is a real `Expense` with
  `projectId` (+ `planRef`) in the normal history and the month's spending. Deleting a payment un-pays its row. Deleting a project
  keeps its payments, detached. `Project.saved` is money put aside, typed in by hand (a field in the project editor, or a tap on Saved on the project
  screen): it is not a payment and never changes the balance due. The project screen shows price, saved and paid as three nested rings on the scale of
  the price (`ProjectRings`, `Components.kt`), with a Price / Saved / Paid / Balance due grid under them. The web project already has its own saved amount.
- Posted spending, the ring and the trend ignore future plan rows; only Upcoming merges them in.
- Category ids stay English; display names come from `catLabel`.
- Android UI: system bars are handled once, in `LumenApp` (`safeDrawingPadding`). Rows that pair a label with an amount use
  `TxRow` so long names truncate instead of overlapping. Touch targets are at least 48dp (`Dimens.touch`).

## Storage (never lose data)
- Web: Zustand `persist` to localStorage; after loading, the app asks the browser for persistent storage (`keepStorage`) so the
  data is not evicted under storage pressure.
- Android: SharedPreferences `lumen` (keys `extra` = expenses, `projects`, `budget`, `currency`, `theme`, `categories`, `assets`, `income`, `dashboard`, `hidden_tabs`, `tab_order`, `rates`). The platform writes
  atomically and flushes when the app stops. Text that fails to parse is copied to `unreadable_<key>` before anything is saved
  over it. Never replace a loader with `getOrDefault(emptyList())`. Loaders heal themselves: `readList` keeps the sound records when only some are
  damaged, settings with an unknown value fall back to their default, `loadTabOrder` repairs the tab order.
- Android hardening: HTTPS only (`usesCleartextTraffic=false`, `res/xml/network_security_config.xml`, system certificate authorities only); anything read
  from outside is capped (`data/Limits.kt`: backup file 8 MB, web page 2 MB) and a restored file with a NaN or infinite number is refused
  (`Ledger.isSound`). No exported component besides the launcher activity, no `FLAG_SECURE`, no logging of amounts. Keep it that way.
- Android forms: every editor page is a `FormScreen` (`ui/Controls.kt`: Close, 28sp title, fields `Dimens.gap` apart); every dialog is `FormDialog`
  (card-rounded, quiet Cancel, filled confirm, red when `destructive`). A value picked from a short list is a drop-down (`MenuButton`, with a small
  `title` in forms); there are no chips for it. Sizes come from `Dimens`, not literals.
- Android `allowBackup` stays false: no cloud copy of financial data. Moving to another phone = the backup file.
- Android backup (Settings): one readable JSON file through the system file picker (`data/Backup.kt`), no permissions, no network.
  `{app: "lumen-backup", version: 5, exported, budget, expenses, projects, categories, assets, income}`. Restore replaces all of them after a
  confirmation; currency, theme and language stay as the phone has them. The file is not encrypted; the UI says so.
  Add fields only with a version bump and keep reading the old ones: version 1 files load, their entries take the phone's main currency;
  version 2 files load with no assets and no deleted or renamed built-in categories; versions below 4 load with no income; versions below 5 load with saved 0. Dashboard mode,
  bottom-bar tabs and rates are phone settings, not part of the backup.
- Web backup: `LUMEN1` code (gzip + base64url, optional password). Not interchangeable with the Android file: the models differ.
- Updating the Android app keeps data only if the new APK has the same package (`app.lumen`), the same signing key and a higher
  `versionCode`. Never ship a debug-signed APK over a release one; uninstalling erases the data.

## Android distribution and Play Protect
- Play Protect scans apps installed from outside Google Play and asks about an APK it has not seen (it knows APKs by hash, so every release
  is new). Code cannot turn that off and appeals do not remove it. Steps and the registration walk-through: `HANDOFF.md`, Play Protect.
- Google's developer verification (apps must come from a registered developer and key) is enforced from September 2026 in Brazil,
  Indonesia, Singapore and Thailand, and worldwide from 2027. A free limited distribution account (no ID, up to 50 authorized devices)
  covers personal builds: Android Developer Console, register package `app.lumen` with the release signing key.
  Check https://developer.android.com/developer-verification before relying on dates.
- Keep the APK small and readable: the app asks for `INTERNET` only (the rate lookup); WorkManager and its boot receiver, `WAKE_LOCK` and job
  services are gone. No analytics, ads, account or third-party SDK; dependencies are AndroidX and Kotlin. The release is not minified, so the code
  reads as in the repository. A change that adds a permission, a receiver, a service or a dependency needs a reason in `CHANGELOG.md`.
- GitHub Actions are pinned to commit SHAs (the tag stays in a trailing comment) and Dependabot moves them. Release notes carry the APK's
  SHA-256 and the signing certificate's SHA-256, so a download can be checked with `apksigner verify --print-certs`.
- Build Release reads the repository variable `ADI_REGISTRATION_SNIPPET` (the Console's ownership snippet, not a secret) into
  `assets/adi-registration.properties`, verifies the signature with apksigner and shows the certificate SHA-256 in the run summary.
  The generated file is git-ignored. Never commit a keystore.
- Keep what builds reputation: one package name, one release key, release (not debug) APKs from GitHub Releases.

## Spec 0.3.0 (planned, not built)
`docs/ai/SPEC-0.3.0.md` (requirements), `I18N-0.3.0.md` (strings in en, ru, be), `TASKS-0.3.0.md` (phases P1 to P8) and `DECISIONS.md` (owner decisions, they win over the spec) describe what 0.3.0
should become: data format v3 shared by web and Android, edit and delete, category management, budget per currency, file and code transfer,
GitHub Pages hosting, GEL. Read the spec before touching the data format, backup, transfer, categories, budgets or hosting. The files are not
in `npm run pack`: attach the one you need. This file says what is true today; a phase moves its rules here only when it ships.

## Principles
KISS, YAGNI, DRY, SOLID. No dead code, no unused dependencies, no speculative features. One place per fact
(versions, colors, currencies). Keep logic out of composables and components; pure project and backup logic lives in `data/`.

## Working agreement
- Smallest diff that solves the task. Say what changed and why in a few lines; no restating the request.
- Every change ships as one Python patch script named `lumen_patch_NNNN_slug.py` (a new number each time). It needs main and a clean
  tree, checks that each edit fits exactly once, runs the checks the touched files can affect, rolls back on a failure the patch
  caused, commits, pushes to main and deletes itself after a successful push. Full rules: `docs/PROJECT_INSTRUCTIONS.md`.
- We always push to main; no branches or pull requests. Android CI runs only on pull requests and by hand, so after an Android
  patch run **Build Debug** manually on main.
- A check blocks a patch only when the patch can cause the failure: Android-only and docs-only patches skip the web checks; a failing
  web check is re-run on the untouched files and blocks only on new failures (`npm test` is compared by failing test name).
- Before claiming done: `npm run typecheck`, `npm test`, `npm run build` for web changes, and for Android a green **Build Debug** run.
- Check versions on official release pages; never guess one.
- Never put secrets, keystores or `.env` files in git.
