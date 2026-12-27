"""Files: music from the player is saved the way everything else is, also when it is not on the phone yet; what the cleaner or the user stops leaves no other load waiting for ever."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'

# ---- the official way says nothing when the file is not there
x.after(P + 'ui/Components/AudioPlayerAlert.java', '    private void saveToMusic(MessageObject messageObject) {\n',
        '        if (org.nekograph.Hook.saveShown(java.util.Collections.singletonList(messageObject), (FrameLayout) containerView, resourcesProvider)) return; // NEKO:RN1\n')

# ---- the cleaner stops all loads, a queue goes on afterwards
x.after(P + 'messenger/FileLoader.java', '    public void cancelLoadAllFiles() {\n', '        org.nekograph.feature.download.Downloads.loadsStopped(currentAccount); // NEKO:RN2\n')

# ---- the place of a stopped load is free for the next one
x.after(P + 'messenger/FileLoaderPriorityQueue.java', '            operation.cancel();\n', '            checkLoadingOperations(); // NEKO:RN3\n')
x.finish()
