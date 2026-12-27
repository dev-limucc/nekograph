package org.nekograph.feature.chatlist;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.feature.lock.ChatLockTest;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.LaunchActivity;

/** Which chat is remembered and which start leads into it. An account is logged in and has the made-up chat list. */
public final class LastChatTest {

    private static final long PERSON = 880_000_001L, GROUP = -990_007L, OTHER = -990_015L;
    private static final String KEY = "neko_last_chat";

    private LastChatTest() {
    }

    public static String run(int account) {
        LastChat.on.set(1);
        return new Proof("last")
                .then(0, () -> TestReceiver.open(account, GROUP))
                .then(2000, () -> {
                    Proof.that(last(account) == GROUP, "the chat on the screen is remembered", last(account));
                    memory(account, Proof.chat());
                    starts(account);
                    remember(account, GROUP);
                })
                .run();
    }

    private static void memory(int account, ChatActivity chat) {
        final TLRPC.Chat group = chat.getCurrentChat();
        remember(account, PERSON);
        group.forum = true;
        LastChat.seen(chat);
        Proof.that(last(account) == PERSON, "not a group with topics", last(account));
        group.forum = false;
        group.left = true;
        LastChat.seen(chat);
        Proof.that(last(account) == PERSON, "not a group one is not in", last(account));
        group.left = false;
        ChatLockTest.lock(account, GROUP, true);
        LastChat.seen(chat);
        Proof.that(last(account) == PERSON, "not a locked chat", last(account));
        ChatLockTest.lock(account, GROUP, false);
        LastChat.seen(chat);
        Proof.that(last(account) == GROUP, "the same group without all that is remembered", last(account));
        remember(account, OTHER);
        MessagesController.getInstance(account).deleteDialog(OTHER, 1);
        Proof.that(last(account) == OTHER, "a chat whose history was cleared stays", last(account));
        MessagesController.getInstance(account).deleteDialog(OTHER, 0);
        Proof.that(last(account) == 0, "a deleted one is forgotten", last(account));
        stays(account, icon(), null, "nothing is remembered: the list");
    }

    private static void starts(int account) {
        remember(account, GROUP);
        final Intent group = icon();
        LastChat.lead(account, group, null);
        Proof.that("com.tmessages.openchat".equals(group.getAction()) && group.getLongExtra("chatId", 0) == -GROUP, "the icon leads into the group", group.toUri(0));
        remember(account, PERSON);
        final Intent person = icon();
        LastChat.lead(account, person, null);
        Proof.that("com.tmessages.openchat".equals(person.getAction()) && person.getLongExtra("userId", 0) == PERSON, "and into the chat with a person", person.toUri(0));
        stays(account, icon(), new Bundle(), "a window that comes back keeps its pages");
        stays(account, icon().setData(Uri.parse("tg://settings")), null, "a link wins");
        stays(account, new Intent("com.tmessages.openchat5").putExtra("chatId", 5L), null, "a notification or a shortcut wins");
        stays(account, new Intent(Intent.ACTION_MAIN), null, "a start by another app is not one from the icon");
        ChatLockTest.lock(account, PERSON, true);
        stays(account, icon(), null, "a chat that was locked since then stays closed");
        ChatLockTest.lock(account, PERSON, false);
        LastChat.on.set(0);
        stays(account, icon(), null, "switched off: the list");
        LastChat.on.set(1);
    }

    private static Intent icon() {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
    }

    private static void stays(int account, Intent start, Bundle saved, String what) {
        final String before = start.toUri(0);
        LastChat.lead(account, start, saved);
        Proof.that(before.equals(start.toUri(0)), what, start.toUri(0));
    }

    private static long last(int account) {
        return MessagesController.getNotificationsSettings(account).getLong(KEY, 0);
    }

    private static void remember(int account, long dialog) {
        MessagesController.getNotificationsSettings(account).edit().putLong(KEY, dialog).apply();
    }

    public static String lock(int account) {
        ChatLockTest.lock(account, GROUP, true);
        return "locked " + last(account);
    }

    /** The page in front and how many there are. */
    public static String front() {
        final BaseFragment page = LaunchActivity.getLastFragment();
        return "front " + (page instanceof ChatActivity ? ((ChatActivity) page).getDialogId() : page.getClass().getSimpleName()) + " of " + page.getParentLayout().getFragmentStack().size();
    }
}
