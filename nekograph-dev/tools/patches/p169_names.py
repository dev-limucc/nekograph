"""B12: what Telegram looks up by name keeps its name in the shrunk build. usage: p169_names.py <app> [--check]"""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
NAMES = '''ImageView addButton audioSendButton backgroundLayout backgroundPaint buttonView calculationgTextView cancelBotButton checkBox checkImage dateTextView delButton
deleteImageView detailTextView doneButtonImage extTextView frameLayout imageView messageEditText moveImageView nameTextView noButton onlineTextView optionsImageView paint paintFill
progressBar recordedAudioBackground selectorDrawable sendButton statusColor statusOnlineColor statusTextView textView textView2 thumbImageView titleTextView undoImageView
urlTextView valueTextView videoSendButton yesButton'''
p = Patch(sys.argv[1])
p.before('TMessagesProj/proguard-rules.pro', '# Use -keep to explicitly keep any other classes shrinking would remove\n', '''# NEKO:B12 looked up by name: what changes its colour while a page is open (ThemeDescription) ...
-keepclassmembers class org.telegram.ui.** {
%s
}
# ... and the row a search result or a link points at (AndroidUtilities.scrollToFragmentRow)
-keepclassmembers class * extends org.telegram.ui.ActionBar.BaseFragment {
    *** listView;
    int *Row;
    int badgeNumberSection;
    int botPermission*;
    int manualTranslationPosition;
    int autoTranslationPosition;
    int autoDeleteMesages;
    int dynamicPackOrder;
    int changeUserColor;
}

''' % '\n'.join('    ' + ' '.join('*** %s;' % n for n in line.split()) for line in NAMES.splitlines()))
p.finish()
