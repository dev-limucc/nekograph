package org.nekograph.feature.ai;

import org.telegram.ui.ActionBar.BaseFragment;

import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/** Debug build only. Makes AI chats without asking the AI, and tells which ones the phone shows. */
public final class AiChatsTest {

    private AiChatsTest() {
    }

    /** dialog = the chat that its first text is from, 0: none. */
    public static void create(int account, String title, long dialog) {
        AiChats.create(account, title, dialog);
    }

    /** The newest first. Not from the UI thread. */
    public static List<String> titles(int account) throws InterruptedException {
        final BlockingQueue<List<String>> answer = new ArrayBlockingQueue<>(1);
        AiChats.list(account, chats -> answer.add(chats.stream().map(chat -> chat.title).collect(Collectors.toList())));
        return answer.poll(5, TimeUnit.SECONDS);
    }

    public static BaseFragment page(int account, long dialog) {
        return new AiChatPage(AiChats.create(account, "Question", dialog));
    }

    public static void clear() {
        AiChats.deleteAll();
    }
}
