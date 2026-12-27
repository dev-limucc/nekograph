"""Forward sheet: schedule, confirm step."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
A = 'TMessagesProj/src/main/java/org/telegram/ui/Components/ShareAlert.java'
x.after(A, '        writeButtonContainer.addView(writeButton, LayoutHelper.createFrameMatchParent());\n', '        org.nekograph.Hook.forwardButton(this, writeButton); // NEKO:FW14\n')
x.before(A, '        ActionBarMenuSubItem sendMessage = new ActionBarMenuSubItem(getContext(), true, true, resourcesProvider);\n', '        org.nekograph.Hook.forwardSchedule(this, sendPopupLayout2, () -> sendPopupWindow.dismiss()); // NEKO:FW15\n')
x.sub(A, 'org.nekograph.Hook.hideCaption(this), withSound, 0, 0, replyTopMsg', 'org.nekograph.Hook.hideCaption(this), withSound, org.nekograph.Hook.forwardDate(this), 0, replyTopMsg')
C = """null, true, entities, null, null, withSound, 0, 0, null, false);
                        params.payStars = price == null ? 0 : price;
                        params.monoForumPeer = monoForumPeerId;
"""
x.sub(A, C, C + "                        params.scheduleDate = org.nekograph.Hook.forwardDate(this); // NEKO:FW16\n")
x.finish()
