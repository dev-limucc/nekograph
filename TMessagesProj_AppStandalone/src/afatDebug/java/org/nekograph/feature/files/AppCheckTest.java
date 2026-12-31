package org.nekograph.feature.files;

import android.Manifest;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.view.View;

import org.nekograph.QuestionsTest;
import org.nekograph.TestReceiver;
import org.nekograph.core.ChatFlags;
import org.nekograph.feature.links.KnownNames;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DownloadController;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.LaunchActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

/** App files, and what the app check has to say about their names, about what is in them and about who sent them. */
public final class AppCheckTest {

    private static final String[] HIGH = {"Rasmlar.apk", "rasm.apk", "Rasm_2025.apk", "photo.jpg.apk", "photo.jpg .apk", "hujjat.pdf .apk", "Video.MP4.apk", "film.mkv.xapk", "photo.apk", "Photo.APK", "Foto 1.apk", "foto_uz.apk", "Photos (3).apk",
            "IMG_20251226.apk", "IMG-20251226-WA0001.apk", "VID-20251226-WA0001.apk", "photo_2025-12-26_10-11-12.apk", "Screenshot_20251226.apk", "Видео.apk", "Фото 2025.apk", "Мои фото.apk", "bizning rasmlar.apk", "Bu siz rasmdami.apk", "Sizning rasmingiz.apk", "this is your photo.apk", "Посылка.apk", "Sud povestkasi.apk", "Qarzdorlik 2025.apk", "video.apk", "PDF.apk", "To'y taklifnoma.apk",
            "Rasmlarim.apk", "Fotolarim.apk", "Fotolaringiz.apk", "Fotomiz.apk", "Fotoda siz.apk", "Fotosurat.apk", "Videolarim.apk", "Videongiz.apk", "Videoda siz.apk", "Фотоларим.apk", "Видеоларим.apk",
            "Yangi yil tabrigi.apk", "Bayram tabrigi.apk", "Байрам табриги.apk", "Click to'lov.apk", "Click chek.apk", "Click login.apk", "Click yangi versiya.apk", "Click yangilanish.apk", "Click update.apk",
            "Taklifnoma_2025.apk", "Sovg'a.apk", "Sovg\u02bbalar.apk", "sovga.apk", "Yutuq.apk", "Yutug'ingiz.apk", "Aksiya.apk", "Jarima.apk", "YHXBB jarima 2025.apk", "Shtraf.apk", "Штраф ГАИ.apk", "Sud qarori.apk", "Sud_qarori_2025.apk", "Постановление суда.apk", "Приглашение.apk", "Подарок.apk", "Tabriknoma.apk", "Hujjat.apk", "gift.apk",
            "Telegram Premium.apk", "TelegramPremium.apk", "telegram_gift.apk", "Te1egram.apk", "Te\u0301legram.apk", "Click.apk", "click-pay.apk", "ClickUz.apk", "Click bonus.apk", "Payme bonus.apk", "Payme.apk", "payme_uz_2025.apk", "\u0420\u0430\u0443me.apk", "UzumBank.apk", "Uzum Nasiya.apk", "Humo karta.apk",
            "my gov.apk", "MyGov.apk", "Soliq.apk", "Hamkorbank.apk", "Davr Bank.apk", "Ipak Yo'li.apk", "WhatsApp.apk", "com.whatsapp.apk", "Instagram Pro.apk", "photo\u202egpj.apk"};
    private static final String[] MEDIUM = {"Photo editor.apk", "Video downloader.apk", "PDF reader.apk", "Image to PDF.apk", "Picture in Picture.apk", "Maktab rasmlari.apk", "Фото на документы.apk", "это ты на фото.apk", "Spotify Premium.apk", "Files.apk", "doc.apk", "Wedding invitation.apk", "Gift shop.apk", "Bonus Card Wallet.apk", "x.photo.maker.apk", "Videoni ko'ring.apk"};
    private static final String[] NONE = {"Nekograph-1.0.apk", "app-release.apk", "base.apk", "x.xapk", "payment.apk", "Payment Terminal.apk", "humor.apk", "Auto Click.apk", "AutoClicker.apk", "clickhouse.apk", "Termux.apk", "1.apk", "MP3.apk", "WinRAR.apk", "Google Docs.apk", "Brawl Stars.apk", "Rasmiy.apk",
            "Rasmiy ilova.apk", "MyTaxi.apk", "Yandex Go.apk", "VLC-Android-3.5.apk", "NewPipe_v0.27.apk", "Uzumaki.apk", "Minecraft PE 1.21.apks", "Photoshop.apk", "Videoder.apk", "Toyota.apk", "F-Droid.apk", "Kundalik.apk", "Qarorgoh.apk", "Videolan.apk", "Fotor.apk"};

    private static final long CONTACT = 880_000_001L, STRANGER = 880_000_006L, ROBOT = 880_000_009L;

    /** In the order of the chat, so the last ones are on the screen. */
    private static final Sent[] SENT = {
            new Sent("photo.jpg.apk", CONTACT, null, "High risk", "pretends to be a photo"),
            new Sent("click-pay.apk", CONTACT, null, "High risk", "uses the name Click"),
            new Sent("Wallet.apk", CONTACT, "Payme", "High risk", "uses the name Payme"),
            new Sent("Update.apk", CONTACT, "Update", "High risk", "control the whole screen", "login codes").can(Manifest.permission.BIND_ACCESSIBILITY_SERVICE, Manifest.permission.READ_SMS),
            new Sent("Book.apk", CONTACT, "Book", "Be careful", "make or answer calls", "read your contacts", "remove other apps").can(null, Manifest.permission.READ_CONTACTS, Manifest.permission.ANSWER_PHONE_CALLS, Manifest.permission.REQUEST_DELETE_PACKAGES),
            new Sent("Photo editor.apk", CONTACT, "Photo editor", "Be careful", "Fakes often have such a name"),
            new Sent("Weather.apk", STRANGER, "Weather", "Be careful", "not in your contacts", "sent in a group"),
            new Sent("Radio.apk", ROBOT, "Radio", "Be careful", "a bot sent it", "forwarded from somebody else"),
            new Sent("Calculator.apk", CONTACT, "Calculator", "No warning signs", "sent in a group"),
            new Sent("x.xapk", CONTACT, null, "Be careful", "Android cannot read"),
            new Sent("Rasmlar.apk", CONTACT, null, "High risk", "Its name is bait", "Delete file")};

    /** An app file in a chat, and what the question has to say about it. */
    private static final class Sent {
        final String name, label;
        final long from;
        final String[] says;
        String guard;
        String[] rights = {};

        /** @param label what the app calls itself; null: Android cannot read the file */
        Sent(String name, long from, String label, String... says) {
            this.name = name;
            this.from = from;
            this.label = label;
            this.says = says;
        }

        Sent can(String guard, String... rights) {
            this.guard = guard;
            this.rights = rights;
            return this;
        }

        void write(File to) throws IOException {
            if (label != null) {
                MadeApp.write(to, "org.made.app", label, guard, rights);
                return;
            }
            try (FileOutputStream out = new FileOutputStream(to)) {
                out.write("not an app".getBytes(StandardCharsets.UTF_8));
            }
        }
    }

    private AppCheckTest() {
    }

    public static String names() {
        final StringBuilder wrong = new StringBuilder();
        int n = 0;
        final String[][] all = {NONE, MEDIUM, HIGH};
        for (int risk = 0; risk < all.length; risk++) for (String name : all[risk]) if (risk(name) != risk && ++n > 0) wrong.append(" | ").append(name).append(' ').append(risk(name)).append(" not ").append(risk);
        for (String name : new String[]{"photo.jpg", "apk", "photo.apk.zip", "report.pdf", "", null}) if (AppName.isApp(name, "image/jpeg") && ++n > 0) wrong.append(" | ").append(name).append(" is no app");
        for (String name : new String[]{".apk", "photo.APK ", "x.apks", "x.xapk", "x.apkm"}) if (!AppName.isApp(name, null) && ++n > 0) wrong.append(" | ").append(name).append(" is an app");
        if (!AppName.isApp("photo.bin", AppName.PACKAGE) && ++n > 0) wrong.append(" | the mime type says nothing");
        return "names " + (HIGH.length + MEDIUM.length + NONE.length) + " wrong " + n + wrong;
    }

    private static int risk(String name) {
        final int trap = AppName.trap(name);
        return KnownNames.in(name) != null || trap != 0 && trap != R.string.NekoAppNameMedia ? 2 : trap != 0 ? 1 : 0;
    }

    private static TLRPC.Message message(int account, long dialog, int i) {
        final Sent sent = SENT[i];
        final int above = SENT.length - 1 - i;
        final TLRPC.Message m = TestReceiver.message(account, QuestionsTest.LAST - above).messageOwner;
        m.date = 1766600000 - above * 60;
        m.dialog_id = dialog;
        m.peer_id = MessagesController.getInstance(account).getPeer(dialog);
        m.from_id = MessagesController.getInstance(account).getPeer(sent.from);
        if (sent.from == ROBOT) {
            m.fwd_from = new TLGen_MessageFwdHeader_messageFwdHeader();
            m.fwd_from.flags = 1;
            m.fwd_from.from_id = MessagesController.getInstance(account).getPeer(STRANGER);
            m.fwd_from.date = m.date;
            m.flags |= TLRPC.MESSAGE_FLAG_FWD;
        }
        final TLRPC.Document document = m.media.document;
        document.id = 780000 + i;
        document.size = 4096;
        document.mime_type = sent.name.endsWith(".apk") ? AppName.PACKAGE : "application/octet-stream";
        document.attributes.get(0).file_name = sent.name;
        return m;
    }

    /** The newest messages of a chat become app files that are on the phone. */
    public static void fill(int account, long dialog) throws Exception {
        final TLGen_messages_Messages_messages list = new TLGen_messages_Messages_messages();
        for (int i = 0; i < SENT.length; i++) {
            final TLRPC.Message m = message(account, dialog, i);
            SENT[i].write(FileLoader.getInstance(account).getPathToMessage(m));
            list.messages.add(0, m);
        }
        MessagesStorage.getInstance(account).putMessages(list, dialog, -1, 0, false, 0, 0);
    }

    /** Opens each as the lists do, and every second one as the photo viewer does, which has no page. Then one with two quick taps, and an app of this phone with a bad name. */
    public static String open(int account, long dialog) {
        final QuestionsTest test = new QuestionsTest();
        for (int i = 0; i < SENT.length; i++) {
            final MessageObject m = new MessageObject(account, message(account, dialog, i), false, false);
            final BaseFragment page = i % 2 == 0 ? LaunchActivity.getLastFragment() : null;
            test.add(() -> AndroidUtilities.openDocument(m, LaunchActivity.instance, page), SENT[i].says);
        }
        final MessageObject twice = new MessageObject(account, message(account, dialog, 0), false, false);
        test.add(() -> {
            for (int i = 0; i < 2; i++) AndroidUtilities.openDocument(twice, LaunchActivity.instance, LaunchActivity.getLastFragment());
        }, SENT[0].says);
        final File own = installed();
        test.add(() -> AndroidUtilities.openForView(own, "Click.apk", AppName.PACKAGE, LaunchActivity.instance, null, false), "No warning signs", "Replaces the installed version");
        return test.run();
    }

    /** The smallest app that Android shows us only because the manifest asks for it: the apps of the system itself are always seen. */
    private static File installed() {
        final PackageManager pm = ApplicationLoader.applicationContext.getPackageManager();
        File smallest = null;
        for (ResolveInfo found : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
            final ApplicationInfo app = found.activityInfo.applicationInfo;
            final File file = new File(app.sourceDir);
            if (app.packageName.equals(ApplicationLoader.getApplicationId()) || pm.checkSignatures("android", app.packageName) == PackageManager.SIGNATURE_MATCH) continue;
            if (smallest == null || file.length() < smallest.length()) smallest = file;
        }
        return smallest;
    }

    /** Whether a file of the chat on the screen is on the phone, and whether its bubble shows the arrow that loads it. */
    public static String state(int account, String name) throws Exception {
        final ChatActivity chat = (ChatActivity) LaunchActivity.getLastFragment();
        final RecyclerListView rows = chat.getChatListView();
        String state = "";
        for (int i = 0; i < SENT.length; i++) {
            if (SENT[i].name.equals(name)) state = "file=" + FileLoader.getInstance(account).getPathToMessage(message(account, chat.getDialogId(), i)).exists();
        }
        final Field button = ChatMessageCell.class.getDeclaredField("buttonState");
        button.setAccessible(true);
        for (int i = 0; i < rows.getChildCount(); i++) {
            final View row = rows.getChildAt(i);
            if (row instanceof ChatMessageCell && name.equals(((ChatMessageCell) row).getMessageObject().getDocumentName())) state += " arrow=" + (button.getInt(row) == 0);
        }
        return state;
    }

    /** What loads by itself: by the rule of this chat, for a bubble, for a new message. */
    public static String loads(int account, long dialog) {
        final TLRPC.Message app = message(account, dialog, 0), other = message(account, dialog, 0);
        other.media.document.mime_type = "application/pdf";
        other.media.document.attributes.get(0).file_name = "Report.pdf";
        ChatFlags.put(account, Collections.singleton(dialog), ChatFlags.DOWNLOADS, 1 << 4 << ChatFlags.DOWNLOADS_SHIFT);
        final String checked = loads(account, app);
        AppCheck.on.set(0);
        final String unchecked = loads(account, app), document = loads(account, other);
        AppCheck.on.set(1);
        ChatFlags.put(account, Collections.singleton(dialog), ChatFlags.DOWNLOADS, 0);
        return "app " + checked + " unchecked " + unchecked + " document " + document;
    }

    private static String loads(int account, TLRPC.Message message) {
        final DownloadController loads = DownloadController.getInstance(account);
        final MessageObject m = new MessageObject(account, message, false, false);
        return (loads.canDownloadMedia(m) ? "1" : "0") + loads.canDownloadMediaType(m) + loads.canDownloadMedia(message);
    }
}
