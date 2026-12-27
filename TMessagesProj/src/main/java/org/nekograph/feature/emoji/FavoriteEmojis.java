package org.nekograph.feature.emoji;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import org.nekograph.core.Setting;
import org.telegram.messenger.CompoundEmoji;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.EmojiView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/** Emojis that stand before the recently used ones, the newest first. */
public final class FavoriteEmojis {

    public static final Setting shown = Setting.toggle("emoji_favorites", R.string.NekoFavEmojis, true).info(R.string.NekoFavEmojisInfo).onChange(FavoriteEmojis::reload);
    public static final Setting saved = Setting.text("favorite_emojis", 0, "").when(() -> false).keep();
    public static final Setting order = Setting.open("emoji_favorites_order", R.string.NekoFavEmojisOrder, page -> page.presentFragment(new EmojiOrderPage()));
    public static final Setting stickers = Setting.open("sticker_favorites_order", R.string.NekoFavStickersOrder, page -> page.presentFragment(new StickerOrderPage()));

    private static final String ANIMATED = "animated_";
    static final Set<FavoriteRows> lists = Collections.newSetFromMap(new WeakHashMap<>());

    private FavoriteEmojis() {
    }

    public static List<String> all() {
        final String text = saved.getText(0);
        return text.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(text.split(",")));
    }

    static void save(List<String> emojis) {
        saved.setText(0, TextUtils.join(",", emojis));
        reload();
    }

    private static void reload() {
        for (FavoriteRows list : new ArrayList<>(lists)) list.reload();
    }

    static boolean isAnimated(String emoji) {
        return emoji.startsWith(ANIMATED);
    }

    static long animated(String emoji) {
        return Long.parseLong(emoji.substring(ANIMATED.length()));
    }

    public static boolean has(TLRPC.Document emoji) {
        return all().contains(ANIMATED + emoji.id);
    }

    public static void toggle(TLRPC.Document emoji) {
        toggle(ANIMATED + emoji.id);
    }

    private static void toggle(String emoji) {
        final List<String> emojis = all();
        if (!emojis.remove(emoji)) emojis.add(0, emoji);
        save(emojis);
    }

    public static void hold(View view, String emoji, String color, Theme.ResourcesProvider colors) {
        for (String tone : CompoundEmoji.skinTones) emoji = emoji.replace(tone, "");
        hold(view, color == null ? emoji : EmojiView.addColorToCode(emoji, color), colors);
    }

    /** Adds the emoji at once, asks before it removes one. */
    public static boolean hold(View view, String emoji, Theme.ResourcesProvider colors) {
        if (!shown.on() || emoji == null) return false;
        if (all().contains(emoji)) {
            ask(view.getContext(), colors, R.string.NekoOrderRemove, R.string.Remove, () -> toggle(emoji));
        } else {
            toggle(emoji);
            Toast.makeText(view.getContext(), getString(R.string.NekoFavEmojiAdded), Toast.LENGTH_SHORT).show();
        }
        return true;
    }

    /** What a hold on the tab of the favourites offers. */
    public static void menu(Context context, BaseFragment page, Theme.ResourcesProvider colors) {
        final CharSequence[] names = {getString(R.string.NekoFavEmojisClear), getString(R.string.NekoFavEmojisOrder)};
        new AlertDialog.Builder(context, colors).setItems(page == null ? new CharSequence[]{names[0]} : names, (dialog, which) -> {
            if (which == 1) page.presentFragment(new EmojiOrderPage());
            else ask(context, colors, R.string.AreYouSure, R.string.ClearButton, () -> save(Collections.emptyList()));
        }).show();
    }

    private static void ask(Context context, Theme.ResourcesProvider colors, int text, int button, Runnable yes) {
        new AlertDialog.Builder(context, colors)
                .setTitle(getString(R.string.FavoriteStickers))
                .setMessage(getString(text))
                .setPositiveButton(getString(button), (dialog, which) -> yes.run())
                .setNegativeButton(getString(R.string.Cancel), null)
                .show();
    }
}
