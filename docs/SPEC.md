# SPEC: screens and behaviour

Reference screenshots are in `docs/references/`. They show a dark-theme app with a yellow accent.
Reproduce the layout and behaviour, not the branding. Items marked "skip" are in the screenshot
but out of scope for v1.

| Screenshot | Section |
|---|---|
| `add-entry.jpg` | 1. Entry screen |
| `home.jpg` | 2. Home tab |
| `charts.jpg` | 3. Chart tab |

## 0. Shell
- Bottom bar: Home | Chart | + | Balance | Settings.
- The "+" sits in the centre, larger than the others, as a raised accent circle overlapping the
  bar. It opens the Entry screen (full-screen route) and is never shown as selected.
- Active tab: accent colour icon and label. Inactive: muted.
- Scrolling content needs bottom padding so the raised "+" never hides the last row.

## 1. Entry screen (opened by "+", also used for editing)
Top to bottom:
1. **Top bar:** "Cancel" on the left, title "Add" (or "Edit") centred. Skip the currency-swap icon.
2. **Type switch:** segmented control `Expense | Income`. Selected segment is filled white with dark
   text. Skip the "Transfer" segment. Switching type swaps the category grid and clears the selection.
3. **Category grid:** 4 columns, scrolls if needed. Each cell is a 56dp circle with an outline icon
   and a label below (max 2 lines). Unselected: dark grey circle, light icon. Selected: accent-filled
   circle, dark icon.
4. **Amount display:** large, right-aligned. Shows the typed expression (e.g. `12.5+3`). Default `0`.
   Skip the small wallet/account icon on its left.
5. **Note field:** one line, placeholder "Enter a note...". Skip the camera icon.
6. **Keypad (4 x 4):**
   ```
   7   8   9   [Date]
   4   5   6    +
   1   2   3    -
   .   0   ⌫    ✓
   ```
   - The Date button shows a calendar icon and "Today". After picking another date it shows that
     date (e.g. "Dec 27"). It opens the Material 3 date picker. Future dates are blocked.
   - Only `+` and `-` operators in v1.

**Rules**
- ✓ is disabled until a category is selected and the amount is greater than 0.
- If the expression contains an operator, the first ✓ evaluates it and shows the result.
  The second ✓ saves. A result of 0 or less cannot be saved (show a short error, do not save).
- Invalid key presses are ignored silently: a second `.` in a number, an operator at the start,
  two operators in a row (the new one replaces the old), a third decimal digit, more than 9
  integer digits.
- ⌫ deletes the last character. Long-press clears everything.
- On save: close the screen and return to the previous tab. The entry appears in Home and in all
  totals immediately (everything is driven by Flows).
- Edit mode: opened by tapping an entry in Home. Prefilled with its type, category, amount, date
  and note. Title "Edit". A delete action in the top bar asks for confirmation, then shows an
  Undo snackbar.

## 2. Home tab
1. **Top bar:** app name. Skip the menu, mascot and calendar icons.
2. **Summary header:**
   - Left: month selector shown as a small year above a larger month and a dropdown arrow
     (e.g. `2026` / `Dec v`). Tapping opens a picker to choose any month and year, so old months
     are reachable.
   - Then three columns: **Expenses**, **Income**, **Balance**. Balance = income - expenses and
     can be negative (shown with a minus). All three cover the whole selected month.
3. **List:** `LazyColumn`, grouped by date, newest date first. Within a day, newest created first.
   - **Day header:** left "Dec 29  Tuesday" in muted text. Right "Expenses: 15" and/or "Income: 186".
     Only show the sums that are not zero.
   - **Entry row:** coloured circle with the category icon on the left. Title is the note if one
     exists, otherwise the category name. Right-aligned signed amount: expenses with a leading
     minus (`-15`), income without (`150`). Thin divider between rows, inset past the icon.
   - Tapping a row opens the Entry screen in edit mode.
4. **Empty state:** "No entries this month" with a hint to tap +.

## 3. Chart tab
1. **Type switch:** segmented `Expenses | Income` at the top.
2. **Period filter** (required by the product, a small addition to the screenshot):
   a `Day | Month | Year` chip row, default Month.
   - Month: horizontally scrollable strip ("Jan 2026", "Feb 2026", ...). Selected is highlighted.
     It auto-scrolls to the current month. It runs from the earliest transaction's month to now.
   - Year: the same strip with years.
   - Day: previous arrow, date label, next arrow. Tapping the label opens the date picker.
3. **Donut chart** (a pie with a hole, drawn with `Canvas`), on the left:
   - Total in the centre, using `formatAmount`.
   - Slices use category colours with thin gaps. Start at 12 o'clock, go clockwise, largest first.
   - A single category fills the whole ring.
   - On the right is a legend: the top 4 categories plus "Other" (sum of the rest). Each line has
     a ring-shaped colour dot, the name, and the share with 2 decimals (e.g. `60.29%`).
   - Skip the pager dots (extra chart pages) in v1.
4. **Ranked list** below, one row per category, largest first: icon circle, name, amount on the
   right. Under the name, a horizontal bar in the category colour whose width is the share of the
   total, with the percentage next to it.
5. **Empty state:** an empty grey ring and the text "No data for this period".

## 4. Balance tab (no screenshot yet, layout will be refined when I send one)
1. **Total balance:** large number at the top. It is all-time income minus all-time expenses.
2. **Month history:** one row per month with data, newest first. Each row shows income, expenses and
   net for that month, plus the running total balance at the end of that month. Tapping a row
   opens Home on that month.
3. **Gain goals** section:
   - Each goal shows its name, a progress bar (saved / target, percent) and an "Add" button.
   - "New goal" asks for a name and a target amount.
   - "Add" opens a contribution dialog: amount (reuse the keypad component), date (default today),
     optional note, and an "Also record as income" switch (off by default; when on, also pick an
     income category and create the income entry).
   - A goal shows "Reached" when saved >= target. Tapping a goal lists its contributions with
     edit and delete.

## 5. Settings tab
Stub only for now: a screen titled "Settings" with rows for Currency, Theme (System / Light / Dark)
and About. Do not build more. We will design Settings together later.

## 6. Preset categories
Seeded once. Each has an outline icon and a colour from a fixed palette of distinct colours.
- **Expense:** Food, Gas, Transport, Shopping, Phone, Bills, Entertainment, Education, Health,
  Beauty, Sports, Social, Tools, Other
- **Income:** Part-time, Allowance, Salary, Other

## 7. Visual style
- Near-black background, slightly lighter surfaces, one yellow accent (selected category, raised +,
  active tab, primary buttons). Outline icons. Large numbers for totals.
- Category colours must be clearly different from each other so chart slices are distinguishable.

## 8. Decisions already made (tell me if any are wrong)
- The entry screen is a single screen with the grid and keypad together, as in the reference.
- Home row title is the note if present, otherwise the category name.
- A goal contribution does not create income unless the switch is on.
- Future dates are blocked in v1.
- Goals live in the Balance tab because the bar has no Goals slot.
