"""Screen light, translator, painting font."""
import sys, pathlib
here = pathlib.Path(__file__).resolve()
sys.path[:0] = [str(here.parent), str(here.parents[2] / 'tools/patches')]
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/'
F = 'org.nekograph.feature.'
T = F + 'input.Translator'

x.after(J + 'ui/LaunchActivity.java', '        WidgetMedia.onAppPaused(true);\n', f'        {F}general.ScreenLight.front(false); // NEKO:GI1\n')

A = J + 'ui/Components/TranslateAlert2.java'
x.sub(A, '        final String method = MessagesController.getInstance(currentAccount).config.translationsManualEnabled.get();\n',
      f'        final String method = {T}.route(MessagesController.getInstance(currentAccount).config.translationsManualEnabled.get()); // NEKO:GI2\n')
x.sub(J + 'messenger/TranslateController.java', '                final String method = getMessagesController().config.translationsAutoEnabled.get();\n',
      f'                final String method = {T}.route(getMessagesController().config.translationsAutoEnabled.get()); // NEKO:GI3\n')
x.before(A, '        new Thread() {\n            @Override\n            public void run() {\n                String uri;\n', f'        if ({T}.refuses(done)) return; // NEKO:GI4\n')
x.before(A, '        translate();\n    }\n\n    private boolean hasEnoughHeight() {\n', f'        {T}.buttons(this, buttonView, buttonTextView, textView); // NEKO:GI5\n')
x.sub(A, '                    setToLanguage(toLanguage);\n', f'                    if (!{T}.remembers(TranslateAlert2.this, toLanguage)) setToLanguage(toLanguage); // NEKO:GI6\n')
x.before(J + 'ui/Components/ChatActivityEnterView.java', '        if (scheduleButtonValue) {\n            options.add(R.drawable.msg_calendar2,', f'        {T}.item(options, this); // NEKO:GI7\n')

x.sub(J + 'ui/Components/Paint/PaintTypeface.java', '"PhotoEditorTypefaceRoboto", new LazyTypeface(() -> AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM)));\n',
      f'"PhotoEditorTypefaceRoboto", new LazyTypeface(() -> {F}general.Fonts.forPainting())); // NEKO:GI8\n')
x.finish()
