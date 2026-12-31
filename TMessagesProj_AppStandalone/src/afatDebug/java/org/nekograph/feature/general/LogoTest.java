package org.nekograph.feature.general;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.QRCodeBottomSheet;
import org.telegram.ui.Components.TermsOfServiceView;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.QrShare.QrShareActivity;

import java.util.ArrayList;
import java.util.Collections;

/** The places with the logo that no address opens, for the pictures of tools/logo_test.sh. */
public final class LogoTest {

    private static final long PERSON = 880_000_001L;

    private static View terms;

    private LogoTest() {
    }

    /** place: 0 the sheet of an invitation, 1 the page of a person's code, 2 the terms, 3 closes them, 4 a message comes while the app is not on the screen, 5 the name of the app in sentences about it, 6 the button of a message that only a newer version knows */
    public static String run(int account, int place) {
        if (place == 4) {
            final NotificationsController news = NotificationsController.getInstance(account);
            news.processNewMessages(new ArrayList<>(Collections.singletonList(note(account))), true, false, null);
            news.showNotifications();
            return "logo notification";
        }
        if (place == 5) return names();
        if (place == 6) return update(account);
        final BaseFragment page = LaunchActivity.getLastFragment();
        final Activity activity = page.getParentActivity();
        if (place == 0) {
            final QRCodeBottomSheet sheet = new QRCodeBottomSheet(activity, getString(R.string.InviteByQRCode), "https://t.me/+made_up_by_a_test", getString(R.string.QRCodeLinkHelpGroup), false);
            sheet.setCenterAnimation(R.raw.qr_code_logo);
            sheet.show();
            return "logo invitation";
        }
        if (place == 1) {
            final Bundle args = new Bundle();
            args.putLong("user_id", PERSON);
            return "logo person " + page.presentFragment(new QrShareActivity(args));
        }
        if (place == 2) {
            final TLGen_help_TermsOfService text = new TLGen_help_TermsOfService();
            text.id = new TLGen_DataJSON();
            text.id.data = "";
            text.text = "Made up by a test.";
            final TermsOfServiceView view = new TermsOfServiceView(activity);
            ((ViewGroup) activity.findViewById(android.R.id.content)).addView(view);
            view.show(account, text);
            terms = view;
            return "logo terms";
        }
        ((ViewGroup) terms.getParent()).removeView(terms);
        terms = null;
        return "logo closed";
    }

    private static String names() {
        return new Proof("logo").then(0, () -> {
            final int[] ours = {R.string.UnlockToUse, R.string.PermissionNoCameraWithHint, R.string.NotificationHiddenName, R.string.SecretChatName, R.string.NoChats, R.string.StorageUsageTelegram, R.string.UnsupportedMedia2};
            for (int text : ours) Check.same("the app has its own name in \"" + getString(text).replace('\n', ' ') + "\"", "true false", getString(text).contains("Nekograph") + " " + getString(text).contains("Telegram"));
            Check.same("a sentence with a number too", "Nekograph for Android 1", formatString(R.string.TelegramVersion, "1"));
            for (int text : new int[]{R.string.TelegramPremium, R.string.BlockUserAlert}) Check.same("the network keeps its name in \"" + getString(text) + "\"", true, getString(text).contains("Telegram"));
        }).run();
    }

    private static String update(int account) {
        return new Proof("logo")
                .then(0, () -> LaunchActivity.instance.checkAppUpdate(true, null))
                .then(900, () -> Check.same("\"Update\" says that there is none by itself", true, Proof.screen().contains(getString(R.string.NekoNoUpdate))))
                .then(0, () -> Check.same("and Telegram is not asked for the official app", null, Proof.asked(account, TLMethod_help_getAppUpdate.class)))
                .run();
    }

    private static MessageObject note(int account) {
        final TLRPC.TL_message m = new TLRPC.TL_message();
        m.id = 90;
        m.date = (int) (System.currentTimeMillis() / 1000);
        m.dialog_id = PERSON;
        m.peer_id = m.from_id = MessagesController.getInstance(account).getPeer(PERSON);
        m.message = "Made up by a test.";
        m.media = new TLRPC.TL_messageMediaEmpty();
        m.unread = true;
        m.flags |= 256;
        return new MessageObject(account, m, false, false);
    }
}
