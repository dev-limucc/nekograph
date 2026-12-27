"""Saving, screenshots and loading that nobody stops: one own writer for the gallery, Downloads and Music."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
M = P + 'messenger/MediaController.java'
V = P + 'ui/PhotoViewer.java'

x.after(M, '    private static Uri saveFileInternal(int type, File sourceFile, String filename) {\n', '        if (true) return org.nekograph.Hook.saveFile(type, sourceFile, filename); // NEKO:SV1\n')
x.sub(M, 'uri = saveFileInternal(type, sourceFile, null);', 'uri = saveFileInternal(type, sourceFile, type < 2 ? null : name); // NEKO:SV2')
x.before(M, '        new MediaLoader(context, accountInstance, messageObjects, onSaved).start();\n    }\n\n', '        if (true) { org.nekograph.Hook.saveFiles(messageObjects, onSaved); return; } // NEKO:SV3\n')
x.sub(M, '    private static void writeMotionPhoto(File photoFile, File videoFile, OutputStream out, boolean[] cancelled) throws IOException {', '    public static void writeMotionPhoto(File photoFile, File videoFile, OutputStream out, boolean[] cancelled) throws IOException { // NEKO:SV4')

x.sub(P + 'ui/ChatActivity.java', '''        org.nekograph.Hook.messageOption(this, option, selectedObject, selectedObjectGroup); // NEKO:D2
        boolean preserveDim = false;
        switch (option) {
''', '''        boolean preserveDim = false;
        switch (org.nekograph.Hook.messageOption(this, option, selectedObject, selectedObjectGroup) ? -1 : option) { // NEKO:D2
''')

x.after(V, '''                        msgs.add(currentMessageObject);
                    }

                    if (msgs.size() <= 1) {
''', '                        if (org.nekograph.Hook.saveShown(msgs, containerView, resourcesProvider)) return; // NEKO:VM9\n')
x.after(V, '''getString("ThisPhoto", R.string.ThisPhoto) : getString("ThisMedia", R.string.ThisMedia)), (di, a) -> {
                                    if (currentMessageObject == null) {
                                        return;
                                    }
''', '                                    if (org.nekograph.Hook.saveShown(java.util.Collections.singletonList(currentMessageObject), containerView, resourcesProvider)) return; // NEKO:VM10\n')
x.before(V, '''                                    final int[] count = new int[1];
                                    final int[] done = new int[1];
                                    Runnable bulletin = () -> {
                                        done[0]++;
                                        if (done[0] == count[0]) {
                                            BulletinFactory.createSaveMediaToGalleryBulletin(''', '                                    if (org.nekograph.Hook.saveShown(msgs, containerView, resourcesProvider)) return; // NEKO:VM11\n')
x.sub(V, '''                messageObjects.add(messageObject);
                MediaController.saveFilesFromMessages(parentActivity, AccountInstance.getInstance(currentAccount), messageObjects, (count) -> {
''', '''                messageObjects.add(messageObject);
                if (!org.nekograph.Hook.saveShown(messageObjects, containerView, resourcesProvider)) MediaController.saveFilesFromMessages(parentActivity, AccountInstance.getInstance(currentAccount), messageObjects, (count) -> { // NEKO:VM12
''')
x.sub(V, '            if (chatActivity != null && chatActivity.getCurrentEncryptedChat() != null ||\n                avatarsDialogId != 0 &&', '            if (org.nekograph.feature.lock.Locks.isSecure() || chatActivity != null && chatActivity.getCurrentEncryptedChat() != null || // NEKO:VG77\n                avatarsDialogId != 0 &&')
x.sub(P + 'ui/Stories/StoryViewer.java', '        allowScreenshots = !isShowing || allowScreenshots;\n', '        allowScreenshots = !isShowing || allowScreenshots && !org.nekograph.feature.lock.Locks.isSecure(); // NEKO:VG78\n')

x.sub(P + 'messenger/FileLoader.java', '            fileName = name;\n        }\n        LoadOperationUIObject uiObject = loadOperationPathsUI.remove(fileName);\n', '            fileName = name;\n        }\n        if (org.nekograph.Hook.keepsLoading(currentAccount, fileName)) return; // NEKO:FD6\n        LoadOperationUIObject uiObject = loadOperationPathsUI.remove(fileName);\n')

x.before(P + 'ui/SecretMediaViewer.java', '        wm.addView(windowView, windowLayoutParams);\n', '        windowLayoutParams.flags = org.nekograph.Hook.allowsPhotos(messageObject) ? windowLayoutParams.flags & ~WindowManager.LayoutParams.FLAG_SECURE : windowLayoutParams.flags | WindowManager.LayoutParams.FLAG_SECURE; // NEKO:KO21\n')
x.sub(P + 'ui/SecretVoicePlayer.java', '        if (!BuildVars.DEBUG_PRIVATE_VERSION) {\n            params.flags |= WindowManager.LayoutParams.FLAG_SECURE;', '        if (!BuildVars.DEBUG_PRIVATE_VERSION && !org.nekograph.Hook.allowsPhotos(messageObject)) { // NEKO:KO22\n            params.flags |= WindowManager.LayoutParams.FLAG_SECURE;')
x.sub(P + 'ui/Cells/ChatMessageCell.java', '                        currentMessageObject.isVoiceOnce() ||\n                        currentMessageObject.hasRevealedExtendedMedia()', '                        currentMessageObject.isVoiceOnce() && !org.nekograph.Hook.allowsPhotos(currentMessageObject) || // NEKO:KO23\n                        currentMessageObject.hasRevealedExtendedMedia()')
x.finish()
