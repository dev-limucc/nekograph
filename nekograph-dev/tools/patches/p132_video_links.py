"""VL1-VL2: a message that is one video link is sent as the video; a tap on such a link asks where to open it."""
import sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
from patchlib import Patch

p = Patch(sys.argv[1])
UI = 'TMessagesProj/src/main/java/org/telegram/ui/'
p.after(UI + 'Components/ChatActivityEnterView.java', '// NEKO:SC3\n',
        "        if (allowConfirmFinal && !recordingAudioVideo && audioToSend == null && videoToSendMessageObject == null && editingMessageObject == null && scheduleDate == 0 && payStars == 0 && org.nekograph.feature.links.VideoLinks.sends(parentFragment, getFieldText(), notify, () -> { setFieldText(\"\"); parentFragment.hideFieldPanel(true); }, () -> sendMessageInternal(notify, scheduleDate, scheduleRepeatPeriod, payStars, true))) return true; // NEKO:VL1\n", 1)
p.after(UI + 'ChatActivity.java', '// NEKO:SH4\n',
        "        if (org.nekograph.feature.links.VideoLinks.opens(this, url, longPress)) return; // NEKO:VL2\n", 1)
p.finish()
