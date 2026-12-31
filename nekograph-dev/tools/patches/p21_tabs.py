"""F05: tabs of the chat list: local tabs beside the folders, icons, own counters, hold menu, start tab."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); G = 'TMessagesProj/src/main/java/org/telegram/'; H = 'org.nekograph.Hook.'
M = G + 'messenger/MessagesController.java'; F = G + 'ui/Components/FilterTabsView.java'; D = G + 'ui/DialogsActivity.java'; C = G + 'ui/FilterCreateActivity.java'; S = G + 'ui/FiltersSetupActivity.java'
# the list of tabs: everything that talks to the server keeps using the field dialogFilters
x.sub(M, '            return frozenDialogFilters;\n        }\n        return dialogFilters;\n', '            return frozenDialogFilters;\n        }\n        return ' + H + 'tabs(currentAccount, dialogFilters); // NEKO:T1\n')
x.sub(M, '        frozenDialogFilters = new ArrayList<>(dialogFilters);\n', '        frozenDialogFilters = new ArrayList<>(getDialogFilters()); // NEKO:T2\n')
x.after(M, '    private void maybeSaveFilterCache(DialogFilter filter, ArrayList<TLGen_Dialog> dialogs) {\n', '        if (filter != null && dialogs != null) ' + H + 'sortTab(currentAccount, filter, dialogs); // NEKO:T3\n')
x.sub(M, '            Collections.sort(allDialogs, dialogComparator);\n        } catch (Exception e) {}\n        isLeftPromoChannel = true;\n', '            Collections.sort(allDialogs, dialogComparator);\n            ' + H + 'sortTab(currentAccount, null, allDialogs); // NEKO:T4\n        } catch (Exception e) {}\n        isLeftPromoChannel = true;\n')
# the bar
x.sub(F, '    private static final float TAB_PADDING_WIDTH = 24;\n', '    private float TAB_PADDING_WIDTH = 24; // NEKO:T5\n')
x.after(F, '    public void removeTabs() {\n', '        TAB_PADDING_WIDTH = ' + H + 'tabMargin(this); // NEKO:T5b\n')
x.sub(F, '        return positionToId.get(currentPosition + (forward ? 1 : -1), -1);\n', '        return positionToId.get(' + H + 'nextTab(this, currentPosition + (forward ? 1 : -1), tabs.size()), -1); // NEKO:T6\n')
x.sub(F, '        if (!isEditing && orderChanged) {\n            MessagesStorage.getInstance(UserConfig.selectedAccount).saveDialogFiltersOrder();\n', '        if (!isEditing && orderChanged) {\n            ' + H + 'tabsReordered(this, UserConfig.selectedAccount); // NEKO:T7\n            MessagesStorage.getInstance(UserConfig.selectedAccount).saveDialogFiltersOrder();\n')
x.sub(F, '            ArrayList<MessagesController.DialogFilter> filters = MessagesController.getInstance(UserConfig.selectedAccount).getDialogFilters();\n            for (int a = 0, N = filters.size(); a < N; a++) {', '            ArrayList<MessagesController.DialogFilter> filters = MessagesController.getInstance(UserConfig.selectedAccount).dialogFilters; // NEKO:T7b\n            for (int a = 0, N = filters.size(); a < N; a++) {')
# folder pages
x.sub(C, '        if (fragment == null || fragment.getParentActivity() == null) {\n            return;\n        }\n        AlertDialog progressDialog;\n', '        if (fragment == null || fragment.getParentActivity() == null) {\n            return;\n        }\n        if (' + H + 'savedLocally(fragment, filter, onFinish)) return; // NEKO:T8\n        AlertDialog progressDialog;\n')
x.sub(C, 'filters = fragment.getMessagesController().getDialogFilters();\n', 'filters = fragment.getMessagesController().dialogFilters; // NEKO:T8b\n')
x.sub(S, 'ilters = getMessagesController().getDialogFilters();\n', 'ilters = getMessagesController().dialogFilters; // NEKO:T9\n', 3)
x.sub(S, 'final int count = getMessagesController().getDialogFilters().size();\n', 'final int count = getMessagesController().dialogFilters.size(); // NEKO:T9b\n')
x.sub(S, 'filter.order = getMessagesController().getDialogFilters().size();\n', 'filter.order = getMessagesController().dialogFilters.size(); // NEKO:T9c\n')
# the chat list
x.sub(D, 'filterTabsView.addTab(a, 0, LocaleController.getString(R.string.FilterAllChats), null, false, true, filters.get(a).locked);\n', 'filterTabsView.addTab(a, 0, ' + H + 'tabTitle(filterTabsView, a, filters.get(a), LocaleController.getString(R.string.FilterAllChats)), false, true, filters.get(a).locked); // NEKO:T10\n')
x.sub(D, 'filterTabsView.addTab(a, filter.localId, filter.name, filter.entities, filter.title_noanimate, false, filters.get(a).locked);\n', 'filterTabsView.addTab(a, filter.localId, ' + H + 'tabTitle(filterTabsView, a, filter, filterTabsView.text(filter.name, filter.entities)), filter.title_noanimate, false, filters.get(a).locked); // NEKO:T10b\n')
x.sub(D, '                boolean updateCurrentTab = filterTabsView.isEmpty();\n', '                boolean updateCurrentTab = filterTabsView.isEmpty(); final boolean nekoFirst = updateCurrentTab; // NEKO:T11\n')
x.after(D, '                filterTabsView.finishAddingTabs(animatedUpdateItems);\n', '                final int nekoStart = nekoFirst && initialDialogsType == DIALOGS_TYPE_DEFAULT ? ' + H + 'startTab(currentAccount, filters) : -1; // NEKO:T11b\n                if (nekoStart >= 0 && filterTabsView.selectTabWithStableId(filterTabsView.getStableId(nekoStart))) viewPages[0].selectedType = nekoStart;\n')
x.sub(D, '                    if (tabId == filterTabsView.getDefaultTabId()) {\n                        return getMessagesStorage().getMainUnreadCount();\n', '                    if (filterTabsView != null) return ' + H + 'tabCounter(filterTabsView, currentAccount, tabId); // NEKO:T12\n                    if (tabId == filterTabsView.getDefaultTabId()) {\n                        return getMessagesStorage().getMainUnreadCount();\n')
x.before(D, '                    final MessagesController.DialogFilter dialogFilter;\n                    if (tabView.getId() == filterTabsView.getDefaultTabId()) {\n', '''                    if (tabView != null) { // NEKO:T13
                        filterOptions = ''' + H + '''tabMenu(DialogsActivity.this, tabView, tabView.getId(), () -> { filterTabsView.setIsEditing(true); showDoneItem(true); }, this::showDeleteAlert, DialogsActivity.this::markDialogsAsRead);
                        return filterOptions != null;
                    }

''')
x.sub(D, '    public void onPause() {\n        super.onPause();\n        endListViews();\n', '    public void onPause() {\n        super.onPause();\n        if (filterTabsView != null && initialDialogsType == DIALOGS_TYPE_DEFAULT) ' + H + 'tabLeft(currentAccount, filterTabsView.getCurrentTabId()); // NEKO:T14\n        endListViews();\n')
x.sub(D, 'filterTabsView.getVisibility() != View.VISIBLE || filterTabsView.currentTabIsDefault();\n            if (!cantRemoveFromFolder) {', 'filterTabsView.getVisibility() != View.VISIBLE || filterTabsView.currentTabIsDefault() || ' + H + 'isLocalTab(currentAccount, viewPages[0].selectedType); // NEKO:T15\n            if (!cantRemoveFromFolder) {')
x.sub(D, 'getFilterTabsVisibilityFactor(false) > 0.5f && filterTabsView.currentTabIsDefault() && !FiltersListBottomSheet.getCanAddDialogFilters(this, selectedDialogs).isEmpty()) {\n', 'getFilterTabsVisibilityFactor(false) > 0.5f && (filterTabsView.currentTabIsDefault() || ' + H + 'isLocalTab(currentAccount, viewPages[0].selectedType)) && !FiltersListBottomSheet.getCanAddDialogFilters(this, selectedDialogs).isEmpty()) { // NEKO:T15b\n')
x.before(D, '        final boolean isFirstTab = filterTabsView == null || filterTabsView.getTabsCount() < 2 ||', '        if (' + H + 'tabsInfinite(filterTabsView) && SharedConfig.getChatSwipeAction(currentAccount) == SwipeGestureSettingsView.SWIPE_GESTURE_FOLDERS) return false; // NEKO:T16\n')
F18 = 'TMessagesProj/src/main/java/org/telegram/ui/Components/FilterTabsView.java'
x.after(F18, '            title = MessageObject.replaceAnimatedEmoji(title, newEntities, textPaint.getFontMetricsInt());\n            this.noanimate = noanimate;\n', '            if (isDefault) title = org.nekograph.Hook.firstTab(FilterTabsView.this, id, title); // NEKO:T18\n')
x.finish()
