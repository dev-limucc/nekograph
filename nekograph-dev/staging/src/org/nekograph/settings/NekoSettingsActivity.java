package org.nekograph.settings;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.SpannableString;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import org.nekograph.Hook;
import org.nekograph.core.Restart;
import org.nekograph.core.Section;
import org.nekograph.core.Setting;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.design.Ask;
import org.nekograph.design.Clip;
import org.nekograph.design.ColorChoice;
import org.nekograph.design.RowPage;
import org.nekograph.design.TextPrompt;
import org.nekograph.design.ValueRow;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

/** Every settings page of Nekograph: the root list (no section) or one section, drawn from {@link SettingsRegistry}. */
public class NekoSettingsActivity extends RowPage {

    public static final String LINK = "tg://settings/neko";

    private static final int MENU_SEARCH = 1, MENU_BACKUP = 2, MENU_RESET = 3;
    /** Rows that are no setting have an even number, see {@link #id}. */
    private static final int CLEAR_RECENT = 2;
    private static final int MOST_RECENT = 20;

    /** What was opened from the search, the newest first. */
    private static final Setting recent = Setting.text("settings_recent", 0, "");

    private final Section section;
    private final String highlight;
    private final HashMap<Integer, Setting> rows = new HashMap<>();
    private final HashMap<Integer, Section> links = new HashMap<>();
    private final HashMap<Integer, SettingsRegistry.Hit> hits = new HashMap<>();
    private final HashMap<String, View> views = new HashMap<>();
    private boolean searching;
    private String query = "";

    public NekoSettingsActivity() {
        this(null, null);
    }

    /** Its page. The rows of a card stand on the first page: there its first one lights up. */
    public static void open(BaseFragment from, Section section) {
        if (section.direct) section.groups.get(0).settings[0].open.run(from);
        else from.presentFragment(new NekoSettingsActivity(section, section.inline && !section.isEmpty() ? section.first().key : null));
    }

    /** The page with the row of this setting, or with the one that it waits for; the row lights up. */
    public static void open(BaseFragment from, Setting setting) {
        final Setting row = setting.row() == null ? setting : setting.row();
        final Section section = SettingsRegistry.find(row.key).section;
        if (section.direct) open(from, section);
        else from.presentFragment(new NekoSettingsActivity(section, row.key));
    }

    public static void open(BaseFragment from, SettingsRegistry.Hit hit) {
        if (hit.setting == null) open(from, hit.section);
        else open(from, hit.setting);
    }

    /** The first page while it is searched for these words. */
    public static NekoSettingsActivity search(String words) {
        final NekoSettingsActivity page = new NekoSettingsActivity();
        page.searching = true;
        page.query = words;
        return page;
    }

    public NekoSettingsActivity(Section section, String highlightKey) {
        this.section = section != null && section.inline ? null : section;
        this.highlight = highlightKey;
    }

    public boolean shows(String sectionId) {
        return section != null && section.id.equals(sectionId);
    }

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.NekoSettings);
    }

    @Override
    protected CharSequence subtitle() {
        return section == null ? null : getString(section.title);
    }

    @Override
    protected void onMenu(int id) {
        if (id == MENU_BACKUP) BackupFile.menu(this);
        else if (id == MENU_RESET) askReset();
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        if (section == null) {
            final ActionBarMenuItem search = menu.addItem(MENU_SEARCH, R.drawable.outline_header_search).setIsSearchField(true).setActionBarMenuItemSearchListener(new ActionBarMenuItem.ActionBarMenuItemSearchListener() {
                @Override
                public void onSearchExpand() {
                    searching = true;
                    refresh();
                }

                @Override
                public void onSearchCollapse() {
                    searching = false;
                    query = "";
                    refresh();
                }

                @Override
                public void onTextChanged(EditText field) {
                    query = field.getText().toString();
                    refresh();
                }
            });
            search.setSearchFieldHint(getString(R.string.NekoSettingsSearch));
            final ActionBarMenuItem more = menu.addItem(0, R.drawable.ic_ab_other);
            more.setContentDescription(getString(R.string.AccDescrMoreOptions));
            more.addSubItem(MENU_BACKUP, R.drawable.msg_download, getString(R.string.NekoBackup));
            more.addSubItem(MENU_RESET, R.drawable.msg_reset, getString(R.string.NekoReset));
        } else {
            menu.addItem(MENU_RESET, R.drawable.neko_reset).setContentDescription(getString(R.string.NekoReset));
        }
    }

    @Override
    public View createView(Context context) {
        views.clear();
        super.createView(context);
        if (searching) simpleActionBar.openSearchField(query, false);
        if (highlight != null) {
            AndroidUtilities.runOnUIThread(() -> {
                final int position = listView == null ? -1 : listView.findPositionByItemId(id(highlight));
                if (position >= 0) {
                    listView.layoutManager.scrollToPositionWithOffset(position, dp(60));
                    listView.highlightRow(() -> position);
                }
            }, 350);
        }
        return fragmentView;
    }

    private static int id(String key) {
        return key.hashCode() & 0x7fffffff | 1;
    }

    private void refresh() {
        if (listView != null) listView.adapter.update(true);
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        rows.clear();
        links.clear();
        hits.clear();
        if (searching) {
            fillHits(items);
        } else if (section == null) {
            int header = 0, shown = 0, card = 0;
            for (Section s : SettingsRegistry.sections()) {
                // a header counts for the sections after it, also when its own section is still empty
                if (s.header != 0) header = s.header;
                if (s.isEmpty() || s.parent != null) continue;
                if (header != shown) {
                    if (!items.isEmpty()) items.add(UItem.asShadow(-1 - card++, null));
                    items.add(UItem.asHeader(getString(shown = header)));
                }
                if (s.inline) {
                    for (Section.Group group : s.groups) {
                        for (Setting one : group.settings) if (one.isVisible()) addRow(items, one);
                    }
                    continue;
                }
                addLink(items, s);
            }
            items.add(UItem.asShadow(getString(R.string.NekoSettingsPrivate)));
        } else {
            int index = 0;
            for (Section.Group group : section.groups) {
                Setting last = null;
                for (Setting s : group.settings) {
                    if (!s.isVisible()) continue;
                    if (last == null && group.header != 0) items.add(UItem.asHeader(getString(group.header)));
                    last = s;
                    addRow(items, s);
                }
                // a choice has its value under its name, so what it means goes under the card
                final boolean footer = last != null && !last.slide && (last.control == Setting.Control.PICK || last.control == Setting.Control.FLAGS);
                if (last != null) items.add(UItem.asShadow(-1 - index, under(footer ? last.info : 0, group.note)));
                index++;
            }
            for (Section s : SettingsRegistry.sections()) if (section.id.equals(s.parent) && !s.isEmpty()) addLink(items, s);
        }
    }

    /** Without a word the ones that were opened last. */
    private void fillHits(ArrayList<UItem> items) {
        final boolean last = TextUtils.isEmpty(query.trim());
        final List<SettingsRegistry.Hit> found = last ? recent() : SettingsRegistry.search(query);
        if (last && !found.isEmpty()) items.add(UItem.asHeader(getString(R.string.SettingsRecent)));
        for (SettingsRegistry.Hit hit : found) {
            final int id = id(hit.id());
            hits.put(id, hit);
            items.add(UItem.asButton(id, hit.section.icon, hit.title(), hit.place()));
        }
        if (last && !found.isEmpty()) {
            items.add(UItem.asShadow(-1, null));
            items.add(UItem.asButton(CLEAR_RECENT, R.drawable.msg_clear, getString(R.string.ClearSearchAlertTitle)));
        }
        items.add(UItem.asShadow(found.isEmpty() ? getString(last ? R.string.SettingsNoRecent : R.string.NekoSettingsNothingFound) : null));
    }

    private static List<SettingsRegistry.Hit> recent() {
        final List<SettingsRegistry.Hit> hits = new ArrayList<>();
        for (String key : recent.getText(0).split(",")) {
            final SettingsRegistry.Hit hit = SettingsRegistry.named(key);
            if (hit != null && (hit.setting == null || hit.setting.row() != null)) hits.add(hit);
        }
        return hits;
    }

    /** Puts it in front of the others, or takes it out. */
    private void remember(SettingsRegistry.Hit hit, boolean keep) {
        final List<String> keys = new ArrayList<>(Arrays.asList(recent.getText(0).split(",")));
        keys.removeAll(Arrays.asList("", hit.key()));
        if (keep) keys.add(0, hit.key());
        recent.setText(0, TextUtils.join(",", keys.subList(0, Math.min(keys.size(), MOST_RECENT))));
        refresh();
    }

    private void askClearRecent() {
        Ask.confirm(this, getString(R.string.ClearSearchAlertTitle), getString(R.string.ClearSearchAlert), getString(R.string.ClearButton), true, () -> {
            recent.setText(0, "");
            refresh();
        });
    }

    /** Two texts, 0 for none, with an empty line between them. */
    private static CharSequence under(int first, int second) {
        if (first == 0 || second == 0) return first == second ? null : getString(first == 0 ? second : first);
        return getString(first) + "\n\n" + getString(second);
    }

    private void addLink(ArrayList<UItem> items, Section s) {
        links.put(id(s.id), s);
        items.add(s.power == null ? UItem.asButton(id(s.id), s.icon, getString(s.title))
                : UItem.asButtonCheck(id(s.id), getString(s.title), getString(s.power.info)).setChecked(s.power.on(currentAccount)));
    }

    private void addRow(ArrayList<UItem> items, Setting s) {
        final int id = id(s.key);
        rows.put(id, s);
        final String title = getString(s.title);
        if (s.view != null) {
            // another text needs another view
            final String state = s.control == Setting.Control.TEXT ? s.key + s.getText(currentAccount) : s.key;
            items.add(UItem.asCustom(id, views.computeIfAbsent(state, key -> s.view.apply(this))));
            return;
        }
        if (s.slide) {
            addSlider(items, id, s);
            return;
        }
        switch (s.control) {
            case SWITCH:
                final UItem row = s.info == 0 ? UItem.asCheck(id, title) : UItem.asButtonCheck(id, title, getString(s.info));
                row.object = Hook.WRAP;
                items.add(row.setChecked(s.on(currentAccount)));
                break;
            case PICK:
                final String option = getString(s.options[Math.max(0, Math.min(s.max, s.get(currentAccount)))]);
                items.add(s.aside ? UItem.asButton(id, title, option) : ValueRow.of(id, title, option));
                break;
            case FLAGS:
                items.add(ValueRow.of(id, title, s.get(currentAccount) == 0 ? getString(s.none) : Ask.names(s.get(currentAccount), s.options)));
                break;
            case SLIDER:
                items.add(UItem.asButton(id, title, String.valueOf(s.get(currentAccount))));
                break;
            case COLOR:
                items.add(UItem.asButton(id, title, colorName(s.get(currentAccount))));
                break;
            case TEXT:
                items.add(s.info != 0 ? ValueRow.of(id, title, getString(s.info)) : UItem.asButton(id, title, s.shownText(currentAccount)));
                break;
            default:
                items.add(s.info != 0 ? ValueRow.of(id, title, getString(s.info)) : UItem.asButton(id, title));
        }
    }

    private void addSlider(ArrayList<UItem> items, int id, Setting s) {
        final String[] names = new String[s.options.length];
        for (int i = 0; i < names.length; i++) names[i] = getString(s.options[i]);
        final UItem slider = UItem.asSlideView(names, s.get(currentAccount), value -> {
            s.set(currentAccount, value);
            applied(s);
        });
        slider.id = id;
        items.add(slider);
        if (s.info != 0) items.add(UItem.asCustom(id + 1, views.computeIfAbsent(s.key, key -> note(s.info))));
    }

    private View note(int text) {
        final TextView view = new TextView(getContext());
        view.setText(getString(text));
        view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        ThemeBind.textColor(view, Theme.key_windowBackgroundWhiteGrayText, resourceProvider);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(21), dp(4), dp(21), dp(14));
        return view;
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        final Section link = links.get(item.id);
        if (link != null) {
            if (link.power != null && (LocaleController.isRTL ? x < dp(76) : x > view.getWidth() - dp(76))) flip(link.power);
            else open(this, link);
            return;
        }
        final SettingsRegistry.Hit hit = hits.get(item.id);
        if (hit != null) {
            remember(hit, true);
            open(this, hit);
            return;
        }
        if (searching && item.id == CLEAR_RECENT) askClearRecent();
        final Setting s = rows.get(item.id);
        // a row that is drawn by its own view takes its taps itself
        if (s == null || s.view != null) return;
        switch (s.control) {
            case SWITCH:
                flip(s);
                break;
            case PICK:
                if (s.open != null) s.open.run(this);
                else Ask.pick(this, s, () -> applied(s));
                break;
            case FLAGS:
                pickFlags(s);
                break;
            case SLIDER:
                Ask.number(this, s, String::valueOf, () -> applied(s));
                break;
            case COLOR:
                pickColor(s);
                break;
            case TEXT:
                if (s.open == null) editText(s);
                else s.open.run(this);
                break;
            case OPEN:
            case ACTION:
                s.open.run(this);
                break;
        }
    }

    private void flip(Setting s) {
        s.set(currentAccount, s.on(currentAccount) ? 0 : 1);
        applied(s);
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        final Section link = links.get(item.id);
        final SettingsRegistry.Hit hit = hits.get(item.id);
        final Setting s = hit != null ? hit.setting : rows.get(item.id);
        if (link == null && hit == null && s == null) return false;
        final String url = LINK + "/" + (link != null ? link.id : hit != null ? hit.key() : s.key);
        final Runnable copy = () -> Clip.links(this, Collections.singletonList(url));
        final boolean changed = s != null && !s.isDefault(currentAccount) && (hit == null || s.takes(null)), last = hit != null && TextUtils.isEmpty(query.trim());
        if (!changed && !last) {
            copy.run();
            return true;
        }
        final ItemOptions options = ItemOptions.makeOptions(this, view);
        options.add(R.drawable.msg_link, getString(R.string.CopyLink), copy);
        options.addIf(changed, R.drawable.msg_reset, getString(R.string.NekoResetOne), () -> {
            s.reset(currentAccount);
            views.clear();
            applied(s);
        });
        options.addIf(last, R.drawable.msg_delete, getString(R.string.ClearSearchRemove), () -> remember(hit, false));
        options.show();
        return true;
    }

    /** The title too: another alphabet may have been chosen. */
    private void renew() {
        if (simpleActionBar != null) {
            simpleActionBar.setTitle(getTitle());
            simpleActionBar.setSubtitle(subtitle());
        }
        refresh();
    }

    public void applied(Setting s) {
        renew();
        if (s.needsRestart) Restart.offer(this);
    }

    private void pickFlags(Setting s) {
        Ask.tick(this, getString(s.title), Ask.about(s), s.get(currentAccount), s.options, R.string.OK, bits -> {
            s.set(currentAccount, bits);
            applied(s);
        });
    }

    private static final int[] SWATCHES = {
            0xFF3F7CAC, 0xFF3D6DEB, 0xFF6750A4, 0xFF9C4DCC, 0xFFC2417C, 0xFFD0423C,
            0xFFD9772B, 0xFFB48A12, 0xFF6A8F2B, 0xFF2E8B57, 0xFF148F8B, 0xFF6B7280};

    public static CharSequence colorName(int color) {
        final android.graphics.drawable.GradientDrawable circle = new android.graphics.drawable.GradientDrawable();
        circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        circle.setColor(color);
        circle.setStroke(AndroidUtilities.dp(1), Theme.getColor(Theme.key_windowBackgroundWhiteGrayText3));
        circle.setBounds(0, 0, AndroidUtilities.dp(18), AndroidUtilities.dp(18));
        final android.text.SpannableString dot = new android.text.SpannableString("\u25CF");
        dot.setSpan(new android.text.style.ImageSpan(circle), 0, 1, 0);
        return dot;
    }

    private void pickColor(Setting s) {
        ColorChoice.show(this, getString(s.title), SWATCHES, s.get(currentAccount), s.usual(), s.alpha, color -> {
            s.set(currentAccount, color);
            applied(s);
        });
    }

    private void editText(Setting s) {
        TextPrompt.show(this, getString(s.title), s.getText(currentAccount), R.string.OK, TextPrompt.NAME, text -> {
            s.setText(currentAccount, text);
            applied(s);
            return true;
        });
    }

    private void askReset() {
        final AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), resourceProvider);
        builder.setTitle(getString(R.string.NekoReset));
        builder.setMessage(section == null ? getString(R.string.NekoResetAllText) : formatString(R.string.NekoResetSectionText, getString(section.title)));
        builder.setPositiveButton(getString(R.string.Reset), (d, w) -> {
            final boolean restart = SettingsRegistry.reset(section, currentAccount);
            views.clear();
            renew();
            if (restart) Restart.offer(this);
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        final AlertDialog dialog = builder.create();
        showDialog(dialog);
        dialog.redPositive();
    }
}
