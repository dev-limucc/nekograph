"""Double tap, call question, silent sending, proxy and VPN."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/'
F = 'org.nekograph.feature.'
C = J + 'ui/ChatActivity.java'
x.after(C, '            if (view instanceof ChatMessageCell && ((ChatMessageCell) view).isWidgetPress()) return false;\n            String reactionStringSetting'.split('            String')[0],
        f'            final Boolean nekoWaits = {F}message.DoubleTap.waits(ChatActivity.this, view); // NEKO:XS1\n            if (nekoWaits != null) return nekoWaits;\n')
x.before(C, '            MessageObject messageObject;\n            if (view instanceof ChatMessageCell) {\n                messageObject = ((ChatMessageCell) view).getPrimaryMessageObject();\n            } else if (view instanceof ChatActionCell) {\n                messageObject = ((ChatActionCell) view).getMessageObject();\n                if (messageObject.isDateObject) {\n                    return;\n                }\n',
         f'            if ({F}message.DoubleTap.run(ChatActivity.this, view)) return; // NEKO:XS2\n')
x.before(C, '    private void processSelectedOption(int option) {\n', """    /** Runs an entry of the message menu, if the menu would have it. */
    public boolean nekoOption(MessageObject message, MessageObject.GroupedMessages group, int option, boolean run) { // NEKO:XS3
        final MessageObject wasObject = selectedObject;
        final MessageObject.GroupedMessages wasGroup = selectedObjectGroup;
        final ArrayList<Integer> options = new ArrayList<>();
        selectedObject = message;
        selectedObjectGroup = group;
        fillMessageMenu(message, new ArrayList<>(), new ArrayList<>(), options);
        final boolean can = options.contains(option);
        if (can && run) {
            processSelectedOption(option);
        } else {
            selectedObject = wasObject;
            selectedObjectGroup = wasGroup;
        }
        return can;
    }

""")
V = J + 'ui/Components/voip/VoIPHelper.java'
x.after(V, '	public static void startCall(TLGen_User user, boolean videoCall, boolean canVideoCall, final Activity activity, TLGen_UserFull userFull, AccountInstance accountInstance) {\n',
        f'		if ({F}send.SendConfirm.call(user, videoCall, () -> startCall(user, videoCall, canVideoCall, activity, userFull, accountInstance))) return; // NEKO:XS4\n')
S = J + 'messenger/SendMessagesHelper.java'
x.sub(S, '        boolean notify = sendMessageParams.notify;\n        int scheduleDate = sendMessageParams.scheduleDate;\n', f'        boolean notify = sendMessageParams.notify && !{F}send.SendConfirm.silent.on(); // NEKO:XS5\n        int scheduleDate = sendMessageParams.scheduleDate;\n')
x.before(S, '        if (org.nekograph.Hook.isReadOnly(currentAccount, peer)) return 0; // NEKO:CS6\n',
         f'        if (notify && {F}send.SendConfirm.silent.on()) return sendMessage(messages, peer, forwardFromMyName, hideCaption, false, scheduleDate, scheduleRepeatPeriod, replyToTopMsg, video_timestamp, payStars, monoForumPeerId, suggestionParams); // NEKO:XS5b\n')
N = J + 'tgnet/ConnectionsManager.java'
x.sub(N, '        if (preferences.getBoolean("proxy_enabled", false) && proxySettings.isValid()) {\n', f'        if (preferences.getBoolean("proxy_enabled", false) && proxySettings.isValid() && !{F}proxy.ProxyTools.rests()) {{ // NEKO:XS6\n')
x.after(N, '    public static void setProxySettings(boolean enabled, ProxySettings settings) {\n', f'        enabled &= !{F}proxy.ProxyTools.rests(); // NEKO:XS7\n')
x.after(J + 'messenger/ApplicationLoader.java', '                            public void onCapabilitiesChanged(@NonNull Network network, @NonNull NetworkCapabilities networkCapabilities) {\n',
        f'                                {F}proxy.ProxyTools.networkChanged(networkCapabilities); // NEKO:XS8\n')
x.finish()
