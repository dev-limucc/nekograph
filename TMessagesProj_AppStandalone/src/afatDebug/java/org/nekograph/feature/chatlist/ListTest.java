package org.nekograph.feature.chatlist;

import static org.telegram.messenger.LocaleController.getString;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.view.PixelCopy;
import android.view.View;
import android.view.Window;

import org.nekograph.Check;
import org.nekograph.Hook;
import org.nekograph.Proof;
import org.nekograph.design.Holiday;
import org.nekograph.feature.bubble.BubbleShape;
import org.nekograph.feature.bubble.StylePage;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.lock.HiddenTest;
import org.telegram.messenger.LiteMode;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Adapters.DialogsSearchAdapter;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Components.AnimatedTextView;
import org.telegram.ui.Components.FragmentSearchField;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.SnowflakesEffect;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.ThemeActivity;

/** The background of the chat list and the people that its search suggests; the chat list is in front. */
public final class ListTest {

    private static final int COLOR = 0xFF2E8B57;

    private static int pixel, plain;

    private ListTest() {
    }

    public static String run(int account, int part) {
        final Proof proof = new Proof("list");
        if (part == 0) background(proof);
        else if (part == 1) suggestions(proof, account);
        else stories(proof, account);
        return proof.run();
    }

    /** Chosen on Telegram's page of wallpapers, seen behind the chats, taken away again. */
    private static void background(Proof proof) {
        final ThemeActivity settings = new ThemeActivity(ThemeActivity.THEME_TYPE_BASIC);
        final Theme.OverrideWallpaperInfo ofChats = Theme.getActiveTheme().overrideWallpaper;
        final int effect = Holiday.chat.get();
        proof.then(0, ListTest::look)
                .then(500, () -> {
                    plain = pixel;
                    Proof.show(settings);
                })
                .then(900, () -> {
                    final int below = (int) SaveTest.field(settings, "looksRow") - (int) SaveTest.field(settings, "changeUserColor");
                    Check.same("the looks of a chat have their rows under the own color", "1 true", below + " " + Proof.row(getString(Holiday.chat.title)));
                })
                .then(500, () -> Check.same("the effect is asked for there", true, Proof.tap(getString(R.string.NekoTitleSnow))))
                .then(700, () -> {
                    final RecyclerListView list = (RecyclerListView) SaveTest.field(settings, "listView");
                    final TextCell row = (TextCell) list.findViewHolderForAdapterPosition((int) SaveTest.field(settings, "looksRow")).itemView;
                    final View preview = (View) SaveTest.field(list.findViewHolderForAdapterPosition((int) SaveTest.field(settings, "textSizeRow")).itemView, "messagesCell");
                    Check.same("it stands in the row", getString(R.string.NekoTitleSnow), row.getValueTextView().getText());
                    Check.same("and falls over the messages above, unless the phone saves power there", LiteMode.isEnabled(LiteMode.FLAG_CHAT_BACKGROUND), preview.getTag(R.id.neko_icon) instanceof SnowflakesEffect);
                    Holiday.chat.set(effect);
                    Proof.row(getString(BubbleShape.style.title));
                })
                .then(800, () -> {
                    Check.same("the shape of the messages has its page", StylePage.class, LaunchActivity.getLastFragment().getClass());
                    LaunchActivity.getLastFragment().finishFragment(false);
                })
                .then(900, () -> {
                    final int below = (int) SaveTest.field(settings, "listBackgroundRow") - (int) SaveTest.field(settings, "backgroundRow");
                    Check.same("the row for the chat list stands under the one for the chats", "1 true", below + " " + Proof.row(getString(R.string.NekoListBackgroundChange)));
                })
                .then(1000, () -> {
                    Check.shows("it opens the wallpapers", Check.texts(LaunchActivity.instance.getWindow().getDecorView()), "|" + getString(R.string.NekoListBackground) + "|", true);
                    // what the page of a color hands over when it is set
                    final Theme.OverrideWallpaperInfo info = new Theme.OverrideWallpaperInfo();
                    info.slug = Theme.COLOR_BACKGROUND_SLUG;
                    info.color = COLOR;
                    Check.same("a color chosen there is for the list, the chats keep theirs", "true true", Hook.keepsWallpaper(null, info, null) + " " + (Theme.getActiveTheme().overrideWallpaper == ofChats));
                })
                .then(1200, () -> {
                    Check.same("the wallpapers close", true, LaunchActivity.getLastFragment() == settings);
                    settings.finishFragment(false);
                })
                .then(1000, ListTest::look)
                .then(500, () -> {
                    Proof.that(near(pixel, COLOR), "the color is behind the chats", Integer.toHexString(pixel));
                    ListBackground.open(LaunchActivity.getLastFragment());
                })
                .then(1200, () -> Check.same("the same page has a row that takes it away", true, Proof.row(getString(R.string.NekoListBackgroundOff))))
                .then(500, () -> {
                    Check.shows("which asks first", Proof.dialog(), getString(R.string.AreYouSure), true);
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .then(1500, ListTest::look)
                .then(500, () -> Proof.that(near(pixel, plain), "then the list looks as before", Integer.toHexString(pixel) + " instead of " + Integer.toHexString(plain)));
    }

    /** At the left edge, below the middle: nothing but the ground is there. */
    private static void look() {
        final Window window = LaunchActivity.instance.getWindow();
        final int x = 2, y = window.getDecorView().getHeight() * 6 / 10;
        final Bitmap one = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
        pixel = 0;
        PixelCopy.request(window, new Rect(x, y, x + 1, y + 1), one, result -> pixel = result == PixelCopy.SUCCESS ? one.getPixel(0, 0) : result, new Handler(Looper.getMainLooper()));
    }

    private static boolean near(int a, int b) {
        return Math.abs(Color.red(a) - Color.red(b)) < 4 && Math.abs(Color.green(a) - Color.green(b)) < 4 && Math.abs(Color.blue(a) - Color.blue(b)) < 4;
    }

    /** The title stands above the stories too, also after a note of the connection. */
    private static void stories(Proof proof, int account) {
        final DialogsActivity page = (DialogsActivity) LaunchActivity.getLastFragment();
        SharedConfig.storiesIntroShown = true;
        proof.then(0, () -> Utilities.stageQueue.postRunnable(() -> {
                    for (int i = 1; i <= 3; i++) MessagesController.getInstance(account).getStoriesController().processUpdate(HiddenTest.story(account, 880_000_000L + i));
                }))
                .then(2500, () -> page.dialogStoriesCell.setTitleOverlayText("WaitingForNetwork", R.string.WaitingForNetwork))
                .then(700, () -> {
                    Check.same("the note of the connection stands above the stories", getString(R.string.WaitingForNetwork) + " true", title(page));
                    page.dialogStoriesCell.setTitleOverlayText(null, 0);
                })
                .then(700, () -> {
                    Check.same("then the title of the list, not a logo", ListTitle.of(account, -1) + " true", title(page));
                    ListTitle.update(null, page.dialogStoriesCell, null, account, 1);
                })
                .then(700, () -> Check.same("another tab has its name there", ListTitle.of(account, 1) + " true", title(page)));
    }

    private static String title(DialogsActivity page) throws Exception {
        final AnimatedTextView title = (AnimatedTextView) SaveTest.field(page.dialogStoriesCell, "titleView");
        return title.getText() + " " + (title.isShown() && !((View) SaveTest.field(page.dialogStoriesCell, "telegramLogoView")).isShown());
    }

    private static void suggestions(Proof proof, int account) {
        final MediaDataController media = MediaDataController.getInstance(account);
        final DialogsActivity page = (DialogsActivity) LaunchActivity.getLastFragment();
        proof.then(0, () -> {
                    for (int i = 1; i <= 4; i++) {
                        final TLRPC.TL_topPeer person = new TLRPC.TL_topPeer();
                        person.peer = new TLRPC.TL_peerUser();
                        person.peer.user_id = 880_000_000L + i;
                        person.rating = 5 - i;
                        media.hints.add(person);
                    }
                    NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.reloadHints);
                    ((FragmentSearchField) SaveTest.field(page, "fragmentSearchField")).editText.requestFocus();
                })
                .then(1500, () -> {
                    // as a held person does
                    ((DialogsSearchAdapter.DialogsSearchAdapterDelegate) SaveTest.field(SaveTest.field(SaveTest.field(page, "searchViewPager"), "dialogsSearchAdapter"), "delegate")).needRemoveHint(880_000_001L);
                })
                .then(500, () -> {
                    Check.shows("the question about one of them", Proof.dialog(), getString(R.string.ChatHintsDeleteAlertTitle), true);
                    Proof.press(AlertDialog.BUTTON_NEUTRAL);
                })
                .then(500, () -> {
                    Check.shows("it asks first", Proof.dialog(), getString(R.string.NekoHintsClearInfo), true);
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .then(800, () -> {
                    Check.same("then nobody is suggested", 0, media.hints.size());
                    LaunchActivity.instance.onBackPressed();
                });
    }
}
