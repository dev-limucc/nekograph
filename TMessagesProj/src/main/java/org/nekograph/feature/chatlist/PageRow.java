package org.nekograph.feature.chatlist;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.content.pm.ShortcutInfoCompat;
import androidx.core.content.pm.ShortcutManagerCompat;
import androidx.core.graphics.drawable.IconCompat;

import org.nekograph.core.Setting;
import org.nekograph.feature.hashtag.HashtagsActivity;
import org.nekograph.feature.timeline.TimelinePage;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.CombinedDrawable;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Our pages that can stand between the chats and on the home screen. */
public enum PageRow {
    TIMELINE("timeline", R.string.NekoTimeline, R.drawable.neko_timeline, TimelinePage::new),
    HASHTAGS("hashtags", R.string.NekoTags, R.drawable.menu_hashtag, HashtagsActivity::new);

    private static final int FIRST_TYPE = 900;
    private static final String EXTRA = "neko_page";

    public final Setting inList, onHome;
    private final int title, icon;
    private final Supplier<BaseFragment> page;

    PageRow(String key, int title, int icon, Supplier<BaseFragment> page) {
        this.title = title;
        this.icon = icon;
        this.page = page;
        inList = Setting.toggle(key + "_in_list", R.string.NekoInChatList, false)
                .onChange(() -> NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.dialogsNeedReload));
        onHome = Setting.action(key + "_on_home", R.string.AddShortcut, f -> addToHome(f.getContext())).keywords("shortcut launcher");
    }

    /** The view types of the rows that are switched on. */
    public static List<Integer> types() {
        final List<Integer> types = new ArrayList<>();
        for (PageRow row : values()) if (row.inList.on()) types.add(FIRST_TYPE + row.ordinal());
        return types;
    }

    public static boolean isRow(int type) {
        return type >= FIRST_TYPE && type < FIRST_TYPE + values().length;
    }

    public static View view(Context context, int type) {
        final PageRow row = values()[type - FIRST_TYPE];
        final TextView view = new TextView(context) {
            @Override
            protected void onMeasure(int width, int height) {
                super.onMeasure(width, MeasureSpec.makeMeasureSpec(dp(50), MeasureSpec.EXACTLY));
            }
        };
        view.setTag(row);
        view.setText(getString(row.title));
        view.setTextSize(16);
        view.setTypeface(AndroidUtilities.bold());
        ThemeBind.textColor(view, Theme.key_chats_name);
        view.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        view.setPaddingRelative(dp(20), 0, dp(20), 0);
        view.setCompoundDrawablePadding(dp(20));
        final CombinedDrawable picture = row.picture(dp(36), dp(20));
        ThemeBind.drawableColorFilter(view, picture.getBackground(), Theme.key_avatar_backgroundSaved, PorterDuff.Mode.SRC_IN);
        view.setCompoundDrawablesRelativeWithIntrinsicBounds(picture, null, null, null);
        return view;
    }

    /** true: a row of ours was touched. */
    public static boolean open(BaseFragment from, View view) {
        if (!(view.getTag() instanceof PageRow)) return false;
        from.presentFragment(((PageRow) view.getTag()).page.get());
        return true;
    }

    public static boolean open(LaunchActivity activity, Intent intent) {
        final String name = intent == null ? null : intent.getStringExtra(EXTRA);
        if (name == null || !UserConfig.getInstance(UserConfig.selectedAccount).isClientActivated()) return false;
        intent.removeExtra(EXTRA);
        for (PageRow row : values()) if (row.name().equals(name)) activity.presentFragment(row.page.get());
        return true;
    }

    /** In the colour of Saved Messages. */
    private CombinedDrawable picture(int size, int iconSize) {
        final Drawable sign = ContextCompat.getDrawable(ApplicationLoader.applicationContext, icon).mutate();
        sign.setColorFilter(new PorterDuffColorFilter(0xffffffff, PorterDuff.Mode.SRC_IN));
        final CombinedDrawable picture = new CombinedDrawable(Theme.createCircleDrawable(size, Theme.getColor(Theme.key_avatar_backgroundSaved)), sign);
        picture.setIconSize(iconSize, iconSize);
        picture.setCustomSize(size, size);
        return picture;
    }

    private void addToHome(Context context) {
        final int size = dp(48);
        final Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        final Drawable picture = picture(size, dp(26));
        picture.setBounds(0, 0, size, size);
        picture.draw(new Canvas(bitmap));
        ShortcutManagerCompat.requestPinShortcut(context, new ShortcutInfoCompat.Builder(context, "neko_" + name())
                .setShortLabel(getString(title))
                .setIcon(IconCompat.createWithBitmap(bitmap))
                .setIntent(new Intent(context, LaunchActivity.class).setAction("app.nekograph.PAGE").putExtra(EXTRA, name()))
                .build(), null);
    }
}
