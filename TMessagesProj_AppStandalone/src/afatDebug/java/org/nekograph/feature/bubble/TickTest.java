package org.nekograph.feature.bubble;

import android.os.SystemClock;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.message.ChatLook;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.RecyclerListView;

import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

/** Own messages of every kind measured with and without their ticks, and the way of a text from its field into the chat. */
public final class TickTest {

    private static final String[] KINDS = {"a short text", "a long text", "a picture", "a video", "a voice message", "a file", "a round video", "an emoji"};
    private static final int FIRST = 101, SHORT = 0, LONG = 1, PICTURE = 2, VIDEO = 3, VOICE = 4, ROUND = 6, EMOJI = 7, SENT = 300;
    private static final int TICKS = 3, CLOCK = 4;

    private static final Map<Integer, int[]> with = new TreeMap<>(), without = new TreeMap<>();

    private TickTest() {
    }

    /** One own message of each kind, the ticks as Telegram shows them. */
    public static String before(int account, long dialog) {
        Tick.hidden.set(0);
        // without the one who writes them the cells do not look whether something has changed
        final TLGen_User_user me = new TLGen_User_user();
        me.id = UserConfig.getInstance(account).getClientUserId();
        me.first_name = "Me";
        MessagesController.getInstance(account).putUser(me, false);
        final TLGen_messages_Messages_messages list = new TLGen_messages_Messages_messages();
        for (int kind = KINDS.length - 1; kind >= 0; kind--) list.messages.add(own(account, dialog, kind));
        MessagesStorage.getInstance(account).putMessages(list, dialog, -1, 0, false, 0, 0);
        MessagesController.getInstance(account).dialogs_dict.get(dialog).top_message = FIRST + KINDS.length - 1;
        TestReceiver.open(account, dialog);
        return measured(2500, with).run();
    }

    /** The same without ticks, then a message on its way. */
    public static String after(int account) {
        Tick.hidden.set(1);
        Proof.chat().getParentLayout().rebuildAllFragmentViews(true, true);
        final int room = AndroidUtilities.dp(20);
        return measured(1500, without)
                .then(0, () -> {
                    for (int kind = 0; kind < KINDS.length; kind++) compare(KINDS[kind], with.get(FIRST + kind), without.get(FIRST + kind), kind == EMOJI ? AndroidUtilities.dp(24) : room);
                    Proof.that(Math.abs(with.get(FIRST)[2] - without.get(FIRST)[2] - room) <= 1, "a short bubble is that much narrower", with.get(FIRST)[2] + " " + without.get(FIRST)[2]);
                    send("made up on its way");
                })
                .then(1000, () -> {
                    final TLRPC.Message waits = Proof.chat().messages.get(0).messageOwner;
                    final int[] now = look().get(waits.id);
                    Proof.that(now[3] == CLOCK && now[0] == 0, "on its way it has its clock and the room for it", Arrays.toString(now));
                    waits.send_state = MessageObject.MESSAGE_SEND_STATE_SENT;
                    NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.messageReceivedByServer, waits.id, SENT, waits, waits.dialog_id, 0L, 0, false);
                })
                .then(1000, () -> {
                    final int[] now = look().get(SENT);
                    Proof.that(now[3] == 0 && Math.abs(now[0] + room) <= 1, "sent: the clock is gone and its room too", Arrays.toString(now));
                })
                .run();
    }

    private static Proof measured(int pause, Map<Integer, int[]> into) {
        into.clear();
        return new Proof("ticks")
                .then(pause, () -> {
                    into.putAll(look());
                    final View list = Proof.chat().getChatListView();
                    list.scrollBy(0, -list.getHeight() / 2);
                })
                .then(400, () -> {
                    into.putAll(look());
                    Proof.chat().getChatListView().scrollBy(0, Proof.chat().getChatListView().getHeight());
                });
    }

    private static void compare(String what, int[] ticks, int[] none, int room) {
        final boolean right = ticks != null && none != null && (ticks[3] & TICKS) != 0 && (none[3] & TICKS) == 0 && Math.abs(ticks[0] - none[0] - room) <= 1 && Math.abs(none[1] - ticks[1] - room) <= 1;
        Proof.that(right, what + ": no ticks, and the time stands where they were", Arrays.toString(ticks) + " " + Arrays.toString(none));
    }

    /** Of each own message on the screen: room beside the time, where the time ends, how wide the bubble is, what stands behind the time. */
    private static Map<Integer, int[]> look() throws Exception {
        final Map<Integer, int[]> all = new TreeMap<>();
        final RecyclerListView list = Proof.chat().getChatListView();
        for (int i = 0; i < list.getChildCount(); i++) {
            if (!(list.getChildAt(i) instanceof ChatMessageCell)) continue;
            final ChatMessageCell cell = (ChatMessageCell) list.getChildAt(i);
            if (!cell.getMessageObject().isOutOwner()) continue;
            final int text = (int) SaveTest.field(cell, "timeTextWidth");
            all.put(cell.getMessageObject().getId(), new int[]{cell.timeWidth - text, cell.timeX + text, cell.backgroundWidth, cell.getTransitionParams().createStatusDrawableParams()});
        }
        return all;
    }

    private static TLRPC.Message own(int account, long dialog, int kind) {
        final TLRPC.Message m = TestReceiver.message(account, FIRST + kind).messageOwner;
        m.date = 1766700000 + kind;
        m.dialog_id = dialog;
        m.peer_id = MessagesController.getInstance(account).getPeer(dialog);
        m.from_id = new TLGen_Peer_peerUser();
        m.from_id.user_id = UserConfig.getInstance(account).getClientUserId();
        m.out = true;
        m.flags |= 2;
        final TLRPC.Document file = m.media.document;
        if (kind == SHORT || kind == LONG || kind == EMOJI) {
            m.media = new TLRPC.TL_messageMediaEmpty();
            m.message = kind == SHORT ? "Hi" : kind == LONG ? "A text that is long enough to need a second line in its bubble." : "\uD83D\uDC4D";
        } else if (kind == PICTURE) {
            final TLRPC.TL_photoSize size = new TLRPC.TL_photoSize();
            size.type = "y";
            size.w = 1280;
            size.h = 320;
            size.size = 1000;
            size.location = new TLRPC.TL_fileLocationToBeDeprecated();
            size.location.volume_id = -FIRST;
            size.location.local_id = 'y';
            m.media = new TLRPC.TL_messageMediaPhoto();
            m.media.flags |= 1;
            m.media.photo = new TLRPC.TL_photo();
            m.media.photo.id = FIRST;
            m.media.photo.file_reference = new byte[0];
            m.media.photo.sizes.add(size);
        } else if (kind == VIDEO || kind == ROUND) {
            final TLRPC.TL_documentAttributeVideo video = new TLRPC.TL_documentAttributeVideo();
            video.w = kind == ROUND ? 384 : 1280;
            video.h = kind == ROUND ? 384 : 320;
            video.duration = 7;
            video.round_message = kind == ROUND;
            file.mime_type = "video/mp4";
            file.attributes.clear();
            file.attributes.add(video);
        } else if (kind == VOICE) {
            final TLRPC.TL_documentAttributeAudio audio = new TLRPC.TL_documentAttributeAudio();
            audio.voice = true;
            audio.duration = 7;
            file.mime_type = "audio/ogg";
            file.attributes.clear();
            file.attributes.add(audio);
        }
        return m;
    }

    private static void send(String text) {
        final ChatActivityEnterView field = Proof.chat().getChatActivityEnterView();
        field.setFieldText(text);
        field.getEditField().onEditorAction(EditorInfo.IME_ACTION_SEND);
    }

    /** A text is sent with Telegram's own animation and without it, as on a strong phone. */
    public static String fast() {
        final boolean[] slow = {false}, quick = {false};
        SharedConfig.overrideDevicePerformanceClass(SharedConfig.PERFORMANCE_CLASS_HIGH);
        ChatLook.fastSend.set(0);
        return new Proof("fast")
                .then(300, () -> {
                    send("made up slow");
                    watch(slow);
                })
                .then(1500, () -> {
                    Proof.that(slow[0], "a text flies out of its field into the chat", "it does not");
                    ChatLook.fastSend.set(1);
                    send("made up quick");
                    watch(quick);
                })
                .then(1500, () -> {
                    final ChatActivity chat = Proof.chat();
                    final View cell = chat.getChatListView().getChildAt(chat.getChatListView().getChildCount() - 1);
                    Proof.that(!quick[0], "with the switch it does not", "it does");
                    Proof.that(chat.getChatActivityEnterView().getFieldText() == null && "made up quick".contentEquals(chat.messages.get(0).messageText), "the field is empty, the message is in the chat", chat.messages.get(0).messageText);
                    Proof.that(cell.getTranslationY() == 0 && cell.getAlpha() == 1, "and stands in its place", cell.getTranslationY() + " " + cell.getAlpha());
                    ChatLook.fastSend.set(0);
                    SharedConfig.overrideDevicePerformanceClass(-1);
                })
                .run();
    }

    /** Whether the animation runs within the next second, looked at in every frame. */
    private static void watch(boolean[] runs) {
        final View root = Proof.chat().getFragmentView();
        final long end = SystemClock.uptimeMillis() + 1000;
        root.postOnAnimation(new Runnable() {
            @Override
            public void run() {
                runs[0] |= Proof.chat().messageEnterTransitionContainer.isRunning();
                if (SystemClock.uptimeMillis() < end) root.postOnAnimation(this);
            }
        });
    }
}
