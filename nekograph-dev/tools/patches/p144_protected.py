"""Restricted chats, saving stories."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
M = 'TMessagesProj/src/main/java/org/telegram/'
S = M + 'ui/Stories/PeerStoriesView.java'
x.sub(S, """            if (storyItem != null) {
                if (storyItem.noforwards) {""", """            if (storyItem != null && !org.nekograph.feature.kept.Protection.saving.on()) { // NEKO:ST1
                if (storyItem.noforwards) {""")
x.sub(S, """                        if (!unsupported && allowShare && !currentStory.isLive) {
                            if (UserConfig.getInstance(currentAccount).isPremium()) {""", """                        final boolean saves = org.nekograph.feature.viewer.StorySave.on.on() && currentStory.allowScreenshots(); // NEKO:ST2
                        if (!unsupported && (allowShare || saves) && !currentStory.isLive) { // NEKO:ST2b
                            if (UserConfig.getInstance(currentAccount).isPremium() || saves) { // NEKO:ST2c""")
x.sub(S, """                BulletinFactory.createSaveToGalleryBulletin(storyContainer, isVideo, resourcesProvider).show();
            });
        } else {""", """                BulletinFactory.createSaveToGalleryBulletin(storyContainer, isVideo, resourcesProvider).show();
            });
        } else if (!org.nekograph.feature.viewer.StorySave.load(currentAccount, currentStory.storyItem, storyContainer, resourcesProvider)) { // NEKO:ST3""")
x.sub(M + 'ui/Components/SearchDownloadsContainer.java' if (x.root / (M + 'ui/Components/SearchDownloadsContainer.java')).exists() else M + 'ui/SearchDownloadsContainer.java',
      'noforwards = chatTo.noforwards;', 'noforwards = MessagesController.getInstance(UserConfig.selectedAccount).isChatNoForwards(chatTo); // NEKO:KO8')
x.sub('TMessagesProj/src/main/java/org/telegram/tgnet/TLRPC.java', 'flags = setFlag(flags, FLAG_26, noforwards);', 'flags = setFlag(flags, FLAG_26, noforwards || org.nekograph.feature.kept.Protection.wasLifted(this)); // NEKO:KO9')
x.finish()
