# Mess Manager Android App — মেস ম্যানেজার | Meal, Bazaar & Mess Expense Management

**Mess Manager (মেস ম্যানেজার)** is a free, native Android app for managing a shared mess / hostel / bachelor flat in Bangladesh and West Bengal: daily meal entry, bulk meal input, bazaar (grocery) expenses, fixed costs, member deposits, electricity bill splitting, monthly meal-rate calculation, member-wise balance (due / refund), and printable PDF monthly reports with correct Bengali text.

**Keywords:** mess manager app, মেস ম্যানেজার, meal management, mess meal calculator, bazaar hisab, বাজার হিসাব, meal rate calculator, hostel mess management, bachelor mess, shared flat expense tracker, deposit management, electricity bill split, monthly mess report PDF, Bengali mess app, Android Java app.

## Features
- Dashboard with monthly summary, total due, meal rate, charts and member balances
- Daily meal entry (সকাল / দুপুর / রাত) and bulk meal entry with direct meal-count input
- Bazaar expense entries with receipts, fixed costs and per-member extra bills
- Member deposits, balance calculation — who pays extra, who gets a refund
- Electricity bill: meter readings, unit rate, equal or device-based splitting
- Monthly report table with PDF preview, download, share and print (Developer Redoan credit)
- Notices, history of closed months, JSON backup / restore, password lock
- 8 themes, 8 PDF templates, dark mode, fully offline — data stays on the device

**Package:** `com.redoan.messmanager` · **Version:** 24.0 · **Developer:** Redoan

---

মেস ম্যানেজার — Android App v24.0 (Final)

Native Android app (Java, no WebView), package `com.redoan.messmanager`, versionCode 24.
Signed with the same key as v14/v15 — update-installs over them, existing data is kept
(same SharedPreferences store, v16 only adds defaults).

## v16 changelog
- **New professional launcher icon**: deep-green gradient, house roof over a serving
  cloche with gold accent; adaptive + round + monochrome (themed) icons, all densities.
  Splash screen matches, with fade/scale animation and double-launch guard; welcome
  popup on first launch.
- **Bulk meal input rebuilt**: date picker, per-member সকাল/দুপুর/রাত segmented
  না/হ্যাঁ/ডাবল chips that visibly change on tap (with haptics), সব হ্যাঁ/না/ডাবল helpers,
  member search, direct meal-count entry per member, live totals preview, save
  confirmation summary, entries list with edit (loads toggles + direct values) and
  delete with Undo.
- **All web v14 features**: Dashboard (stats, due banner, expense donut, daily trend,
  balance cards, notices, recent activity), Meals (date chips, toggles, all-dates
  summary, meal report PDF/PNG/share, লাইভ মিল লিংক modal with copy + preview,
  `meal.html?m=&y=` pattern), Bulk, Bazaar (receipt MKT-xxxxxx), Fixed (6 types +
  extra bill), Deposits (progress bars), Report (table+totals, native PDF with
  Developer Redoan, CSV, PNG, WhatsApp share, close month, next-month notice),
  History (view/share/restore-open/delete), Notice (5 types), Export (stats,
  prepared-by, PDF/CSV/PNG/print, quick-clear), Electricity (readings, unit rate,
  equal + device-based split), Settings (mess info, members, password gate +
  remember 3 days + logout, JSON backup/restore via SAF with dated filename,
  delete month, full reset, activity log, dark toggle).
- **Dashboard highlights**: most meals, most deposit, average meals/bill per member,
  top spender, vs-last-month expense banner, member meal comparison chart,
  meal-rate trend (6 months). Charts include direct-entry totals.
- **New advanced features**: budget tracker with progress + over-budget warning,
  shopping/bazaar checklist, quick-add FAB menu, member search + profile dialog +
  due-reminder share, bazaar search, undo delete, header live clock/date/weekday,
  section animations, ripple feedback, about screen.
- **Themes/fonts**: 8 themes (Forest Green, Forest Green Dark, Midnight Blue,
  Sunset Violet, Charcoal Dark, Sakura Light, Ocean Breeze, Amber Gold), 8 PDF
  templates (ক্লাসিক সাদা-সবুজ, মডার্ন ডার্ক, মিনিমাল, এলিগেন্ট কালো-গোল্ড, রয়্যাল গোল্ড,
  স্কাই নীল, রেট্রো ভিন্টেজ, ইকো সবুজ), font size + native font style choices
  (Bengali shaping stays correct), meal-times setting, year selector 2024–2028.
- Seed (fresh install only): Dec 2026 — 12 members, 526.5 meals, bazaar ৳41,660,
  fixed ৳23,250, extra ৳167 × তুষার/রবিউল/মশিউর, deposits ৳44,825.

## Build
Gradle project included (AGP 9.1.1). The delivered APK was built with direct Android
tools (aapt2 → javac → d8 → zipalign → apksigner) because the Gradle daemon crashes
on this VM; same source and signing key.

Developer Redoan

## v18.0 changelog (critical fix pass)
- Fixed daily meal toggles losing state on re-render (state now loaded once per date, chips update in place).
- Fixed bulk date staying on old month; bulk syncs to selected month, chip tap clears direct field visually.
- Fixed member-add button taking full row width (name input was squeezed out).
- Cards no longer clickable/foreground-ripple intercepting child taps.
- Deposit save toast names member/amount/month; month selector resets meal/bulk state.
- PDF report preview screen first (exact page rendering), then Download / Share / Print.
- Fresh install defaults to current month; existing data/preferences preserved on update.
- Data-layer JVM tests pass: seed 527.5 meals, rate 78.98, due 65411, member add/remove, daily/bulk/direct meal, deposit add/delete, bazaar/fixed/extra.

## v19.0 changelog (bug/design fix only — no function changes)
- Fixed bottom sheets (plus/FAB menu, month picker, calendar, all pickers,
  confirm/receipt/profile/activity/welcome) being cut off at the bottom:
  sheet content now scrolls inside an area capped at ~85% of screen height,
  bottom padding includes the navigation/gesture-bar inset, and the slide-up
  animation starts from the sheet's real measured height and always ends at 0.
- Month-picker chips slightly shorter so the full 12-month grid fits.
- Footer/about version text corrected to v19.0.
- Data-layer JVM tests re-run, all pass (seed 527.5 meals, rate 78.98,
  due 65411, member add/remove, daily/bulk/direct meal, deposit add/delete,
  bazaar/fixed/extra, JSON round-trip). No emulator on this VM, so sheet
  appearance still needs an on-device look.

## v20.0 changelog (FAB overlap + sheet close + fully dynamic)
- **Plus/FAB no longer goes under the three-dot tab**: FAB position is now
  computed from the real bottom-nav height + system navigation/gesture-bar
  inset (recomputed on inset/layout changes), elevation/translationZ raised,
  bringToFront, and content has 112dp bottom padding so nothing hides under it.
  FAB also hides on the password-lock screen.
- **Every bottom sheet can be closed**: always-visible ✕ button (48dp) at the
  top-right of every sheet (plus menu, month picker, calendar, all pickers,
  confirm/receipt/profile/activity/welcome), dim-area tap closes, back press
  closes, and dragging the sheet's top bar down dismisses it (springs back if
  dragged only a little).
- **Fully dynamic**: in-place refresh after add/edit/delete keeps scroll
  position and no longer replays the section animation; live previews while
  typing — bazaar (new month total), deposits (member + month total), fixed
  (total + per-person), extra (member total), electricity (units, per-unit,
  per-person), next-month notice text generates live. Bazaar/deposit forms
  gained calendar date-picker buttons; saving an entry dated in another month
  jumps to that month so the entry shows immediately instead of disappearing.
  Bazaar search also matches date/receipt/amount. Settings info/design/PDF
  template saves refresh instantly. Bulk chip taps update in place (no full
  list rebuild/scroll jump) and clear the direct-count field live.
- **Bug fixes**: adding a member no longer risks a crash/stale state in Meals
  or Bulk (meal/bulk state synced with the member list on every render and on
  add/remove); month switch also clears stale PDF-preview month; About/footer
  version text corrected to v20.0.
- Data-layer JVM tests re-run, all 17 pass (seed 527.5 meals, rate 78.98,
  due 65411, member add/remove, daily/bulk/direct meal, deposit add/delete,
  bazaar 41660, fixed 23250, extra 501, JSON round-trip, persistence,
  delete-month keeps members). Signature verified, same cert as v19,
  update-installs over v19 with data preserved. No emulator on this VM, so
  FAB/sheet behaviour still needs an on-device look.

## v21.0 changelog (December meal correction)
- December 2026 মশিউর meals corrected 50 → 49 (Redoan's correction).
  Fresh-install seed now has মশিউর 49, December total 526.5 meals,
  meal rate ৳79.13 (41,660 / 526.5); total due unchanged ৳65,411.
- Existing installs: one-time migration — if December 2026 মশিউর direct
  meal total is exactly 50 it becomes 49 once, guarded by a settings flag
  (`migratedMashiurDec2026Meals49`) so it never re-applies if the value is
  later edited back. Other months/members/data untouched.
- Footer/About version text corrected to v21.0.
- Data-layer JVM tests re-run, all 28 pass (seed 526.5 meals, rate 79.13,
  due 65411, member add/remove, daily/bulk/direct meal, deposit add/delete,
  bazaar 41660, fixed 23250, extra 501, JSON round-trip, migration
  50→49 once + idempotent + other data untouched, delete-month keeps
  members). Signature verified, same cert as v20, update-installs over v20
  with data preserved. No emulator on this VM, so on-device look still
  needs Redoan's check.

## v22.0 changelog (December deposits)
- December 2026 deposits (টাকা জমা) added as dictated by Redoan:
  তুষার 4000, রবিউল 5000, মশিউর 3500, ফয়সাল 3000, নাজমুল 4000,
  মুয়াজ 3665, মেহেদী 3500, আমান 4100, রেদোয়ান 3500, দিদার 3500,
  জাহিদ 3500, আলিম 3500 — total ৳44,765, dated 2026-12-01, note জমা.
- Fresh-install seed includes these deposits. Existing installs: one-time
  migration (`migratedDec2026Deposits`) adds them only if December 2026 has
  no deposits yet; if deposits already exist it skips, so no duplicates.
  Other data untouched.
- December check: total meals 526.5, meal rate ৳79.13, total due ৳65,411,
  deposits ৳44,765, remaining due ৳20,646.
- Footer/About version text corrected to v22.0.

## v23.0 changelog (December deposit correction)
- December 2026 দিদার deposit corrected 3500 → 3560 (Redoan's correction).
  Total deposits ৳44,825, remaining due ৳20,586 (65,411 − 44,825).
- Fresh-install seed has দিদার 3560. Existing installs: one-time migration
  (`migratedDidarDec2026Deposit3560`) updates the v22-migrated দিদার entry
  (2026-12-01, note জমা, exactly 3500) to 3560 once; installs without
  December deposits receive the full corrected set (দিদার 3560) from the
  v22 migration logic. No duplicates, other data untouched.
- Footer/About version text corrected to v23.0.

## v24.0 changelog (back-button navigation fix)
- **Major bug fixed: Back no longer exits the app from any page.** Proper
  back stack now: open sheet/dialog -> Back closes only the sheet; active
  search (dashboard member / bazaar / bulk) -> Back clears the search;
  any section -> Back returns to the previous section in navigation
  history, step by step, ultimately the dashboard; dashboard (root) ->
  Back shows an exit-confirm sheet (বের হবেন?) and only exits on confirm.
- Section navigation history is maintained on every `go()` (bottom nav,
  More grid, quick-add FAB, header settings, PDF preview); PDF preview
  "ফিরে যান" now uses the same back stack. Bottom-nav highlight (incl.
  shopping/about/pdf-preview under আরো), header title and FAB visibility
  re-sync on every render/back step. Logout/lock clears history.
- Predictive back enabled (`enableOnBackInvokedCallback`) so gesture back
  on Android 13+ follows the same stack; sheets register in a stack so
  Back always closes only the top sheet.
- recreate() (dark/theme/font change, restore, reset) now preserves the
  current section, back history and search text instead of dropping to
  the dashboard.
- Footer/About version text corrected to v24.0. No other function changes;
  December data unchanged (526.5 meals, মশিউর 49, deposits ৳44,825,
  remaining due ৳20,586; migrations idempotent).

## License
MIT - see LICENSE. Copyright (c) 2027 Redoan Ahammed.
