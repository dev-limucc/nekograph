package org.nekograph.feature.send;

import static org.telegram.messenger.LocaleController.getString;

import android.Manifest;
import android.animation.Animator;
import android.app.Dialog;
import android.content.ClipDescription;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputContentInfo;

import org.nekograph.Hook;
import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.message.MediaHabits;
import org.telegram.messenger.AccountInstance;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DownloadController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Cells.Messages.ChatItemType;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.ChatGreetingsView;
import org.telegram.ui.Components.MentionsContainerView;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.StickersAlert;
import org.telegram.ui.Components.voip.VoIPHelper;
import org.telegram.ui.ContentPreviewViewer;
import org.telegram.utils.recorder.round.RoundVideoSession.CameraFacing;

import java.util.ArrayList;

/** Questions before sending and calling, the bell of a channel, the record button, the camera of round videos and their loading. A made-up chat is open. */
public final class SendTest {

    private static final long PEOPLE = 880_000_000L, OWN_CHANNEL = -990_008L;

    private SendTest() {
    }

    /** In a group of the user's own. */
    public static String ask(int account) {
        final ChatActivity chat = Proof.chat();
        final ChatActivityEnterView field = chat.getChatActivityEnterView();
        final Dialog[] first = new Dialog[1];
        final String question = getString(R.string.NekoConfirmAsk);
        SendConfirm.kinds.set(63);
        return new Proof("ask")
                .then(0, () -> type(field, "made up one"))
                .then(500, () -> {
                    first[0] = chat.getVisibleDialog();
                    Proof.that(Proof.dialog().contains(question), "Enter asks first", Proof.dialog());
                    enter(field);
                })
                .then(500, () -> {
                    Proof.that(first[0] != null && first[0].isShowing() && chat.getVisibleDialog() == first[0], "Enter twice opens one question", chat.getVisibleDialog());
                    Proof.that(count(chat, "made up one") == 0, "nothing is sent before the answer", count(chat, "made up one"));
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .then(1200, () -> {
                    Proof.that(count(chat, "made up one") == 1, "the answer sends it once", count(chat, "made up one"));
                    Proof.that(field.getFieldText() == null && Proof.dialog().isEmpty(), "the field is empty and no question is left", field.getFieldText() + " " + Proof.dialog());
                    try {
                        SendConfirm.pass(() -> {
                            throw new IllegalStateException("made up");
                        });
                    } catch (IllegalStateException expected) {
                        type(field, "made up two");
                    }
                })
                .then(500, () -> {
                    Proof.that(Proof.dialog().contains(question), "after a fault while sending the next message asks again", Proof.dialog());
                    Proof.press(AlertDialog.BUTTON_NEGATIVE);
                })
                .then(500, () -> {
                    Proof.that(count(chat, "made up two") == 0 && "made up two".contentEquals(String.valueOf(field.getFieldText())), "Cancel sends nothing and keeps the text", field.getFieldText());
                    field.setFieldText("");
                    chat.showFieldPanelForForward(true, some(chat, 2));
                })
                .then(600, () -> enter(field))
                .then(500, () -> {
                    Proof.that(Proof.dialog().contains(getString(R.string.NekoConfirmReady)), "messages to forward without a word ask too", Proof.dialog());
                    Proof.press(AlertDialog.BUTTON_NEGATIVE);
                })
                .then(400, () -> {
                    chat.hideFieldPanel(false);
                    field.setFieldText("@made_up_bot words");
                    offer(chat);
                })
                .then(500, () -> {
                    Proof.that(Proof.dialog().contains(question), "what an inline bot offers asks", Proof.dialog());
                    Proof.press(AlertDialog.BUTTON_NEGATIVE);
                    SendConfirm.kinds.set(63 - 4);
                    Proof.that(!SendConfirm.inline(chat, article(), (notify, date, repeat) -> { }), "not when texts are not asked", "asked");
                    SendConfirm.kinds.set(63);
                    field.setFieldText("");
                })
                .then(400, () -> field.getEditField().onCreateInputConnection(new EditorInfo())
                        .commitContent(new InputContentInfo(Uri.parse("content://org.nekograph.made.up/made_up.gif"), new ClipDescription("made up", new String[]{"image/gif"})), 0, null))
                .then(500, () -> {
                    Proof.that(Proof.dialog().contains(question), "a GIF of the keyboard asks", Proof.dialog());
                    Proof.press(AlertDialog.BUTTON_NEGATIVE);
                    final TLGen_Chat group = chat.getCurrentChat();
                    group.creator = false;
                    group.default_banned_rights = new TLRPC.TL_chatBannedRights();
                    group.send_paid_messages_stars = 5;
                })
                .then(400, () -> type(field, "made up three"))
                .then(700, () -> {
                    final String screen = Proof.screen();
                    Proof.that(Proof.dialog().isEmpty() && !screen.contains(question), "a paid chat: no question of ours", screen);
                    Proof.that(screen.contains(getString(R.string.MessageLockedStarsConfirmTitle)), "only Telegram's question about the price", screen);
                    Proof.that(count(chat, "made up three") == 0, "nothing is sent before the price is accepted", count(chat, "made up three"));
                    SendConfirm.kinds.reset(account);
                })
                .run();
    }

    private static void enter(ChatActivityEnterView field) {
        field.getEditField().onEditorAction(EditorInfo.IME_ACTION_SEND);
    }

    private static void type(ChatActivityEnterView field, String text) {
        field.setFieldText(text);
        enter(field);
    }

    private static int count(ChatActivity chat, String text) {
        int found = 0;
        for (MessageObject m : chat.messages) if (m.messageText != null && text.contentEquals(m.messageText)) found++;
        return found;
    }

    private static ArrayList<MessageObject> some(ChatActivity chat, int n) {
        final ArrayList<MessageObject> some = new ArrayList<>();
        for (MessageObject m : chat.messages) if (some.size() < n && m.contentType == ChatItemType.MESSAGE && m.getId() > 0 && m.isMediaEmpty()) some.add(m);
        return some;
    }

    private static TLGen_BotInlineResult article() {
        final TLGen_BotInlineResult_botInlineResult result = new TLGen_BotInlineResult_botInlineResult();
        result.id = "1";
        result.type = "article";
        result.title = "Made up";
        result.send_message = new TLGen_BotInlineMessage_botInlineMessageText();
        result.send_message.message = "made up";
        return result;
    }

    /** One result in the list over the field, and a tap on it. */
    private static void offer(ChatActivity chat) throws Exception {
        final ArrayList<TLGen_BotInlineResult> results = new ArrayList<>();
        results.add(article());
        final MentionsContainerView list = (MentionsContainerView) SaveTest.field(chat, "mentionContainer");
        Proof.put(list.getAdapter(), "searchResultBotContext", results);
        ((RecyclerListView.OnItemClickListener) SaveTest.field(chat, "mentionsOnItemClickListener")).onItemClick(list, 1);
    }

    /** In the chat with the first person; the phone refuses the microphone by itself, without its own dialog. */
    public static String call(int account) {
        final ChatActivity chat = Proof.chat();
        final TLGen_User first = chat.getCurrentUser(), second = MessagesController.getInstance(account).getUser(PEOPLE + 2);
        final String question = getString(R.string.NekoConfirmCall);
        SendConfirm.kinds.set(63);
        return new Proof("call")
                .then(0, () -> AlertsCreator.createCallDialogAlert(chat, second, false))
                .then(500, () -> {
                    Proof.that(Proof.dialog().contains(getString(R.string.CallAlertTitle)), "Telegram asks about the call", Proof.dialog());
                    connect(account);
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .until(4000, SendTest::isRefused)
                .then(0, () -> {
                    Proof.that(!Proof.screen().contains(question) && waits(second), "that is the answer: no second question, the phone was asked for the microphone", Proof.screen());
                    close();
                    start(account, first);
                })
                .then(500, () -> {
                    Proof.that(Proof.dialog().contains(question), "a call by one tap asks", Proof.dialog());
                    connect(account);
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .until(4000, () -> isRefused() && !Proof.screen().contains(question)) // the answered question fades out
                .then(0, () -> {
                    Proof.that(!Proof.screen().contains(question) && waits(first), "the phone was asked for the microphone", Proof.screen());
                    close();
                    connect(account);
                    chat.onRequestPermissionsResultFragment(101, new String[]{Manifest.permission.RECORD_AUDIO}, new int[]{PackageManager.PERMISSION_GRANTED});
                })
                .until(4000, SendTest::isRefused)
                .then(0, () -> {
                    Proof.that(!Proof.screen().contains(question) && waits(first), "after its answer the call goes on without a second question", Proof.screen());
                    close();
                    start(account, second);
                })
                .then(500, () -> {
                    Proof.that(Proof.dialog().contains(question), "another person is asked about", Proof.dialog());
                    Proof.press(AlertDialog.BUTTON_NEGATIVE);
                })
                .then(500, () -> {
                    SendConfirm.callWaits(first);
                    final java.lang.reflect.Field at = SendConfirm.class.getDeclaredField("calledAt");
                    at.setAccessible(true);
                    at.setLong(null, SystemClock.elapsedRealtime() - 61_000);
                    start(account, first);
                })
                .then(500, () -> {
                    Proof.that(Proof.dialog().contains(question), "and the same person after a minute", Proof.dialog());
                    Proof.press(AlertDialog.BUTTON_NEGATIVE);
                    SendConfirm.kinds.reset(account);
                })
                .run();
    }

    /** Telegram calls nobody without a connection. */
    private static void connect(int account) throws Exception {
        Proof.put(ConnectionsManager.getInstance(account), "connectionState", ConnectionsManager.ConnectionStateConnected);
        Proof.put(ConnectionsManager.getInstance(account), "isUpdating", false);
    }

    private static void start(int account, TLGen_User user) throws Exception {
        connect(account);
        VoIPHelper.startCall(user, false, true, Proof.chat().getParentActivity(), null, AccountInstance.getInstance(account));
    }

    private static boolean waits(TLGen_User user) throws Exception {
        return (long) SaveTest.field(SendConfirm.class, "callee") == user.id;
    }

    /** The phone has said no, and Telegram shows how to change that. */
    private static boolean isRefused() {
        return Proof.screen().contains(getString(R.string.ContactsPermissionAlertNotNow));
    }

    private static void close() {
        Proof.tap(getString(R.string.ContactsPermissionAlertNotNow));
    }

    /** In the user's own channel, opened while everything goes without sound. */
    public static String bell(int account) {
        final ChatActivityEnterView field = Proof.chat().getChatActivityEnterView();
        final MessagesController mc = MessagesController.getInstance(account);
        return new Proof("bell")
                .then(0, () -> {
                    final View bell = (View) SaveTest.field(field, "notifyButton");
                    Proof.that(bell.getVisibility() == View.VISIBLE && (boolean) SaveTest.field(field, "silent"), "the bell of the channel is crossed out", SaveTest.field(field, "silent"));
                    bell.performClick();
                })
                .then(600, () -> {
                    Proof.that(Proof.note().contains(getString(R.string.NekoSilentBell)), "a tap on it says why", Proof.note());
                    Proof.that(!MessagesController.getNotificationsSettings(account).getBoolean("silent_" + OWN_CHANNEL, false), "and changes nothing in the channel", "changed");
                    Proof.forget(account, TLRPC.TL_messages_sendMedia.class);
                    game(account, mc.getInputPeer(PEOPLE + 1));
                })
                .until(3000, () -> Proof.asked(account, TLRPC.TL_messages_sendMedia.class) != null)
                .then(0, () -> {
                    Proof.that(Proof.asked(account, TLRPC.TL_messages_sendMedia.class).getValue().silent, "a game goes without sound", "with sound");
                    Proof.forget(account, TLRPC.TL_messages_sendMedia.class);
                    SendConfirm.silent.set(0);
                    game(account, mc.getInputPeer(PEOPLE + 1));
                })
                .until(3000, () -> Proof.asked(account, TLRPC.TL_messages_sendMedia.class) != null)
                .then(0, () -> {
                    Proof.that(!Proof.asked(account, TLRPC.TL_messages_sendMedia.class).getValue().silent, "with sound when the switch is off", "without sound");
                    Proof.forget(account, TLRPC.TL_messages_sendMedia.class);
                    Proof.that(!SendConfirm.bell(Proof.chat()), "then the bell is Telegram's again", "ours");
                })
                .run();
    }

    private static void game(int account, TLGen_InputPeer to) {
        final TLGen_InputGame_inputGameShortName id = new TLGen_InputGame_inputGameShortName();
        id.bot_id = new TLGen_InputUser_inputUserEmpty();
        id.short_name = "made_up";
        final TLRPC.TL_inputMediaGame game = new TLRPC.TL_inputMediaGame();
        game.id = id;
        SendMessagesHelper.getInstance(account).sendGame(to, game, 1, 1);
    }

    /** The record button of a group. At the end the menu stands open and the place of the button is told, for a real finger. */
    public static String camera() {
        final View button = button(Proof.chat());
        final String front = getString(R.string.NekoCameraFront), back = getString(R.string.NekoCameraBack);
        MediaHabits.askCamera.set(1);
        return new Proof("camera")
                .then(0, () -> touch(button))
                .then(900, () -> {
                    final String screen = Proof.screen();
                    Proof.that(screen.contains(front) && screen.contains(back), "the button becomes a camera: a menu offers both sides", screen);
                    Proof.tap(back);
                })
                .then(700, () -> {
                    Proof.that(Hook.roundCamera(CameraFacing.FRONT) == CameraFacing.BACK, "Back: the next round video starts with it", Hook.roundCamera(CameraFacing.FRONT));
                    Proof.that(!Proof.screen().contains(back), "the menu is gone", Proof.screen());
                    touch(button);
                })
                .then(900, () -> {
                    Proof.that(!Proof.screen().contains(back), "back to the microphone: no question", Proof.screen());
                    touch(button);
                })
                .then(900, () -> Proof.tap(front))
                .then(700, () -> {
                    Proof.that(Hook.roundCamera(CameraFacing.BACK) == CameraFacing.FRONT, "Front: the next round video starts with it", Hook.roundCamera(CameraFacing.BACK));
                    MediaHabits.askCamera.set(0);
                    Proof.that(Hook.roundCamera(CameraFacing.BACK) == CameraFacing.BACK, "without the switch the camera used last", Hook.roundCamera(CameraFacing.BACK));
                    MediaHabits.askCamera.set(1);
                    touch(button);
                })
                .then(700, () -> touch(button))
                .then(900, () -> {
                    final int[] at = new int[2];
                    button.getLocationOnScreen(at);
                    Proof.say((Proof.screen().contains(back) ? "open at " : "closed at ") + (at[0] + button.getWidth() / 2) + " " + (at[1] + button.getHeight() / 2));
                })
                .run();
    }

    public static void touch(View view) {
        finger(view, MotionEvent.ACTION_DOWN, 0);
        finger(view, MotionEvent.ACTION_UP, 0);
    }

    /** up: dp above the middle of the view */
    public static void finger(View view, int action, int up) {
        final long now = SystemClock.uptimeMillis();
        final MotionEvent e = MotionEvent.obtain(now, now, action, view.getWidth() / 2f, view.getHeight() / 2f - AndroidUtilities.dp(up), 0);
        view.dispatchTouchEvent(e);
        e.recycle();
    }

    public static View button(ChatActivity chat) {
        return chat.getChatActivityEnterView().getAudioVideoButtonContainer();
    }

    /** The record button of a group with the questions on, held for a moment and for longer, as a voice and as a round video. The phone allows the microphone and the camera. */
    public static String hold(int account) throws Exception {
        final ChatActivity chat = Proof.chat();
        final Proof proof = new Proof("hold");
        SendConfirm.kinds.set(63);
        MediaHabits.askCamera.set(0);
        tooShort(proof, chat, false, 170);
        tooShort(proof, chat, false, 450);
        longEnough(proof, chat, false);
        if (((CameraManager) chat.getParentActivity().getSystemService(Context.CAMERA_SERVICE)).getCameraIdList().length == 0) {
            proof.then(0, () -> Proof.say("left out: a round video, this phone has no camera"));
        } else {
            proof.then(0, () -> touch(button(chat)));
            proof.then(500, () -> Proof.that(chat.getChatActivityEnterView().isInVideoMode(), "a tap still changes from the microphone to the camera", "microphone"));
            tooShort(proof, chat, true, 300);
            longEnough(proof, chat, true);
            proof.then(0, () -> touch(button(chat)));
        }
        return proof.then(300, () -> SendConfirm.kinds.reset(account)).run();
    }

    /** The finger goes before there is a message: 150 ms after it came the recording is asked for, the microphone and the camera need longer. */
    private static void tooShort(Proof proof, ChatActivity chat, boolean video, int time) {
        proof.then(600, () -> finger(button(chat), MotionEvent.ACTION_DOWN, 0))
                .then(time, () -> finger(button(chat), MotionEvent.ACTION_UP, 0))
                .then(video ? 2500 : 1200, () -> Proof.that(!isRecording(chat) && !isKept(chat, video), name(video) + ", held for " + time + " ms: nothing goes on without a finger, nothing is kept", state(chat, video)));
    }

    /** The finger stays: the recording waits for Send or for the bin. */
    private static void longEnough(Proof proof, ChatActivity chat, boolean video) {
        final ChatActivityEnterView field = chat.getChatActivityEnterView();
        final boolean[] begun = new boolean[1];
        proof.then(600, () -> finger(button(chat), MotionEvent.ACTION_DOWN, 0))
                .until(10_000, () -> begun[0] = video ? field.getRecordTimerStartTime() != 0 : MediaController.getInstance().recordTimeCount > 0)
                .then(1500, () -> finger(button(chat), MotionEvent.ACTION_UP, 0))
                .until(8000, () -> !begun[0] || isKept(chat, video) && isStill(field))
                .then(100, () -> {
                    if (!begun[0]) return;
                    Proof.that(isKept(chat, video) && !field.isRecordingAudioVideo(), name(video) + ", held longer: it waits in the panel", state(chat, video));
                    Proof.that(recorded(chat) == 0, name(video) + ": lifting the finger sends nothing", recorded(chat));
                    ((View) SaveTest.field(field, "recordDeleteImageView")).performClick();
                })
                .then(1200, () -> {
                    if (begun[0]) Proof.that(!isKept(chat, video) && !isRecording(chat), name(video) + ": the bin throws it away", state(chat, video));
                    else Proof.say("left out: " + name(video) + ", this phone records none");
                });
    }

    private static String name(boolean video) {
        return video ? "a round video" : "a voice";
    }

    private static boolean isRecording(ChatActivity chat) {
        return chat.getChatActivityEnterView().isRecordingAudioVideo() || MediaController.getInstance().isRecordingAudio()
                || chat.instantCameraView != null && chat.instantCameraView.getVisibility() == View.VISIBLE;
    }

    private static boolean isKept(ChatActivity chat, boolean video) throws Exception {
        final ChatActivityEnterView field = chat.getChatActivityEnterView();
        return field.recordedAudioPanel != null && field.recordedAudioPanel.getVisibility() == View.VISIBLE && SaveTest.field(field, video ? "videoToSendMessageObject" : "audioToSend") != null;
    }

    /** The buttons of the panel do nothing while it moves. */
    private static boolean isStill(ChatActivityEnterView field) throws Exception {
        final Animator moves = (Animator) SaveTest.field(field, "runningAnimationAudio");
        return moves == null || !moves.isRunning();
    }

    private static String state(ChatActivity chat, boolean video) throws Exception {
        return "button " + chat.getChatActivityEnterView().isRecordingAudioVideo() + ", microphone " + MediaController.getInstance().isRecordingAudio()
                + ", camera " + (chat.instantCameraView == null ? "none" : chat.instantCameraView.getVisibility() == View.VISIBLE) + ", kept " + isKept(chat, video);
    }

    private static int recorded(ChatActivity chat) {
        int found = 0;
        for (MessageObject m : chat.messages) if (m.getId() < 0 && (m.isVoice() || m.isRoundVideo())) found++;
        return found;
    }

    /** The page of planned messages of a group: a voice with the lock. At the end Telegram's choice of a date stands open. */
    public static String planned(int account) {
        final ChatActivity below = Proof.chat();
        final Bundle args = new Bundle();
        args.putLong("chat_id", below.getCurrentChat().id);
        args.putInt("chatMode", ChatActivity.MODE_SCHEDULED);
        final ChatActivity page = new ChatActivity(args);
        final String date = getString(R.string.ScheduleMessage);
        SendConfirm.kinds.set(63);
        return new Proof("planned")
                .then(0, () -> below.presentFragment(page))
                .then(1500, () -> finger(button(page), MotionEvent.ACTION_DOWN, 0))
                .then(600, () -> finger(button(page), MotionEvent.ACTION_MOVE, 0))
                .then(100, () -> finger(button(page), MotionEvent.ACTION_MOVE, 100))
                .then(100, () -> finger(button(page), MotionEvent.ACTION_UP, 100))
                .until(8000, () -> MediaController.getInstance().recordTimeCount > 1000)
                .then(300, () -> {
                    Proof.that(page.getChatActivityEnterView().isRecordLocked(), "with the lock the voice goes on without a finger", state(page, false));
                    touch(button(page));
                })
                .until(6000, () -> isKept(page, false) && isStill(page.getChatActivityEnterView()))
                .then(300, () -> {
                    Proof.that(isKept(page, false) && !page.getChatActivityEnterView().isRecordingAudioVideo(), "a tap on the circle: the voice waits in the panel", state(page, false));
                    Proof.that(!Proof.screen().contains(date), "and no date is asked before Send", Proof.screen());
                    ((View) SaveTest.field(page.getChatActivityEnterView(), "sendButton")).performClick();
                })
                .then(800, () -> {
                    Proof.that(Proof.screen().contains(date), "Send asks for the date", Proof.screen());
                    Proof.that(isKept(page, false), "until one is chosen the voice is still there", state(page, false));
                    SendConfirm.kinds.reset(account);
                })
                .run();
    }

    /** An empty chat with a greeting sticker: what a tap on a sticker or a GIF shows first. At the end a call that comes while a page slides in. */
    public static String greet(int account) {
        final ChatActivity below = Proof.chat(), chat = with(PEOPLE + 5);
        final String send = getString(R.string.SendStickerPreview);
        chat.setPreloadedSticker(sticker(), true);
        SendConfirm.kinds.set(63);
        return new Proof("greet")
                .then(0, () -> below.presentFragment(chat))
                .then(1500, () -> greeting(chat).performClick())
                .then(700, () -> {
                    Proof.that(Proof.screen().contains(send), "the greeting sticker of an empty chat is shown large, with Send", Proof.screen());
                    Proof.that(stickers(chat) == 0, "the tap itself sends nothing", stickers(chat));
                    Proof.tap(getString(R.string.ViewPackPreview));
                })
                .then(900, () -> {
                    Proof.that(chat.getVisibleDialog() instanceof StickersAlert, "View pack in this menu opens the pack", chat.getVisibleDialog());
                    chat.dismissCurrentDialog();
                })
                .then(700, () -> greeting(chat).performClick())
                .then(700, () -> Proof.tap(send))
                .then(1000, () -> {
                    Proof.that(stickers(chat) == 1, "Send in this menu sends it once", stickers(chat));
                    SendConfirm.media(chat, gif(), null, null, (notify, date, repeat) -> { });
                })
                .then(600, () -> {
                    Proof.that(Proof.screen().contains(getString(R.string.SendGifPreview)), "a GIF has its menu with Send after half a second", Proof.screen());
                    ContentPreviewViewer.getInstance().closeWithMenu();
                    SendConfirm.kinds.set(63 - 1);
                })
                .then(700, () -> greeting(chat).performClick())
                .then(700, () -> {
                    Proof.that(stickers(chat) == 2, "without the question one tap sends the greeting, as in Telegram", stickers(chat));
                    SendConfirm.kinds.set(63);
                    chat.presentFragment(with(PEOPLE + 6));
                    Proof.that(!SendConfirm.call(chat.getCurrentUser(), false, () -> { }), "a call that comes while a page slides in starts, it is not lost", "asked");
                    SendConfirm.kinds.reset(account);
                })
                .run();
    }

    private static ChatActivity with(long person) {
        final Bundle args = new Bundle();
        args.putLong("user_id", person);
        return new ChatActivity(args);
    }

    private static View greeting(ChatActivity chat) throws Exception {
        return ((ChatGreetingsView) SaveTest.field(chat, "greetingsViewContainer")).stickerToSendView;
    }

    private static int stickers(ChatActivity chat) {
        int found = 0;
        for (MessageObject m : chat.messages) if (m.getId() < 0 && m.isSticker()) found++;
        return found;
    }

    private static TLRPC.Document sticker() {
        final TLRPC.TL_documentAttributeSticker about = new TLRPC.TL_documentAttributeSticker();
        about.alt = "\uD83D\uDC4B";
        about.stickerset = new TLGen_InputStickerSet_inputStickerSetID();
        about.stickerset.id = about.stickerset.access_hash = 1;
        return document("image/webp", about);
    }

    private static TLRPC.Document gif() {
        return document("image/gif", new TLRPC.TL_documentAttributeAnimated());
    }

    private static TLRPC.Document document(String kind, TLRPC.DocumentAttribute about) {
        final TLRPC.TL_document document = new TLRPC.TL_document();
        document.id = PEOPLE + kind.length();
        document.access_hash = 1;
        document.file_reference = new byte[0];
        document.mime_type = kind;
        document.size = 1000;
        document.dc_id = 2;
        document.attributes.add(about);
        return document;
    }

    /** Videos are off in every preset. */
    public static String load(int account) {
        final DownloadController rules = DownloadController.getInstance(account);
        final DownloadController.Preset[] presets = {rules.lowPreset, rules.mediumPreset, rules.highPreset, rules.mobilePreset, rules.wifiPreset, rules.roamingPreset};
        final int[][] before = new int[presets.length][];
        for (int i = 0; i < presets.length; i++) {
            before[i] = presets[i].mask.clone();
            for (int k = 0; k < 4; k++) presets[i].mask[k] &= ~DownloadController.AUTODOWNLOAD_TYPE_VIDEO;
        }
        final MessageObject round = video(account, true, 400_000), plain = video(account, false, 400_000), large = video(account, true, 1_900_000_000);
        MediaHabits.loadRound.set(0);
        Proof.that(loads(rules, round) == 0, "videos are off: a round one stays where it is", loads(rules, round));
        MediaHabits.loadRound.set(1);
        Proof.that(loads(rules, round) == 3, "with the switch it loads by itself", loads(rules, round));
        Proof.that(loads(rules, plain) == 0, "an ordinary video does not", loads(rules, plain));
        Proof.that(loads(rules, large) == 0, "nor a round one over the limit of size", loads(rules, large));
        for (int i = 0; i < presets.length; i++) System.arraycopy(before[i], 0, presets[i].mask, 0, 4);
        MediaHabits.loadRound.set(0);
        return "load finished";
    }

    /** How many of Telegram's three ways to ask say yes. */
    private static int loads(DownloadController rules, MessageObject message) {
        return Math.min(1, rules.canDownloadMedia(message.messageOwner)) + Math.min(1, rules.canDownloadMediaType(message)) + Math.min(1, rules.canDownloadMediaType(message, message.getSize()));
    }

    private static MessageObject video(int account, boolean round, long size) {
        final TLRPC.Message m = TestReceiver.message(account, 60).messageOwner;
        final TLRPC.TL_documentAttributeVideo video = new TLRPC.TL_documentAttributeVideo();
        video.w = video.h = 384;
        video.duration = 12;
        video.round_message = round;
        m.media.document.attributes.clear();
        m.media.document.attributes.add(video);
        m.media.document.mime_type = "video/mp4";
        m.media.document.size = size;
        return new MessageObject(account, m, false, false);
    }
}
