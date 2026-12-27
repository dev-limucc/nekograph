package org.nekograph.feature.emoji;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.nekograph.design.Choices;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

/** What a hold on a tab of the GIFs and stickers offers. The tabs of the emojis ask {@link FavoriteEmojis}. */
public final class PanelHolds {

    private PanelHolds() {
    }

    public static void gifs(View tab, int account, Theme.ResourcesProvider colors) {
        final MediaDataController data = MediaDataController.getInstance(account);
        tab.setOnLongClickListener(v -> {
            v.performClick();
            if (!data.getRecentGifs().isEmpty()) ask(v, R.string.NekoGifsClear, R.string.AreYouSure, colors, () -> {
                for (TLRPC.Document gif : data.getRecentGifs()) data.removeRecentGif(gif);
                NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.recentDocumentsDidLoad, true, MediaDataController.TYPE_IMAGE);
            });
            return true;
        });
    }

    public static void recentStickers(View tab, int account, Theme.ResourcesProvider colors) {
        tab.setOnLongClickListener(v -> {
            v.performClick();
            ask(v, R.string.ClearRecentStickersAlertTitle, R.string.ClearRecentStickersAlertMessage, colors, () -> MediaDataController.getInstance(account).clearRecentStickers());
            return true;
        });
    }

    /** @param page what can open another page, or null */
    public static void favoriteStickers(View tab, int account, BaseFragment page, Theme.ResourcesProvider colors) {
        tab.setOnLongClickListener(v -> {
            v.performClick();
            final Runnable clear = () -> ask(v, R.string.NekoFavStickersClear, R.string.AreYouSure, colors, () -> {
                for (TLRPC.Document sticker : MediaDataController.getInstance(account).getRecentStickers(MediaDataController.TYPE_FAVE)) StickerOrderPage.remove(account, sticker);
            });
            if (page == null) clear.run();
            else new Choices().add(getString(R.string.NekoFavStickersClear), clear)
                    .add(getString(R.string.NekoFavStickersOrder), () -> page.presentFragment(new StickerOrderPage())).show(page, null);
            return true;
        });
    }

    private static void ask(View tab, int title, int text, Theme.ResourcesProvider colors, Runnable yes) {
        new AlertDialog.Builder(tab.getContext(), colors)
                .setTitle(getString(title))
                .setMessage(getString(text))
                .setPositiveButton(getString(R.string.ClearButton), (dialog, which) -> yes.run())
                .setNegativeButton(getString(R.string.Cancel), null)
                .show().redPositive();
    }
}
