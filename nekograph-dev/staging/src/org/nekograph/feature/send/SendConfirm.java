package org.nekograph.feature.send;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Dialog;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.text.TextUtils;

import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.design.Pages;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagePreviewParams;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.voip.VoIPService;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.StickersAlert;
import org.telegram.ui.ContentPreviewViewer;
import org.telegram.ui.LaunchActivity;

import java.lang.ref.WeakReference;

/** Asks before something is sent by one tap. */
public final class SendConfirm {

    private static final int STICKER = 1, VOICE = 2, TEXT = 4, GIF = 8, VIDEO = 16, CALL = 32;
    private static final long PERMISSION_TIME = 60_000;
    /** Milliseconds: Telegram sends nothing shorter. A video loses a few frames of the time it was held, so it gets a little more than its 800. */
    private static final int SHORTEST_VOICE = 700, SHORTEST_VIDEO = 900;

    public static final Setting kinds = Setting.flags("send_confirm", R.string.NekoConfirm, STICKER | GIF | VIDEO | CALL,
            R.string.AttachSticker, R.string.AttachAudio, R.string.NekoConfirmText, R.string.AttachGif, R.string.AttachRound, R.string.Calls).info(R.string.NekoConfirmInfo).keywords("confirm");

    public static final Setting silent = Setting.toggle("send_silent", R.string.NekoSilent, false).info(R.string.NekoSilentInfo).keywords("silent sound notification without mute").onChange(Pages::rebuild);

    private static boolean confirmed;
    private static WeakReference<Dialog> question = new WeakReference<>(null);
    private static long callee, calledAt;
    private static Drawable muted;
    private static int mutedColor;

    public interface Send {
        void send(boolean notify, int date, int repeat);
    }

    private SendConfirm() {
    }

    private static boolean asks(int kind) {
        return (kinds.get() & kind) != 0;
    }

    /** A recording is only paused when the finger is lifted; the send button sends it. */
    public static boolean keepsRecording(boolean video) {
        return asks(video ? VIDEO : VOICE);
    }

    /** The finger was lifted before there was anything to keep, or before the camera or the microphone was ready: they must not go on by themselves. */
    public static boolean tooShort(int account, ChatActivityEnterView input) {
        final boolean video = input.isInVideoMode();
        if (!keepsRecording(video)) return false;
        final long start = input.getRecordTimerStartTime(), held = start == 0 ? 0 : System.currentTimeMillis() - start;
        final long time = video ? held : Math.min(held, MediaController.getInstance().recordTimeCount);
        if (time >= (video ? SHORTEST_VIDEO : SHORTEST_VOICE)) return false;
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.audioRecordTooShort, input.recordingGuid, video, (int) time);
        return true;
    }

    /** One question is enough: not where Telegram asks for the price or for the time. */
    private static boolean mustAsk(ChatActivity chat, int kind) {
        return !confirmed && asks(kind) && chat != null && chat.getParentActivity() != null && !chat.isInScheduleMode()
                && !AlertsCreator.needsPaidMessageAlert(chat.getCurrentAccount(), chat.getDialogId());
    }

    /** The text, or the messages that wait to be forwarded without one. go comes here once more and passes. */
    public static boolean text(ChatActivity chat, CharSequence text, Runnable go) {
        if (!mustAsk(chat, TEXT)) return false;
        final boolean typed = !TextUtils.isEmpty(text) || chat.getChatActivityEnterView() != null && chat.getChatActivityEnterView().isRichDraftActive();
        if (!typed && !forwards(chat.messagePreviewParams)) return false;
        askToSend(chat, typed ? R.string.NekoConfirmAsk : R.string.NekoConfirmReady, go);
        return true;
    }

    private static boolean forwards(MessagePreviewParams waiting) {
        return waiting != null && waiting.forwardMessages != null && !waiting.forwardMessages.messages.isEmpty();
    }

    /** go comes here once more and passes. Where no question can be shown the call starts: one from another app would be lost without a word. */
    public static boolean call(TLGen_User user, boolean video, Runnable go) {
        // Telegram goes back to the call that is running, or asks by itself whether it is to end
        if (confirmed || user == null || !asks(CALL) || isCalledAgain(user) || VoIPService.getSharedInstance() != null) return false;
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        if (page == null || page.getParentActivity() == null) return false;
        return ask(page, UserObject.getUserName(user), getString(video ? R.string.NekoConfirmVideoCall : R.string.NekoConfirmCall), getString(R.string.Call), go);
    }

    /** The phone asks for the microphone or the camera now; Telegram starts the same call again after that. */
    public static void callWaits(TLGen_User user) {
        callee = user == null ? 0 : user.id;
        calledAt = SystemClock.elapsedRealtime();
    }

    private static boolean isCalledAgain(TLGen_User user) {
        final boolean again = callee == user.id && SystemClock.elapsedRealtime() - calledAt < PERMISSION_TIME;
        callee = 0;
        return again;
    }

    private static void askToSend(ChatActivity chat, int text, Runnable go) {
        ask(chat, getString(R.string.AppName), getString(text), getString(R.string.Send), go);
    }

    /** A second tap while the question stands changes nothing. False: a page that is sliding in can show none. */
    private static boolean ask(BaseFragment page, CharSequence title, CharSequence text, CharSequence button, Runnable go) {
        final Dialog shown = question.get();
        if (shown != null && shown == page.getVisibleDialog()) return true;
        final Dialog asked = Ask.confirm(page, title, text, button, false, () -> pass(go));
        question = new WeakReference<>(asked);
        return asked != null;
    }

    /** Runs go without a question. */
    public static void pass(Runnable go) {
        final boolean before = confirmed;
        confirmed = true;
        try {
            go.run();
        } finally {
            confirmed = before;
        }
    }

    /** Telegram's notify for a message with or without sound. While everything goes without sound, its false stands for the entry "Send with sound". */
    public static boolean flag(boolean sound) {
        return sound != silent.on();
    }

    /** What the chat remembers has no say while everything goes without sound. */
    public static boolean isQuiet(int account, long chat, boolean notify) {
        return silent.on() ? notify : !notify || MessagesController.getNotificationsSettings(account).getBoolean("silent_" + chat, false);
    }

    /** The entry of the send menu that does it the other way for one message. */
    public static int soundIcon() {
        return silent.on() ? R.drawable.input_notify_on : R.drawable.input_notify_off;
    }

    public static int soundName() {
        return silent.on() ? R.string.NekoSendLoud : R.string.SendWithoutSound;
    }

    /** A small muted mark in the lower corner of the send button; right, bottom and size are those of its circle. */
    public static void mark(ChatActivityEnterView.SendButton button, Canvas canvas, float right, float bottom, float size, float alpha) {
        if (!silent.on() || button.nekoNoSound || button.resId == R.drawable.input_done || size <= 0 || alpha <= 0) return;
        if (muted == null) muted = ApplicationLoader.applicationContext.getResources().getDrawable(R.drawable.list_mute).mutate();
        final int color = Theme.getColor(Theme.key_chat_messagePanelVoicePressed, button.resourcesProvider);
        if (mutedColor != color) muted.setColorFilter(new PorterDuffColorFilter(mutedColor = color, PorterDuff.Mode.SRC_IN));
        final int half = Math.round(size * .14f), x = Math.round(right - size * .26f), y = Math.round(bottom - size * .26f);
        muted.setBounds(x - half, y - half, x + half, y + half);
        muted.setAlpha((int) (0xFF * Math.min(1, alpha)));
        muted.draw(canvas);
    }

    /** The bell of a channel has no say while everything goes without sound. */
    public static boolean bell(BaseFragment page) {
        if (!silent.on() || page == null) return false;
        BulletinFactory.of(page).createSimpleBulletin(R.raw.silent_mute, getString(R.string.NekoSilentBell), getString(R.string.Settings), () -> NekoSettingsActivity.open(page, silent)).show();
        return true;
    }

    /** A sticker or a GIF, also one that was found by its name. */
    public static boolean media(ChatActivity chat, Object media, String query, Object parent, Send send) {
        final TLGen_BotInlineResult found = media instanceof TLGen_BotInlineResult ? (TLGen_BotInlineResult) media : null;
        final TLRPC.Document document = found != null ? found.document : media instanceof TLRPC.Document ? (TLRPC.Document) media : null;
        if (document == null && (found == null || found.content == null)) return false;
        final boolean gif = found != null || MessageObject.isGifDocument(document);
        if (!mustAsk(chat, gif ? GIF : STICKER)) return false;
        preview(chat, document, found, gif, query, parent, send);
        return true;
    }

    /** What an inline bot offers. */
    public static boolean inline(ChatActivity chat, TLGen_BotInlineResult result, Send send) {
        final boolean sticker = "sticker".equals(result.type);
        if (!mustAsk(chat, sticker ? STICKER : "gif".equals(result.type) ? GIF : "voice".equals(result.type) ? VOICE : TEXT)) return false;
        if (sticker && (MessageObject.isStickerDocument(result.document) || MessageObject.isAnimatedStickerDocument(result.document, true))) {
            preview(chat, result.document, null, false, null, null, send);
        } else {
            askToSend(chat, R.string.NekoConfirmAsk, () -> send.send(true, 0, 0));
        }
        return true;
    }

    /** A picture of the keyboard; Telegram never asks for its price. */
    public static boolean picture(ChatActivity chat, boolean gif, Runnable go) {
        if (confirmed || chat == null || chat.getParentActivity() == null || !asks(gif ? GIF : STICKER)) return false;
        askToSend(chat, R.string.NekoConfirmAsk, go);
        return true;
    }

    /** Telegram's own preview with its send menu. */
    private static void preview(ChatActivity chat, TLRPC.Document document, TLGen_BotInlineResult found, boolean gif, String query, Object parent, Send send) {
        final ContentPreviewViewer viewer = ContentPreviewViewer.getInstance();
        viewer.setParentActivity(chat.getParentActivity());
        viewer.setDelegate(new ContentPreviewViewer.ContentPreviewViewerDelegate() {
            @Override
            public boolean needSend(int type) {
                return true;
            }

            @Override
            public void sendSticker(TLRPC.Document sticker, String q, Object from, boolean notify, int date, int repeat) {
                send.send(notify, date, repeat);
            }

            @Override
            public void sendGif(Object g, Object from, boolean notify, int date, int repeat) {
                send.send(notify, date, repeat);
            }

            @Override
            public void openSet(TLGen_InputStickerSet set, boolean clears) {
                if (chat.getParentActivity() == null) return;
                final StickersAlert pack = new StickersAlert(chat.getParentActivity(), chat, set, null, chat.getChatActivityEnterView(), chat.getResourceProvider(), false);
                pack.setCalcMandatoryInsets(chat.isKeyboardVisible());
                pack.setClearsInputField(clears);
                chat.showDialog(pack);
            }

            @Override
            public long getDialogId() {
                return 0;
            }
        });
        viewer.open(document, null, MessageObject.findAnimatedEmojiEmoticon(document, null), query, found,
                gif ? ContentPreviewViewer.CONTENT_TYPE_GIF : ContentPreviewViewer.CONTENT_TYPE_STICKER, false, parent, chat.getResourceProvider(), 100);
    }
}
