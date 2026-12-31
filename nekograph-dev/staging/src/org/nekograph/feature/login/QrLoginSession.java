package org.nekograph.feature.login;

import android.util.Base64;
import android.util.SparseArray;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;

/**
 * Logs an account in by QR code: asks Telegram for a short-lived token, shows it as tg://login?token=..., and waits until
 * another device of the same account confirms it. All methods run on the UI thread.
 */
public class QrLoginSession {

    public interface Listener {
        void onLink(String link);
        void onAuthorized(TLGen_auth_Authorization_authorization authorization);
        void onPasswordNeeded();
        void onError(String text);
    }

    private static final SparseArray<QrLoginSession> active = new SparseArray<>();
    private static final int FLAGS = ConnectionsManager.RequestFlagFailOnServerErrors | ConnectionsManager.RequestFlagWithoutLogin;

    private final int account;
    private final Listener listener;
    private final Runnable refresh = this::export;
    private int requestId;
    private boolean finished = true;

    public QrLoginSession(int account, Listener listener) {
        this.account = account;
        this.listener = listener;
    }

    /** Called from the update loop when another device has scanned the code. */
    public static void onTokenAccepted(int account) {
        AndroidUtilities.runOnUIThread(() -> {
            final QrLoginSession session = active.get(account);
            if (session != null) {
                session.export();
            }
        });
    }

    public void start() {
        finished = false;
        active.put(account, this);
        export();
    }

    public void stop() {
        finished = true;
        AndroidUtilities.cancelRunOnUIThread(refresh);
        if (active.get(account) == this) {
            active.remove(account);
        }
        cancelRequest();
    }

    private void cancelRequest() {
        if (requestId != 0) {
            ConnectionsManager.getInstance(account).cancelRequest(requestId, true);
            requestId = 0;
        }
    }

    private void export() {
        if (finished) {
            return;
        }
        final TLMethod_auth_exportLoginToken req = new TLMethod_auth_exportLoginToken();
        req.api_id = BuildVars.APP_ID;
        req.api_hash = BuildVars.APP_HASH;
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            final UserConfig config = UserConfig.getInstance(a);
            if (a != account && config.isClientActivated()) {
                req.except_ids.add(config.getClientUserId());
            }
        }
        send(req);
    }

    private void send(org.telegram.tgnet.TLMethod<?> req) {
        AndroidUtilities.cancelRunOnUIThread(refresh);
        cancelRequest();
        final int[] id = new int[1];
        id[0] = requestId = ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            if (finished || requestId != id[0]) {
                return;
            }
            requestId = 0;
            handle(response, error);
        }), FLAGS);
    }

    private void handle(TLObject response, TLRPC.TL_error error) {
        if (response instanceof TLGen_auth_LoginToken_loginToken) {
            final TLGen_auth_LoginToken_loginToken token = (TLGen_auth_LoginToken_loginToken) response;
            listener.onLink("tg://login?token=" + Base64.encodeToString(token.token, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING));
            final long left = token.expires - ConnectionsManager.getInstance(account).getCurrentTime();
            AndroidUtilities.runOnUIThread(refresh, Math.max(3, Math.min(left, 60)) * 1000L);
        } else if (response instanceof TLGen_auth_LoginToken_loginTokenMigrateTo) {
            // the account lives in another data centre: move there, then exchange the token
            final TLGen_auth_LoginToken_loginTokenMigrateTo migrate = (TLGen_auth_LoginToken_loginTokenMigrateTo) response;
            ConnectionsManager.getInstance(account).setDefaultDatacenterId(migrate.dc_id);
            final TLMethod_auth_importLoginToken req = new TLMethod_auth_importLoginToken();
            req.token = migrate.token;
            send(req);
        } else if (response instanceof TLGen_auth_LoginToken_loginTokenSuccess) {
            final TLGen_auth_Authorization authorization = ((TLGen_auth_LoginToken_loginTokenSuccess) response).authorization;
            stop();
            if (authorization instanceof TLGen_auth_Authorization_authorization) {
                listener.onAuthorized((TLGen_auth_Authorization_authorization) authorization);
            } else {
                listener.onError("SIGN_UP_REQUIRED");
            }
        } else if (error != null && error.text != null && error.text.contains("SESSION_PASSWORD_NEEDED")) {
            stop();
            listener.onPasswordNeeded();
        } else if (error != null && error.text != null && error.text.contains("AUTH_TOKEN")) {
            // expired or already used: just show a new code
            AndroidUtilities.runOnUIThread(refresh, 1000);
        } else {
            final String text = error == null ? "EMPTY_RESPONSE" : error.text;
            FileLog.e("qr login: " + text);
            listener.onError(text);
            AndroidUtilities.runOnUIThread(refresh, 10_000);
        }
    }
}
