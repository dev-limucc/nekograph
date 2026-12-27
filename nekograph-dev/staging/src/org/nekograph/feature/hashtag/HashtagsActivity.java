package org.nekograph.feature.hashtag;

import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;
import android.view.View;

import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.design.ManageCell;
import org.nekograph.design.ManagePage;
import org.nekograph.design.TextPrompt;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.HashtagActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Hashtags to look into again and again. */
public final class HashtagsActivity extends ManagePage<String> {

    private static final int SETTINGS = 1, MAX = 1000;

    public static final Setting sort = Setting.pick("hashtags_sort", R.string.NekoTagsSort, 0, R.string.NekoCatSortManual, R.string.NekoCatSortName).aside();
    public static final Setting direction = Setting.pick("hashtags_direction", R.string.NekoDirection, 0, R.string.NekoDirectionUp, R.string.NekoDirectionDown).aside();
    public static final Setting saved = Setting.text("hashtags", 0, "").perAccount().when(() -> false).keep();

    private List<String> tags = new ArrayList<>(), shown = tags;

    @Override
    protected List<String> rows() {
        return shown;
    }

    private void read() {
        tags = new ArrayList<>();
        for (String tag : saved.getText(currentAccount).split(",")) if (!tag.isEmpty()) tags.add(tag);
        shown = tags;
        if (!canSort()) (shown = new ArrayList<>(tags)).sort(String.CASE_INSENSITIVE_ORDER);
        refresh();
    }

    @Override
    public void onResume() {
        super.onResume();
        read();
    }

    @Override
    protected void saveOrder() {
        saved.setText(currentAccount, TextUtils.join(",", tags));
    }

    @Override
    protected boolean canSort() {
        return sort.get() == 0;
    }

    @Override
    protected int cannotSortText() {
        return R.string.NekoSortByHand;
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoTags);
    }

    @Override
    protected int infoText() {
        return R.string.NekoTagsInfo;
    }

    @Override
    protected int emptyText() {
        return R.string.NekoTagsEmpty;
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        super.fillMenu(menu);
        menu.addItem(SETTINGS, R.drawable.msg_settings).setContentDescription(getString(R.string.Settings));
    }

    @Override
    protected void onMenu(int id) {
        if (id == SETTINGS) NekoSettingsActivity.open(this, sort);
        else super.onMenu(id);
    }

    @Override
    protected void bind(ManageCell cell, String tag, boolean divider) {
        cell.set(R.drawable.menu_hashtag, "#" + tag, "", 0, null, true, divider);
    }

    @Override
    protected void onTap(String tag) {
        presentFragment(new HashtagActivity("#" + tag));
    }

    @Override
    protected void onGear(String tag, View anchor) {
        ask(tag, R.string.Save, text -> {
            tags.set(tags.indexOf(tag), text);
            return true;
        });
    }

    @Override
    protected void onAdd(View anchor) {
        if (tags.size() >= MAX) BulletinFactory.of(this).createErrorBulletin(getString(R.string.NekoTagsFull)).show();
        else ask("", R.string.Add, tags::add);
    }

    private void ask(String old, int button, Predicate<String> take) {
        TextPrompt.show(this, getString(R.string.NekoTagsName), old, button, TextPrompt.NAME, text -> {
            final String tag = text.replaceAll("[#,\\s]", "");
            if (tag.isEmpty() || !tag.equalsIgnoreCase(old) && tags.stream().anyMatch(tag::equalsIgnoreCase)) return false;
            take.test(tag);
            saveOrder();
            read();
            return true;
        });
    }

    @Override
    protected void onBin(String tag) {
        Ask.confirm(this, "#" + tag, getString(R.string.NekoDmSure), getString(R.string.Delete), true, () -> {
            tags.remove(tag);
            saveOrder();
            read();
        });
    }
}
