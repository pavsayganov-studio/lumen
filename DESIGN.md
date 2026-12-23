# Lumen design system

Calm, dark-first, one accent. Numbers are the hero; everything else stays quiet. Both clients share the same tokens;
web lives in `src/styles.css` (`@theme`), Android in `ui/Theme.kt` (`Palette`) and `ui/Dimens.kt`.

## Principles
1. One clear path per task. One primary action per screen, in the accent color.
2. Money is the biggest thing on the screen; labels are muted and small.
3. Color carries meaning, never decoration: accent = action and progress, green = good, red = due or destructive, category colors = categories.
4. Both themes are premium. Light uses Cloud Dancer `#F0EEE9`, never pure white.
5. Nothing important is reachable only by a gesture. Touch targets are at least 48dp; icon-only controls have a description.

## Color
One set of semantic tokens per theme. Android: `Palette` in `Theme.kt` (the source of truth). Web: CSS variables in `src/styles.css`.
`src/lib/design-tokens.test.ts` fails when the two drift apart or a contrast below drops.

| Token (Android / web) | Dark | Light | Use |
|---|---|---|---|
| bg / `--color-bg` | `#080D14` | `#F0EEE9` | screen background (Light is Cloud Dancer, never pure white) |
| surface / `--color-surface` | `#101720` | `#F7F5F0` | level 1: cards |
| raised / `--color-raised` | `#171F2B` | `#FCFAF6` | level 2: menus, anything floating one step above a card |
| interactive / `--color-interactive` | `#1C2735` | `#E9E7E1` | level 2: a tappable value (date, currency menu, unselected chip), month pill, icon button |
| selected / `--color-selected` | `#153345` | `#DCECF0` | selected destination or option (bottom bar indicator) |
| ink / `--color-fg` | `#F2F5F8` | `#191E26` | primary text |
| muted / `--color-muted` | `#A8B3C1` | `#505C6B` | secondary text, inactive icons |
| faint / `--color-faint` (web) | `#8996A8` | `#626C79` | tertiary text |
| accent / `--color-cyan` | `#50D2F5` | `#087493` | actions, selection, progress |
| accentFrom, accentTo / `--color-accent-from`, `-to` | `#7AF0FF`, `#1AA4FF` | `#0E8AAE`, `#087493` | gradient of the ring, progress bars, Add button |
| onAccent / `--color-on-accent` | `#08212B` | `#F7F5F0` | text and icons on accent |
| good / `--color-good` | `#48C99A` | `#08734F` | paid, positive |
| danger / `--color-danger` | `#FF788A` | `#B8293F` | due, delete, error |
| savings / `--color-savings` | `#F4A261` | `#A84D13` | the Savings category and the saved ring of a project |
| divider / `--color-divider` | `#25303D` | `#E0DDD5` | hairline between groups; decorative, never the only edge of a control |
| controlOutline / `--color-control-outline` | `#7C8BA0` | `#7A8392` | the edge of an input (3:1 against bg and surface) |
| track / `--color-ring-track` | `#25303D` | `#DFDDD6` | the empty part of a ring or progress bar |
| disabledSurface, disabledContent (Android) | `#1C2735`, `#6F7C8E` | `#E9E7E1`, `#8A929E` | disabled button |
| focus / `--color-focus` (web) | `#50D2F5` | `#087493` | keyboard focus ring |
| chart grid / `--color-chart-grid` (web) | `#25303D` | `#E0DDD5` | chart grid lines (same as divider) |

Categories (same in both themes): Housing `#2EE6C7`, Transportation `#4C8DFF`, Food & Drink `#E15CF0`, Shopping `#8B7CFF`,
Entertainment `#F6C445`, Health `#34D399`. Savings follows the theme (`savings` above).

Contrast (WCAG 2.x, checked by the test): ink and muted 4.5:1 or more on bg, surface, raised and interactive; accent 4.5:1 on bg, surface and
raised; good, danger and savings 4.5:1 on bg and surface; onAccent 4.5:1 on accent and accentTo, 3:1 on accentFrom; controlOutline 3:1.
Known limits: in Light, accent text (4.32:1) and faint text (4.31:1) must not sit on `interactive`, and accent text (4.40:1) must not sit on
`selected`; the ring track is decorative (the arc and the amount carry the meaning). Not yet audited: category colors in Light (Entertainment
`#F6C445` is weak on Cloud Dancer) and chart label contrast, both for the web visual patch.

Rules: no pure white or pure black full-screen background; accent is a minority of the screen; a neutral amount uses ink, not accent; orange
only for saving and projects; red for a meaningful negative state; meaning is never carried by color alone. Not defined yet because nothing
uses them: warning, scrim, focus on Android (Material draws its own).

## Type, space and shape
- Money is set in tabular, lining numerals: `FinancialAmountStyle` (17sp, medium) and `FinancialHeroStyle` (40sp, semibold) on Android, `.lumen-money`
  on the web. The hero stays at 40sp for now: the brief's 42 to 46sp needs the Home layout work, not a token change.
- Web: Outfit; hero 3.05rem, micro 0.6875rem; card radius 1.35rem. Android: system font; screen titles 28sp, section titles 18 to 22sp, captions 12 to 13sp.
- Spacing: 4-point scale, `Space` on Android (xxs 4, xs 8, s 12, m 16, l 20, xl 24, xxl 32, xxxl 40). `Dimens.screen` is `Space.l`, `Dimens.gap` is `Space.s`.
- Shape: card 22dp (`Dimens.card`), control 16dp (`Dimens.control`), touch target 48dp.
- Surfaces: three levels. Level 0 bg; level 1 surface (cards, no border); level 2 raised and interactive. Elevation only where it shows depth.
  Dividers are avoided; spacing separates. The one exception is the hairline between days in History.

## Components
- **Bottom bar**: Home first and Settings last, always there; Projects and Assets between them can be switched off and moved with arrows in Settings. Always visible.
  Selected = accent icon and label on a 16% accent indicator.
- **Add button**: 56dp circle floating in the lower-right corner of the section screens, 20dp from the edges, above the bar. Accent gradient
  (`accentFrom → accentTo`), `onAccent` plus icon, accent glow. Lists end with `Dimens.fabClearance` so it never covers the last row. Hidden on the
  Add screen and the forms, where Save sits.
- **Check row** (`CheckRow`): checkbox and label, the whole 48dp row toggles; accent when checked. A locked row is checked and dimmed. Used for the
  bottom-bar tabs in Settings, each row followed by two 48dp arrow buttons (up, down; dimmed at the ends, a blank of the same width on the pinned rows).
- **Accounting summary**: two columns, income (label muted 13sp, amount 22sp semibold in `good`) on the left and expenses (same, in `danger`) on the
  right; below them the muted "Balance" and the 40sp balance, with a muted note when some amounts had no rate.
- **Period title**: month and year with a ▾, or a date range (one step smaller). Tap opens a year stepper and a 3×4 month grid; "Date range" opens the calendar (tap the first day, then the last). Used on Home.
- **Drop-down** (`MenuButton`): the one look for a value picked from a short list: a field-style button (48dp, control radius, ink 6%) with a ▾.
  The menu is a raised surface; the current item is in accent. Used for the currency menu in the upper-right corner of Home (Total first, then
  RUB, BYN, USD, EUR, by ISO code only, no sign), the currency of the Assets total, and the main currency and the theme in Settings (full
  width). Inside an amount field it is the narrow form: the currency sign only, at the right edge.
- **Form page** (`FormScreen`): Close, a 28sp title, then the fields, all `Dimens.gap` (12dp) apart. The project kind and currency are drop-downs with a small muted title above the value, the same look as a date field.
- **Category list** (Add): all categories as colored text rows, none selected when the screen opens. Each row ends in a pencil (opens the
  category editor in place of the form) and a trash (asks first): 22dp muted icons in 48dp targets. "+ New category" in accent below the rows.
- **History**: a section header with the count and ▾/▴, open by default. Rows are grouped by day, newest first: a muted date, then that
  day's rows (comment or, without one, the category as the title; the category beneath a comment; amount; ✕ to delete). A hairline separates days.
- **Assets**: the total on top (muted title with the currency drop-down at the right, 40sp figure that moves to the next offered currency when
  tapped, muted "As of" date and "Rates updated" date; currencies without a rate beneath as not converted), then the add-account button (a prompt card while there are none), then one row per account; a tap opens its card.
- **Progress bar**: 8dp, rounded, accent gradient on ink 8%. Used for a project's paid share on its card in the list.
- **Project rings** (`ProjectRings`): three nested rings on one scale, the price being the full circle: price outside (ink at 50%), saved in the middle
  (`SavingsColor`, the orange of saving), paid inside (accent). 14dp strokes, 8dp apart, each on a 20% track; the price is in the middle. Under them a
  two-by-two grid (`Stat` with a colored `dot` as the key): Price, Saved, Paid, Balance due; a tap on Saved opens the amount dialog.
- **Row (`TxRow`)**: title truncates, amount stays; subtitle muted 13sp. Paid rows ✓ in good, due rows amount in danger.
- **Dialogs** (`FormDialog`): bg surface, card radius, title 20sp, fields 12dp apart; a quiet muted Cancel and a filled confirm button (accent, or danger red for a deletion, dimmed while the form is not valid). New category: a dot in the color it will get, the name field, a length counter. Dates use the system date picker.
- **Choice chips**: 48dp, accent fill when selected.

## Mark and ring
The app icon is a ring that starts at 6 o'clock and runs clockwise, like a gauge: a track, a cyan arc for the first 85% and an orange segment for the last 15%
(36 to 90 degrees clockwise from 3 o'clock, about 4 to 6 o'clock, the redline). Arc ends (centre lines, round caps, a small equal gap at each junction): cyan 100.5 to
25.5, orange 46.5 to 79.5. The spark sits at the exact centre. The Home ring shares the track and the stroke width: one stroke width, the fill starts at the
top (12 o'clock) and is lit from top to bottom.

## Changes in 0.2.0
- Palette gained `accentFrom`, `accentTo` and `danger`; the budget ring now uses the palette gradient (it was a fixed dark-theme cyan, wrong in Light).
- Android category colors now match web (Entertainment and Health had fallen back to Shopping's purple).
- `Dimens` introduced for shared sizes; new code uses it instead of literals.
- Raised accent Add button replaces the small outlined bar item.

## Changes after 0.2.0
- New token: **raised** surface (`Palette.raised`, ink at 10% over bg) for menus and anything floating one step above a card. Dialogs stay on bg.
- Field-style button (48dp, control radius, ink 6%) is now the one look for a tappable value: dates, the currency menu.
- A currency sign the phone's font cannot draw falls back to the ISO code, so no empty boxes in money. Chips always use the ISO code.
- Custom category colors come from a fixed list of six, none equal to a built-in category color; the person picks a name, not a color.
- Amounts of different currencies are never merged into one figure: each gets its own line, in the same size and weight.
- Drop-downs replace chips for the main currency and the theme; icon-only actions (`IconAction`) have a description that names the item.
- An amount that cannot be read is shown under its field in the error color (`Field`, `AmountField` take `error`); Save stays disabled. On the web the same reason appears as a toast.

## Motion
Animation confirms an action or explains a change. It never delays saving or navigation, never changes a stored value, and is cheap: it draws in
the graphics layer or changes a color, it does not relayout. Android: `LumenMotion` in `Motion.kt` (the source of truth); web: `--motion-*` and
`--ease-*` in `src/styles.css`. `src/lib/motion-tokens.test.ts` fails when the two drift apart.

| Token | ms | Token | ms |
|---|---:|---|---:|
| Press | 85 | Insert | 240 |
| Release | 130 | Amount | 220 |
| Selection, Color, Focus | 160 | Sheet enter, exit | 260, 200 |
| Tab | 180 | Progress | 360 |
| Content | 200 | Screen | 220 |

Curves: Standard `0.2, 0, 0, 1`; Enter `0.16, 1, 0.3, 1`; Exit `0.4, 0, 1, 1`; Emphasized `0.22, 1, 0.36, 1`. No bounce, no overshoot: money must feel stable.

Press feedback: the visual layer scales to 0.985 (button), 0.96 (icon button), 0.965 (Add); the touch target does not change; a disabled control does not
move. Android: `LumenButton` (every button), `IconAction`, `AddButton` share one interaction source with their clickable and use `lumenPressFeedback`.
Web: `.lumen-action`, `.lumen-icon-action`, `.lumen-fab` (and the existing `.icon-btn`, `.add-pill`, `.month-pill`, `.insight`). A selected `Choice` fades its
color in 160ms.

Reduced motion: on the web `prefers-reduced-motion` removes the transitions and the press scale. On Android Compose follows the system animation scale (with
Remove animations on, every animation finishes at once); the code never multiplies durations itself. Tab, Content, Screen, Insert, Amount, Sheet and Progress
tokens are defined now and first used by the financial animations patch.

## Financial change animations
Only something the person just did moves money: saving or deleting an entry, saving the budget, recording a payment. A presentation-only signal that lives for
1.5 seconds (`FinancialFeedback` in `Feedback.kt`, `src/lib/feedback.ts`) carries it; it is never stored or backed up, so a restart, a restore, a period or
currency switch never animates.

- New row: fades in and rises 7 to 8dp in 240ms.
- Amount: the final text is shown at once with a short fade and rise (220ms). No counting up, no intermediate figures.
- Ring: moves from its previous share to the new one in 360ms, no overshoot; an empty ring draws nothing.
- Saving never waits for any of this. Reduced motion shows the end state.

## Home
Read in two seconds: period and currency at the top, then one figure, then the two numbers behind it, then what happened.

- Budget mode, main currency, with a budget: the ring holds "left to spend" and the percent of the budget used; Budget and Spent sit below. The third
  "Available" figure is gone: it was the ring's own number again. Over budget: full ring in danger color, the words "Over budget", the excess as the figure
  and the real percentage (above 100).
- No budget: no empty ring. What was spent and a card that sets the budget.
- Accounting: the balance first and large, income and expenses under it.
- The ring is 216 to 268dp by screen width (web: up to 268px), 16dp stroke, starts at 12 o'clock, no dots and no glow; the figure shrinks to stay inside.

## Floating bottom bar
The bar is its own layer above the content, on frosted glass, with nothing painted behind it: content scrolls under it. Tint: `surface` at 64%, blur
24, hairline edge, 28 radius, 12 from the sides. It is solid where blur is missing (Android 11 and older, old browsers) or the person asks for less
transparency. Every scrolling screen ends with enough room to lift its last row above the bar (`Dimens.barSpace`, `--navbar-space`). With the keyboard
open, Android content ends above the bar. Android: `Glass.kt` (`backdropSource`, `frostedGlass`); web: `.navbar`.

## Category colors (Android)
A category's color is picked from twelve swatches when it is created or edited, built-in ones included; the web has fixed categories and no editor.
The chosen swatch is larger and ringed and has a spoken name. The list shows each color as a dot; names are written in ink, so a light color never
makes text unreadable. No storage change: the color was already saved and backed up.

## Changes in 0015 (design foundation)
- The palette became a set of semantic tokens (surface, raised, interactive, selected, divider, controlOutline, track, disabled, savings) with new values; the
  alpha-over-ink surfaces are gone from Android, and the web carries the same values (tested). `Palette.raised` is now a field, not ink at 10%.
- `SavingsColor` is replaced by the theme-aware `savings`: the old orange `#FF8A3D` was 2.0:1 on Cloud Dancer.
- The Light ring and Add button gradient now starts at `#0E8AAE` (the old `#1BA3CC` gave the "+" 2.7:1).
- Android inputs have a real outline (`controlOutline`), not ink at 20%.
- Amounts: tabular numerals (`HeroAmount`, `FinancialAmountStyle`; `.lumen-money`). Web gets a visible keyboard focus ring.
