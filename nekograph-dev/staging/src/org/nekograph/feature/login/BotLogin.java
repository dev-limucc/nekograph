package org.nekograph.feature.login;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.design.Progress;
import org.nekograph.design.TextPrompt;
import org.nekograph.feature.lock.HiddenAccounts;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.InputSerializedData;
import org.telegram.tgnet.OutputSerializedData;
import org.telegram.tgnet.TLMethod;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.BulletinFactory;

/** Signs in as a bot with the token of BotFather. The token goes to Telegram only and is not kept. */
final class BotLogin {

    private static final String TOKEN = "\\d{5,16}:[\\w-]{30,}";

    private static final class Request extends TLMethod<TLGen_auth_Authorization> {
        String token;

        @Override
        public String getName() {
            return "auth.importBotAuthorization";
        }

        @Override
        public TLGen_auth_Authorization deserializeResponseT(InputSerializedData stream, int constructor, boolean exception) {
            return TLGen_auth_Authorization.TLdeserialize(stream, constructor, exception);
        }

        @Override
        public void serializeToStream(OutputSerializedData stream) {
            stream.writeInt32(0x67a3ff2c);
            stream.writeInt32(0);
            stream.writeInt32(BuildVars.APP_ID);
            stream.writeString(BuildVars.APP_HASH);
            stream.writeString(token);
        }
    }

    private BotLogin() {
    }

    static void ask(BaseFragment page, int account, Utilities.Callback<TLGen_auth_Authorization_authorization> onAuthorized) {
        TextPrompt.explained(page, getString(R.string.NekoBotLogin), getString(R.string.NekoBotLoginInfo), R.string.NekoBotLoginYes, TextPrompt.ADDRESS, token -> {
            if (!token.matches(TOKEN)) return false;
            final int here = find(account, Long.parseLong(token.substring(0, token.indexOf(':'))));
            if (here < 0) send(page, account, token, onAuthorized);
            else say(page, HiddenAccounts.isSecret(here) ? R.string.FloodWait : R.string.AccountAlreadyLoggedIn);
            return true;
        });
    }

    /** The same bot twice on one phone would take the messages from each other. The place that it has here, or -1. */
    static int find(int account, long bot) {
        final boolean test = ConnectionsManager.getInstance(account).isTestBackend();
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            final UserConfig other = UserConfig.getInstance(a);
            if (other.isClientActivated() && other.getClientUserId() == bot && ConnectionsManager.getInstance(a).isTestBackend() == test) return a;
        }
        return -1;
    }

    private static void send(BaseFragment page, int account, String token, Utilities.Callback<TLGen_auth_Authorization_authorization> onAuthorized) {
        final Request request = new Request();
        request.token = token;
        final Progress progress = new Progress(page);
        progress.say(getString(R.string.Loading));
        ConnectionsManager.getInstance(account).sendRequest(request, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            progress.hide();
            if (progress.stopped || page.getParentActivity() == null) return;
            if (response instanceof TLGen_auth_Authorization_authorization) onAuthorized.run((TLGen_auth_Authorization_authorization) response);
            else failed(page, error == null || error.text == null ? "" : error.text);
        }), ConnectionsManager.RequestFlagFailOnServerErrors | ConnectionsManager.RequestFlagWithoutLogin | ConnectionsManager.RequestFlagTryDifferentDc | ConnectionsManager.RequestFlagEnableUnauthorized);
    }

    static void failed(BaseFragment page, String error) {
        if (error.startsWith("FLOOD_WAIT")) AlertsCreator.showFloodWaitAlert(error, page);
        else say(page, error.contains("TOKEN") ? R.string.NekoBotLoginWrong : R.string.ErrorOccurred);
    }

    private static void say(BaseFragment page, int text) {
        BulletinFactory.of(page).createErrorBulletin(getString(text)).show();
    }
}
