# Changelog

## Unreleased

- Android: pick the color of a category when you create or edit it, built-in ones included. Every category now shows its color in the Add list.
- The bottom bar floats above the content on frosted glass, on Android and the web; lists scroll beneath it.
- A calmer Home: a lighter ring that fits the screen and starts at 12 o'clock, without dots or glow, with the label above the figure and the percent of the budget used below it. Over budget is said in words with the real percentage. Without a budget there is no empty ring, just what was spent and a way to set one. The repeated "Available" figure is gone. In Accounting mode the balance comes first.
- After you save or delete something, Lumen now shows the change: a new entry settles into the list, the amount in the ring updates with a short fade, and the ring moves smoothly to its new share. Nothing moves on start, restore or when you switch period or currency, and saving never waits for it.
- Motion foundation: one set of motion tokens (durations and four curves) on both platforms, kept in step by a test. Every Android button (`LumenButton`), the icon actions and the Add button, and on the web the primary buttons, icon buttons, month pill, cards and Add pill, now give the same quiet press feedback (a 1 to 4 percent scale on the visual layer, 85ms in, 130ms out; the touch target and disabled controls do not move). Selected choices fade their color. With reduced motion on the web, presses and transitions stop.
- Design foundation: one set of semantic color tokens per theme (Android `Palette`, web CSS variables, kept in step by a test), with a refined palette: deeper dark surfaces, warm Cloud Dancer surfaces, accessible text, accent, good, danger and savings colors in both themes (contrast checked, see DESIGN.md). Cards, controls, menus, dividers, ring and progress tracks, the bottom bar indicator and disabled buttons read the tokens instead of ink at some alpha.
- Savings orange now follows the theme (it was 2.0:1 on the Light background). The Light ring and Add button gradient is darker at its start so the icon on it is readable.
- Amounts use tabular, lining numerals (Android hero amount, list and stat figures; web hero amount).
- Android inputs have a visible outline; the web has a keyboard focus ring. A 4-point `Space` scale backs `Dimens`.
- Money input, completion: every Android amount field now checks the sign against the currency of what is edited: the budget (main currency), project price, Saved, payments and costs (the project's own currency, also when it is edited from another Home currency view), asset balances and the Add screen. A typed `$` in a BYN project is refused like it already was on Add.
- Money input: opening a record and saving it without touching its amount keeps the stored value exactly, also an older value with more than two decimals (Android budget, project, Saved, payment, asset; web budget, allocation, transaction, project and its costs). Nothing is rewritten at startup.
- Android: the ISO-code fallback of a sign is covered by tests; every currency refuses every other currency's sign (unit test).
- Money input (Android and web, one rule set): a typed amount is read strictly. Decimal comma or point, spaces, no-break and narrow spaces and valid grouping (`1,234.56`, `1.234,56`, `12 345,67`), a minus (also U+2212), and one currency sign or ISO code are accepted. Anything else is refused with a message under the field in English, Russian and Belarusian: no more `1,234.56` read as 1.23456, no `12abc34` read as 1234, no minus silently dropped, no third decimal rounded away. A lone `1,234` is read by the selected currency's own grouping mark; a typed sign for another currency is refused. Storage is unchanged.
- Android: a currency sign is checked character by character, so Br, SM and soʻm show as written instead of falling back to BYN, TJS and UZS; the ISO code is never written twice (no more `KGS  KGS`). Edit fields are filled with at most two decimals and never an exponent.
- Android: project Saved can no longer be negative; an account balance can (a minus used to be dropped).
- Android: first unit tests (`MoneyTest`, JUnit 4.13.2). CI still only assembles; run `./gradlew testDebugUnitTest` to run them.
- Web: a project form refuses an unreadable amount instead of saving it as 0.
- Android: a project has a **Saved** amount: money put aside toward the price, typed in the project editor or by tapping Saved on the project screen. The project screen shows price, saved and paid as three nested rings (the price is the full circle) and a Price / Saved / Paid / Balance due grid. Saved is not a payment; the balance due is unchanged. Backup is version 5; older backups still restore.
- Android: every currency menu and picker offers only RUB, BYN, USD and EUR. The Needed currencies setting is removed; amounts already saved in other currencies still show and are counted under Total.
- Icon (Android and the web favicon): the orange segment is the last 15% of the ring, about 4 to 6 o'clock, like the redline of a gauge. The icon is no longer mirror-symmetric.
- Android: the app icon is symmetric: even ring, equal gaps, the orange segment and the spark exactly centred. The Home ring has a track and fill of one width, starts at the top and is lit top to bottom. The web favicon matches.
- Android: Settings, Bottom bar: Home first and Settings last stay; Projects and Assets can be switched off and moved up or down. The + button is always on the section screens.
- Android: one look for forms and dialogs. Every editor page has the same frame and spacing; dialogs are rounded like cards with a filled Save (red for a deletion). New category shows its color and a length counter. A project's type and currency are drop-downs, like everywhere else.
- Android: safer and self-healing. HTTPS only; a backup file or web page larger than 8 MB or 2 MB is refused; a restored file with an impossible number is refused; one damaged saved record no longer hides the rest of its list.
- Android: Home shows the currency in the upper-right corner as its ISO code only (USD, EUR, ...), with no sign.
- Android: Settings, Needed currencies: one drop-down with a check box and the full name of every currency (ISO code at the right). It stays open while you tick. It replaces the long list of check boxes.
- Android: no background work. WorkManager is removed, so the app no longer carries its boot, wake-lock and network-state permissions; exchange rates refresh when the app is opened, at most once a day. The only permission left is INTERNET.
- CI: GitHub Actions are pinned to commit SHAs. Release notes list the signing certificate's SHA-256 next to the APK's.
- CI: Build Release can prove ownership of the signing key for Android developer verification. Save the Console's snippet as the repository variable `ADI_REGISTRATION_SNIPPET`; the APK then carries `assets/adi-registration.properties`. The run summary shows the signing certificate's SHA-256, and the APK signature is verified with apksigner.
- Docs: how Play Protect really behaves, the registration steps, and limited distribution is up to 50 devices (was 20).
- Android: Home keeps the ring for every currency picked in the upper-right menu. The main currency shows Budget, Spent and Available as before; another currency shows the same ring, empty, with what was spent, because the budget is in the main currency only. A date range or Total still lists what was spent.
- Repo: removed the unused `currentMonthKey` (web) and the unreferenced screenshots in `attachments/`.
- Android: Settings lists the currencies; tick the ones you use. Every currency menu and picker (Home, Assets, the amount field, new project) offers only those.
- Android: exchange rates from Google Finance for the ticked currencies, refreshed while the app is open, at most once a day. Only currency codes are sent. The Assets total now converts every account; amounts without a rate are listed beside it.
- Android: Home dashboard mode in Settings. **Budget** is the same as before. **Accounting** shows income in green on the left, expenses in red on the right and the balance below; Total converts to the main currency. Income is entered on the Add screen in this mode. Backup is version 4 (income); older backups still restore.
- Android: tap the Assets total to move to the next ticked currency.
- Android: choose which tabs the bottom bar shows (all on by default; Settings always stays).
- Android: the Add button no longer sits in the bottom bar; it floats in the lower-right corner of Home, Projects, Assets and Settings.
- Android: Assets tab replaces Insights. Add bank accounts by hand (bank, amount, currency); the total shows the date it is as of and its currency is a drop-down. Rates are not wired yet, so other currencies are listed beside the total, not converted.
- Android: add expense has the currency as a narrow drop-down inside the amount field; "Name" is now an optional "Comment"; no category is preselected.
- Android: pencil renames a category, trash deletes it (built-in ones too). Expenses of a deleted category keep its name in History.
- Android: History is open by default and grouped by day, newest first, with a separator between days.
- Android: main currency and theme in Settings are drop-downs. Backup is version 3 (assets, renamed and deleted categories); older backups still restore.
- CI: two workflows, **Build Debug** (pull requests and by hand) and **Build Release** (signed; by hand, or a `vX.Y.Z` tag publishes a GitHub release with generated notes, the checksum and a pre-release flag for hyphenated versions). Both take an optional version name and code, upload a named APK with its SHA-256 and write a run summary. The shared steps live in `.github/actions/build-android`.
- Toolchain: Android Gradle plugin 9.5.1, Kotlin Compose plugin 2.4.21, Gradle 9.9.1.
- Docs: owner decisions D-1 to D-7 in `docs/ai/DECISIONS.md`. `npm run pack` now includes `scripts/`, `server/` and `.github/`.
- Docs: 0.3.0 spec in `docs/ai/` (data format v3, edit and delete, category management, budget per currency, file and code transfer, GitHub Pages, GEL). Nothing is built yet.
- Android: each expense and project has its own currency. Added Kazakh tenge, Uzbek sum, Azerbaijani manat, Armenian dram, Kyrgyz som and Tajik somoni. Home and Insights have a currency menu (Total or one currency) in the upper-right corner.
- Android: reporting period on Home and Insights. The current month by default; tap the title for another month or a date range from the calendar. History follows the period and currency.
- Android: create your own expense categories on the Add screen. Backup is version 2 (currencies and categories); older backups still restore.
- Design system: raised surface token, one field-style button, ISO-code fallback for signs the font cannot draw.

## 0.2.0

- Android: Projects tab for big purchases (home, car, trip, other) with price, target date, payment schedule, balance due and Pay buttons that record real expenses.
- Android: Home shows one month; tap the title to pick any month and year (Insights follows). History moved under the dashboard, collapsed by default, with delete.
- Android: the bottom bar stays on every screen; Add is a large raised accent button.
- Android: backup and restore through one JSON file. Unreadable saved data is kept instead of overwritten.
- First-launch currency follows the device: Belarusian BYN, Russian RUB, English USD, otherwise EUR. Web and Android.
- Web asks the browser for persistent storage. Design system documented in DESIGN.md; rules in AGENTS.md (CLAUDE.md points to it).

## 0.1.0

- Sample data is gone from web and Android. The app opens empty on the real date; Home asks for a budget and a first transaction. Sample data saved by earlier versions is dropped on load.
- Light theme (Cloud Dancer) beside Dark, on web and Android. Settings: Auto, Light, Dark.
- Bottom navigation on both clients. Web: Home, Transactions, Accounts, Projects, Settings. Android: Home, History, Add, Insights, Settings.
- Currencies: euro, US dollar, Russian ruble, Belarusian ruble, each with its official symbol. Symbol only; amounts are not converted.
- Belarusian on web and Android. Russian and Belarusian follow the device language, English for all others.
- New app icon: budget ring with a cyan arc, an orange saving segment and a spark.
- Trend and yearly charts no longer fill in made-up history or stop at November 2026.
- Android persists the budget. A signed release APK is published from a version tag.

## 2026-11-17 (journey review)

- First launch asks for a clean start or sample data. The pinned November clock applies to sample data only; real data uses the real date. A new budget starts at 0 and Home prompts for it. Erasing or loading sample data needs a second tap.
- Goals became Projects: new Trip kind, target date with the monthly amount that meets it, notes, a schedule of costs with dates, Pay buttons that record real transactions, and a project screen with progress, schedule and history. Unpaid rows stay Due instead of vanishing; payments are never assumed by date.
- Transactions can be tagged to a project. Transfers have a No category option, default to Savings only when moving into a saving account, and cannot target the same account. Editing a plain transfer no longer turns it into food spending.
- Chart ranges start at the first transaction instead of a fixed 2026 date. Days remaining follow the app clock.

## 2026-11-17

- Android: manual-only CI build, Gradle wrapper, AGP 9.4 / Gradle 9.6 / Kotlin 2.4 / Compose 1.12, system-bar insets, no overlapping rows, readable text fields, back button, rotation-safe state, backups off. Code split into `data/` and `ui/`.
- Repo: removed build output, Grok sandbox tooling and agent docs, unused dependencies, dead code. Added `.gitignore`, `CLAUDE.md`, repomix config, Dependabot.

## 2026-11-14

- Production pass. Removed unused English-only helpers. Chart labels follow the language. Long labels stay inside their boxes in English and Russian. Ledger, goals, and backup codes are covered by tests. App version is 1.1.0.

## 2026-11-10

- Local backup codes. Open codes carry a checksum. Optional passphrase locks the code with AES-GCM. Data is still never uploaded.
- Goals. Save toward a price, or pay in parts with a down payment, term, and yearly rate. Future installments appear on Upcoming.
- Language follows the phone: Russian or English. Settings can override it.
- Demo goals: an apartment you are saving for, and a car paid in parts from December 2026. November’s budget numbers stay the same.

## 2026-11-09

- First Lumen budget: ring, insights, transactions, accounts, and the Android debug workflow.
