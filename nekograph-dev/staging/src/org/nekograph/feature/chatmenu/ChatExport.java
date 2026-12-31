package org.nekograph.feature.chatmenu;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.core.ServerMessages;
import org.nekograph.core.Texts;
import org.nekograph.design.Ask;
import org.nekograph.design.ChatFace;
import org.nekograph.design.Progress;
import org.nekograph.feature.download.FileSave;
import org.nekograph.feature.download.MediaFile;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Saves the texts of a whole chat as a page in the downloads of the phone. */
final class ChatExport {

    private static final int DOWNLOADS = 2;

    private final BaseFragment page;
    private final long dialog;
    /** The chat; before it the group it was until it became a supergroup. */
    private final ArrayDeque<Long> parts = new ArrayDeque<>();
    private final File file;
    private final Progress progress;
    private Writer out;
    private ChatHtml html;

    private ChatExport(BaseFragment page, long dialog) {
        this.page = page;
        this.dialog = dialog;
        final String name = ChatFace.name(page.getCurrentAccount(), dialog).toString().replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
        file = new File(AndroidUtilities.getCacheDir(), Texts.head(name, 60) + " " + new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()) + ".html");
        progress = new Progress(page);
    }

    static boolean fits(int account, long dialog) {
        return !DialogObject.isEncryptedDialog(dialog) && !MessagesController.getInstance(account).isPeerNoForwards(dialog);
    }

    static void ask(BaseFragment page, long dialog) {
        Ask.confirm(page, getString(R.string.NekoExport), getString(R.string.NekoExportInfo), getString(R.string.Save), false, () -> FileSave.whenAllowed(() -> new ChatExport(page, dialog).start()));
    }

    private void start() {
        progress.say(getString(R.string.Loading));
        try {
            out = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8));
            html = new ChatHtml(page.getCurrentAccount(), out, ChatFace.name(page.getCurrentAccount(), dialog));
        } catch (IOException e) {
            FileLog.e(e);
            end(false);
            return;
        }
        final int account = page.getCurrentAccount();
        final MessagesController controller = MessagesController.getInstance(account);
        final TLGen_ChatFull known = controller.getChatFull(-dialog);
        if (known != null || !ChatObject.isChannel(-dialog, account)) {
            begin(known);
            return;
        }
        final TLMethod_channels_getFullChannel ask = new TLMethod_channels_getFullChannel();
        ask.channel = controller.getInputChannel(-dialog);
        ConnectionsManager.getInstance(account).sendRequest(ask, (response, error) -> AndroidUtilities.runOnUIThread(() -> begin(response instanceof TLGen_messages_ChatFull ? ((TLGen_messages_ChatFull) response).full_chat : null)));
    }

    private void begin(TLGen_ChatFull info) {
        if (info != null && info.migrated_from_chat_id != 0) parts.add(-info.migrated_from_chat_id);
        parts.add(dialog);
        next(1);
    }

    /** The page of messages from this one on. */
    private void next(int from) {
        final long part = parts.element();
        final TLMethod_messages_getHistory history = ServerMessages.all(page.getCurrentAccount(), part, from, 100);
        history.add_offset = -history.limit;
        ServerMessages.load(page.getCurrentAccount(), part, history, 0, got -> {
            if (progress.stopped) end(false);
            else if (got.messages.isEmpty()) endPart();
            else Utilities.globalQueue.postRunnable(() -> write(got.messages, from));
        }, error -> {
            // who came later may not read what was before
            if (parts.size() > 1 && from == 1 && !progress.stopped) endPart();
            else end(false);
        });
    }

    private void endPart() {
        parts.remove();
        if (parts.isEmpty()) end(html.count > 0);
        else next(1);
    }

    private void write(List<TLRPC.Message> newestFirst, int from) {
        try {
            html.part = parts.size() > 1 ? 'o' : 'm';
            for (int i = newestFirst.size() - 1; i >= 0; i--) if (newestFirst.get(i).id >= from) html.add(newestFirst.get(i));
            final int last = newestFirst.get(0).id;
            AndroidUtilities.runOnUIThread(() -> {
                if (progress.stopped) {
                    end(false);
                } else if (last < from) {
                    endPart();
                } else {
                    progress.say(formatString(R.string.NekoExportCount, html.count));
                    next(last + 1);
                }
            });
        } catch (Exception e) {
            FileLog.e(e);
            AndroidUtilities.runOnUIThread(() -> end(false));
        }
    }

    private void end(boolean whole) {
        progress.hide();
        boolean saved = whole;
        try {
            if (html != null) html.end();
            if (out != null) out.close();
        } catch (IOException e) {
            FileLog.e(e);
            saved = false;
        }
        if (saved) {
            MediaFile.disk.postRunnable(() -> {
                final boolean written = FileSave.save(DOWNLOADS, file, file.getName()) != null;
                file.delete();
                AndroidUtilities.runOnUIThread(() -> {
                    if (!written) failed();
                    else if (page.getParentActivity() != null) BulletinFactory.of(page).createSimpleBulletin(R.raw.contact_check, formatString(R.string.NekoExportDone, html.count)).show();
                });
            });
            return;
        }
        file.delete();
        if (!progress.stopped) failed();
    }

    private void failed() {
        if (page.getParentActivity() != null) BulletinFactory.of(page).createErrorBulletin(getString(R.string.NekoExportFailed)).show();
    }
}
