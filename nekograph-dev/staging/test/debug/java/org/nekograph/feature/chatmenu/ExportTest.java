package org.nekograph.feature.chatmenu;

import static org.telegram.messenger.LocaleController.getString;

import android.provider.MediaStore;

import org.nekograph.Proof;
import org.nekograph.feature.download.SaveTest;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.LaunchActivity;

import java.io.File;
import java.io.FileWriter;
import java.io.StringWriter;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.file.Files;

/** A page with every style, crossing styles, a hostile text and a link that must not run. */
public final class ExportTest {

    public static void ask(BaseFragment page, long dialog) {
        ChatExport.ask(page, dialog);
    }

    public static String write(int account) {
        final File file = new File(ApplicationLoader.applicationContext.getCacheDir(), "export.html");
        try (FileWriter out = new FileWriter(file)) {
            final ChatHtml html = new ChatHtml(account, out, "Test <chat> & \"more\"");
            html.add(message(1, "Bold and italic cross here", entity(new TLRPC.TL_messageEntityBold(), 0, 15), entity(new TLRPC.TL_messageEntityItalic(), 9, 12)));
            html.add(message(2, "<script>alert(1)</script> & done"));
            final TLRPC.MessageEntity link = entity(new TLRPC.TL_messageEntityTextUrl(), 0, 5);
            link.url = "javascript:alert(1)";
            html.add(message(3, "Click example.com", link, entity(new TLRPC.TL_messageEntityUrl(), 6, 11)));
            final TLRPC.Message secret = message(4, "SECRET");
            secret.noforwards = true;
            secret.reply_to = new TLRPC.TL_messageReplyHeader();
            secret.reply_to.reply_to_msg_id = 1;
            html.add(secret);
            html.add(message(5, "Code\nand spoiler", entity(new TLRPC.TL_messageEntityPre(), 0, 4), entity(new TLRPC.TL_messageEntitySpoiler(), 9, 7)));
            html.end();
            return "export " + html.count;
        } catch (Exception e) {
            return "export failed " + e;
        }
    }

    /** The end of an export: its page was closed meanwhile, and one whose file is gone. */
    public static String run(int account) {
        final File[] file = {null};
        final int[] stored = {0};
        return new Proof("export")
                .then(0, () -> file[0] = end(account, new BaseFragment() {
                }, true))
                .until(5000, () -> !file[0].exists())
                .then(300, () -> {
                    stored[0] = ApplicationLoader.applicationContext.getContentResolver().delete(MediaStore.Downloads.EXTERNAL_CONTENT_URI, "_display_name = ?", new String[]{file[0].getName()});
                    Proof.that(stored[0] == 1 && !file[0].exists(), "an export is in the downloads also when its page was closed, and nothing of it stays in the app", stored[0] + ", " + file[0].exists());
                    end(account, LaunchActivity.getLastFragment(), false);
                })
                .until(5000, () -> Proof.note().contains(getString(R.string.NekoExportFailed)))
                .then(0, () -> Proof.that(Proof.note().contains(getString(R.string.NekoExportFailed)), "one that cannot be written says so", Proof.note()))
                .run();
    }

    private static File end(int account, BaseFragment page, boolean written) throws Exception {
        final Constructor<ChatExport> make = ChatExport.class.getDeclaredConstructor(BaseFragment.class, long.class);
        make.setAccessible(true);
        final ChatExport export = make.newInstance(page, 880000001L);
        final File file = (File) SaveTest.field(export, "file");
        file.delete();
        if (written) Files.write(file.toPath(), new byte[]{1, 2, 3});
        Proof.put(export, "html", new ChatHtml(account, new StringWriter(), "Made up"));
        final Method end = ChatExport.class.getDeclaredMethod("end", boolean.class);
        end.setAccessible(true);
        end.invoke(export, true);
        return file;
    }

    private static TLRPC.MessageEntity entity(TLRPC.MessageEntity e, int offset, int length) {
        e.offset = offset;
        e.length = length;
        return e;
    }

    private static TLRPC.Message message(int id, String text, TLRPC.MessageEntity... entities) {
        final TLRPC.TL_message m = new TLRPC.TL_message();
        m.id = id;
        m.date = 1766600000 + id * 60;
        m.message = text;
        m.dialog_id = 880000001;
        m.peer_id = new TLGen_Peer_peerUser();
        m.peer_id.user_id = 880000001;
        m.from_id = m.peer_id;
        m.media = new TLRPC.TL_messageMediaEmpty();
        for (TLRPC.MessageEntity e : entities) m.entities.add(e);
        return m;
    }
}
