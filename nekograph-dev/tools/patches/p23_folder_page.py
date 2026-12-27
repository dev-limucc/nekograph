"""F05: the page of the folders lists the local tabs too, with hide and show."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); S = 'TMessagesProj/src/main/java/org/telegram/ui/FiltersSetupActivity.java'; H = 'org.nekograph.Hook.'
x.sub(S, '            for (int i = 0; i < dialogFilters.size(); ++i) {\n                items.add(ItemInner.asFilter(dialogFilters.get(i)));\n', '            for (MessagesController.DialogFilter tab : ' + H + 'allTabs(currentAccount)) items.add(ItemInner.asFilter(tab)); // NEKO:T17\n            for (int i = 0; i < dialogFilters.size(); ++i) {\n')
x.sub(S, '''            int temp = from.filter.order;
            from.filter.order = to.filter.order;
            to.filter.order = temp;
            ArrayList<MessagesController.DialogFilter> filters = getMessagesController().dialogFilters;
            try {
                filters.set(fromPosition - filtersStartPosition, to.filter);
                filters.set(toPosition - filtersStartPosition, from.filter);
            } catch (Exception ignore) {}
''', '            ' + H + 'swapTabs(currentAccount, from.filter, to.filter); // NEKO:T17b\n')
x.sub(S, '''            filters.add(0, filters.remove(index));
            for (int i = 0; i <= index; ++i) {
                filters.get(i).order = i;
            }
''', '            ' + H + 'mainTabFirst(currentAccount); // NEKO:T17c\n')
x.sub(S, '                if (filter == null || filter.isDefault()) {\n                    return;\n', '                if (filter == null || filter.isDefault() || filter instanceof org.nekograph.feature.tabs.LocalTab) { // NEKO:T17d\n                    return;\n')
x.after(S, '                        ItemOptions options = ItemOptions.makeOptions(FiltersSetupActivity.this, cell);\n', '''                        if (''' + H + '''folderOptions(options, currentAccount, filter, () -> updateRows(false))) { // NEKO:T17e
                            options.setScrimViewBackground(listView.getClipBackground(cell)).show();
                            return;
                        }
''')
x.sub(S, '            valueTextView.setText(info);\n            needDivider', '            valueTextView.setText(' + H + 'folderInfo(currentAccount, filter, info)); // NEKO:T17f\n            needDivider')
x.finish()
