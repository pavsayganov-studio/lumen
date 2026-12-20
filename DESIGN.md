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
| Token | Dark | Light | Use |
|---|---|---|---|
| bg | `#070B12` | `#F0EEE9` | screen background, bar, dialogs |
| ink / fg | `#F5F7FB` | `#151A24` | primary text |
| muted | `#9AA6BD` | `#566074` | secondary text, inactive icons |
| accent / cyan | `#3AD7FF` | `#08779E` | actions, selection, progress |
| accentFrom → accentTo | `#7AF0FF → #1AA4FF` | `#1BA3CC → #08779E` | gradient of the ring, progress bars, Add button |
| onAccent | `#041018` | `#F0EEE9` | text and icons on accent |
| good | `#3DDC97` | `#0E8A5C` | paid, positive |
| danger | `#FF5D73` | `#CF2F49` | due, delete |

Categories (same in both themes): Housing `#2EE6C7`, Savings `#FF8A3D`, Transportation `#4C8DFF`, Food & Drink `#E15CF0`,
Shopping `#8B7CFF`, Entertainment `#F6C445`, Health `#34D399`.

## Type and shape
- Web: Outfit; hero 3.05rem, micro 0.6875rem; card radius 1.35rem. Android: system font; screen titles 28sp, section titles 18–22sp,
  hero amount 36sp, captions 12–13sp.
- Android `Dimens`: screen padding 20dp, card radius 22dp, control radius 16dp, touch target 48dp.
- Cards: ink at 6% over bg, no border. Dividers are avoided; spacing separates. The one exception is the hairline between days in History.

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
