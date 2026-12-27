"""Opened GIFs get the bar of a video."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
V = 'TMessagesProj/src/main/java/org/telegram/ui/PhotoViewer.java'
x.sub(V, 'public boolean openPhoto(final MessageObject messageObject, final TLRPC.FileLocation fileLocation, final ImageLocation imageLocation, final ImageLocation videoLocation,', 'public boolean openPhoto(final MessageObject openedMessage, final TLRPC.FileLocation fileLocation, final ImageLocation imageLocation, final ImageLocation videoLocation,')
x.sub(V, '        if (parentActivity == null || isVisible || provider == null && checkAnimation() || messageObject == null && fileLocation == null && messages == null', '        final MessageObject messageObject = org.nekograph.feature.viewer.ViewedGif.of(openedMessage); // NEKO:VM7\n        if (parentActivity == null || isVisible || provider == null && checkAnimation() || messageObject == null && fileLocation == null && messages == null')
x.sub(V, '                int loadIndex = uid == currentDialogId ? 0 : 1;\n                ArrayList<MessageObject> arr = (ArrayList<MessageObject>) args[2];\n', '                int loadIndex = uid == currentDialogId ? 0 : 1;\n                ArrayList<MessageObject> arr = org.nekograph.feature.viewer.ViewedGif.of((ArrayList<MessageObject>) args[2]); // NEKO:VM8\n')
x.finish()
