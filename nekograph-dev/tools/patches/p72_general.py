"""Telegraph's General page: seconds in times, upload boost, no calls, tablet mode, status dot, passcode background."""
import re, sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/'
H = 'org.nekograph.Hook.'
x.sub(U + 'messenger/LocaleController.java', '    public FastDateFormat getFormatterDay() {\n', '    public FastDateFormat getFormatterDay() {\n        if (' + H + 'seconds()) return getFormatterDayWithSeconds(); // NEKO:GE1\n', 1)
x.sub(U + 'messenger/AndroidUtilities.java', 'return ApplicationLoader.applicationContext != null && ApplicationLoader.applicationContext.getResources().getBoolean(R.bool.isTablet);', 'return ' + H + 'tabletMode() /* NEKO:GE2 */ && ApplicationLoader.applicationContext != null && ApplicationLoader.applicationContext.getResources().getBoolean(R.bool.isTablet);', 1)
x.sub(U + 'messenger/FileUploadOperation.java', 'isBigFile ? minUploadChunkSizeBig : minUploadChunkSize,', 'isBigFile ? minUploadChunkSizeBig : ' + H + 'uploadChunk(minUploadChunkSize) /* NEKO:GE3 */,', 1)
D = U + 'ui/Cells/DialogCell.java'
x.sub(D, '            if (user != null && !MessagesController.isSupportUser(user) && !user.bot) {\n                boolean isOnline = isOnline();', '            if (' + H + 'statusDot(canvas, currentAccount, user, storyParams.originalAvatarRect, showTtl, resourcesProvider)) { // NEKO:GE4\n                wasDrawnOnline = isOnline();\n            } else if (user != null && !MessagesController.isSupportUser(user) && !user.bot) {\n                boolean isOnline = isOnline();', 1)
x.sub(D, '                    if (wasDrawnOnline != isOnline()) {', '                    if (' + H + 'statusDot() /* NEKO:GE5 */ || wasDrawnOnline != isOnline()) {', 1)
x.sub(U + 'ui/ChatActivity.java', '                        imageReceiver.draw(canvas);\n                        canvas.restore();\n\n                        if (!replaceAnimation', '                        imageReceiver.draw(canvas);\n                        ' + H + 'messageDot(canvas, message, imageReceiver, themeDelegate); // NEKO:GE6\n                        canvas.restore();\n\n                        if (!replaceAnimation', 1)
x.sub(U + 'ui/Cells/SharedPhotoVideoCell2.java', 'videoText = AndroidUtilities.formatShortDuration((int) messageObject.getDuration());', 'videoText = ' + H + 'videoLabel(AndroidUtilities.formatShortDuration((int) messageObject.getDuration()), messageObject); // NEKO:GE8', 1)
x.sub(U + 'ui/Components/PasscodeView.java', '        if (backgroundDrawable instanceof MotionBackgroundDrawable) {\n            MotionBackgroundDrawable drawable = ', '        if (!' + H + 'passcodeWallpaper()) { // NEKO:GE7\n            backgroundDrawable = null;\n            backgroundFrameLayout.setBackgroundColor(backgroundFrameLayoutColor = 0xff517c9e);\n        }\n        if (backgroundDrawable instanceof MotionBackgroundDrawable) {\n            MotionBackgroundDrawable drawable = ', 1)
n = 0
for f, places in (('ui/ProfileActivity.java', 2), ('ui/ChatActivity.java', 6)):
    s = x.load(U + f); nl = '\r\n' if '\r\n' in s else '\n'; t = s.split(nl); found = 0
    for i, l in enumerate(t):
        if re.search(r'user(Info|Full)\.phone_calls_available', l):
            found += 1; n += 1
            t[i] = re.sub(r'(user(?:Info|Full)\.phone_calls_available)', r'\1 && ' + H + 'calls()', l) + ' // NEKO:CL%d' % n
    if found != places: x.fails.append('%s: %d places for calls instead of %d' % (f, found, places))
    x.files[U + f] = nl.join(t)
x.finish()
