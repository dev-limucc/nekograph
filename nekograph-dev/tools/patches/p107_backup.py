"""A settings file opened from a chat; QR code and text of a story."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/'
x.after(J + 'messenger/AndroidUtilities.java', '    public static boolean openForView(File f, String fileName, String mimeType, final Activity activity, Theme.ResourcesProvider resourcesProvider, boolean restrict) {\n        if (f != null && f.exists()) {\n',
        '            if (org.nekograph.settings.BackupFile.ask(f, fileName, activity, resourcesProvider)) return true; // NEKO:XS14\n')
x.before(J + 'ui/Stories/PeerStoriesView.java', '                    final boolean hasStickers = currentStory != null && (\n',
         '                    if (currentStory != null) org.nekograph.feature.viewer.ViewerMenu.story(popupLayout, currentStory.storyItem, currentStory.getPath(), storyContainer, resourcesProvider, PeerStoriesView.this::showDownloadAlert, d -> delegate.showDialog(d), () -> popupMenu.dismiss()); // NEKO:VM6\n')
x.finish()
