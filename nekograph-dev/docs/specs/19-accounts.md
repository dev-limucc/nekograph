# 19 — Multi-account

Keys/defaults of the settings screen: `00-settings-tree.md` §16. Sources: decompiled `messenger/w60` (= user config), `messenger/p0` (startup), `ui/mu0` (Manage Accounts), `ui/zt0` (account switcher popup), `ui/TelegraphSettingsMultiAccountActivity`.

## A. Model (read first)
- Telegraph does NOT have a fixed 10-slot limit. Account ids come from an ever-increasing counter (`accounts_last_id`; list `accounts` in prefs file `telegraph_accounts`); any number can be logged in. Only a subset is ACTIVE (connected, receiving).
- `multi_account_max_active_count`=10 (picker 0..100) limits active accounts; `multi_account_start_active_count`=10 (0..100) limits how many are activated at launch. "Always active" accounts are outside both counts.
- Official 13.4.6: UserConfig MAX_ACCOUNT_COUNT=4 (3 default), native tgnet Defines.h MAX_ACCOUNT_COUNT=5. Required: at least 10 (PLAN A2; row "10 accounts"). Going beyond fixed slots like Telegraph would need dormant accounts whose controllers/native instance are created on demand — decide before building; recommended first step: 10 fixed slots, all active-capable, with the deactivate feature.

## B. Entry points
- Account switcher popup (drawer/profile, ui/zt0): account cells, Add Account, Hide (in hidden mode), long-press actions (17 §E).
- Manage Accounts screen (ui/mu0): from the settings account block (ui/oq1 ~:418), own-profile screen (ui/UserInfoActivity ~:380), switcher.
- Telegraph Settings → Multi Account (quick link `multi_account`).

## C. Manage Accounts screen
- Title "Manage Accounts"; action bar: search (by display name / user name), info (text MultiAccountManageInfo: round button adds; hold and drag to rearrange); round add button; long-press on add toggles hidden accounts.
- Rows show avatar, display name (custom name if set), state markers (turned off, active). Empty search → "List is empty".
- Drag reorder (vertical), disabled while searching; writes `accountOrder` on the two swapped accounts immediately.
Per-account menu (ui/mu0.C), also reused from the switcher:
1. Set as default account / Disable default account → `userconfing`/`defaultAccount` (-1 = none). Toast "App will start in this account." Default is used at launch only if that account is not hidden.
2. Add to / Remove from always active list → `alwaysActive` in the account's config. Adding an inactive account does not necessarily activate it until switched to; removing when over the max deactivates it.
3. Turn Off / Turn On account (17 §I).
4. Deactivate — enabled only for an active, non-current, not-always-active account.
5. Add shortcut → choose "With Avatar" / "Without Avatar" → pinned launcher shortcut opening that account (ui/d20 → y.M1).
6. Change display name → dialog; stored `displayName` in account config; empty restores the Telegram name. Local only. Length limit: UNKNOWN.
7. Account theme → "Default theme" / "Select theme" (theme screen titled "Account theme"); stored as `theme` in that account's `telegraph_user` prefs; applied on switching. Choosing a theme while the active account has its own shows "You have already selected a theme for your active account." (Cells/zb, ThemeActivity, fz1, nx1).
8. Hide / Unhide (only with Hidden Accounts, 17 §E).
Log out stays the official flow; after logging out the current account, the most recently used remaining account becomes current (w60.B).

## D. Activation rules
- Launch (messenger/p0 ~:430): all always-active accounts, then up to min(start count, max count) others are activated. Which others come first (ordering of that list): UNKNOWN; use most recently selected.
- Switching to an inactive account, or adding one, activates it; if non-pinned active count ≥ max, the least recently selected (`lastSelectTime`) non-current, non-always-active one is deactivated first (w60.n, LaunchActivity ~:1290-1305).
- Deactivate = mark app-paused and destroy its native connection instance (w60.J). Expect no messages or notifications for it until reactivated. Whether an FCM push wakes it: UNKNOWN (test).
- Lowering the max below the current active count → toast "Restart app" (takes effect after restart).
Bugs not to copy
- Max = 0 or start = 0 is allowed: clamp to ≥1.
- Counter `activeCount` is maintained by hand in many places (++/-- in menu, login, logout): derive it from the set instead.
- Silent loss of notifications for deactivated accounts: label them "inactive — no notifications".
- Removing from always-active may kill an account without telling the user.

## E. Display options
- Sort: base order = login time (`loginTime`); if `multi_account_sort_type` (manual, default on) then by `accountOrder` (new accounts get order = id, i.e. last). With manual off, drag changes nothing visible — disable dragging then.
- Numbering: "1 ", "2 " prefix in account lists (ui/zt0 ~:591, Cells/com9).
- Name in title: main page title = custom name, else the profile name, instead of app name (ui/x60 ~:9532). Updates on switch and on rename.
- Hidden accounts are filtered from every account list (switcher, manage, settings block, user info) depending on reveal mode.

## F. Pause one account's notifications (AlfaGram item; no Telegraph equivalent except Turn Off / Deactivate)
- Per-account menu "Pause notifications" (1 hour / 8 hours / until I resume). The account stays connected and messages sync; only local notifications, sounds, toasts and badge contribution are suppressed. Stored per account with expiry; survives restart; visible marker on the account row.
- AlfaGram's exact options: UNKNOWN (above is our design).

## G. Acceptance tests (test accounts A, B, C; more via test DC)
1. Add 10 accounts; all log in and receive; the 11th is refused or deactivates the oldest, per chosen model.
2. Set B default, restart → starts in B; disable → starts in last used.
3. Max active=2 with A,B,C: switching to C deactivates the least recently used; message to it produces nothing; switching back syncs it.
4. A always active: never deactivated by rule 3, Deactivate greyed out.
5. Rename B: shown in switcher, manage list, title (option on), search; clear → original.
6. Drag order, restart → order kept; manual sort off → login order.
7. Numbering on → prefixes follow the displayed order.
8. Theme for B, switch A↔B → theme changes each way; Default theme reverts.
9. Shortcuts with/without avatar open the right account from a cold start and from background; if that account is hidden → passcode; if logged out → message, no crash.
10. Pause B notifications: message arrives in B's list but no notification; resume → notifies.
11. Log out current account → another opens; log out last → login screen.
