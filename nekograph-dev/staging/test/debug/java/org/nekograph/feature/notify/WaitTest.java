package org.nekograph.feature.notify;

import android.os.SystemClock;
import android.util.Log;

import org.nekograph.Proof;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.SharedConfig.BackgroundActivityPrefs;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;

import java.net.InetSocketAddress;
import java.net.Socket;

/** Can a message reach the app while it is closed? */
public final class WaitTest {

    private WaitTest() {
    }

    /** As if somebody were logged in; only in memory, and only to be used without a network. */
    public static String signed(boolean in) throws Exception {
        if (in) {
            final TLGen_User user = new TLGen_User_user();
            user.id = 880000099L;
            user.first_name = "Nobody";
            user.status = new TLGen_UserStatus_userStatusEmpty();
            user.photo = new TLRPC.TL_userProfilePhotoEmpty();
            UserConfig.getInstance(0).setCurrentUser(user);
            MessagesController.getInstance(0).putUser(user, false);
            unasked();
        } else {
            Proof.put(UserConfig.getInstance(0), "currentUser", null);
            Proof.put(UserConfig.getInstance(0), "clientUserId", 0L);
        }
        return "signed in: " + UserConfig.getInstance(0).isClientActivated();
    }

    /** The question about the background would lie over the page at the next start. */
    public static void unasked() {
        BackgroundActivityPrefs.setLastCheckedBackgroundActivity(System.currentTimeMillis());
    }

    /** Opens and closes a connection to a server of Telegram; nothing is sent. */
    public static String reach() {
        new Thread(() -> {
            final long from = SystemClock.elapsedRealtime();
            try (Socket s = new Socket()) {
                s.connect(new InetSocketAddress("149.154.167.50", 443), 6000);
                Log.i("NekoTest", "reached the server in " + (SystemClock.elapsedRealtime() - from) + " ms");
            } catch (Exception e) {
                Log.i("NekoTest", "NOT reached: " + e);
            }
        }).start();
        return "reaching";
    }
}
