package org.nekograph.feature.message;

import org.nekograph.Check;
import org.nekograph.TestReceiver;
import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ChatActivity;

import java.util.ArrayList;
import java.util.List;

/** Hidden entries of the message menu. Telegram has one entry for music and other files and one for languages and themes, here they are two each. */
public final class MessageMenuTest {

    private static final int SAVE = ChatActivity.OPTION_SAVE_TO_DOWNLOADS_OR_MUSIC, APPLY = ChatActivity.OPTION_APPLY_LOCALIZATION_OR_THEME, DELETE = ChatActivity.OPTION_DELETE;

    private MessageMenuTest() {
    }

    public static void hidden(int account, ChatActivity chat) {
        final MessageObject song = file(account, 1, "song.mp3"), notes = file(account, 2, "notes.pdf"), language = file(account, 3, "uz.xml"), theme = file(account, 4, "night.attheme");
        for (String[] one : new String[][]{
                {"", "song notes language theme delete", "nothing is hidden"},
                {"-music", "notes language theme delete", "without 'Save to music' other files can still be saved"},
                {"-save", "language theme delete", "who hid the one entry for both of them has neither"},
                {"-language", "song notes theme delete", "without 'Apply localization file' a theme can still be applied"},
                {"-apply", "song notes delete", "who hid the one entry for both of them has neither"},
                {"-delete", "song notes language theme delete", "'Delete' cannot be hidden"}}) {
            MessageMenu.ITEMS.setting.setText(account, one[0]);
            final String now = (has(chat, song, SAVE, SAVE) ? "song " : "") + (has(chat, notes, SAVE, SAVE) ? "notes " : "") + (has(chat, language, APPLY, APPLY) ? "language " : "")
                    + (has(chat, theme, APPLY, APPLY) ? "theme " : "") + (has(chat, notes, SAVE, DELETE) ? "delete" : "");
            Check.same("message menu: " + one[2], one[1], now.trim());
        }
        MessageMenu.ITEMS.setting.setText(account, "");
    }

    private static MessageObject file(int account, int id, String name) {
        final MessageObject m = TestReceiver.message(account, id);
        final TLRPC.Document document = m.getDocument();
        document.mime_type = name.endsWith("mp3") ? "audio/mpeg" : "application/octet-stream";
        document.attributes.get(0).file_name = name;
        if (name.endsWith("mp3")) {
            final TLRPC.TL_documentAttributeAudio song = new TLRPC.TL_documentAttributeAudio();
            song.title = "Song";
            song.performer = "Band";
            document.attributes.add(song);
        }
        return m;
    }

    /** Is the wanted one there, when Telegram offers this one and 'Delete'? */
    private static boolean has(ChatActivity chat, MessageObject m, int offered, int wanted) {
        final List<Integer> options = new ArrayList<>(List.of(offered, DELETE)), icons = new ArrayList<>(options);
        MessageMenu.fill(chat, m, null, icons, new ArrayList<>(List.of("", "")), options);
        return options.contains(wanted);
    }
}
