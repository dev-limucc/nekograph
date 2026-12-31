"""LG8, SC93, GC93, GC94: the clock on the first page, a code page that lies under another page, the edge under a title of two lines. usage: p171_start.py <app> [--check]"""
import re, sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
BUILD = 17  # of ours: the one number that each new release changes. 13.5.0-17, for Android 7494017
p = Patch(sys.argv[1])
p.after('TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java', '        AndroidUtilities.enableEdgeToEdge(this);\n',
        '        checkSystemBarColors(true); // NEKO:LG8 the flags set above have wiped out the dark clock\n')
p.after('TMessagesProj/src/main/java/org/telegram/ui/PasscodeActivity.java', '    public void onConfigurationChanged(Configuration newConfig) {\n        super.onConfigurationChanged(newConfig);\n',
        '        if (fragmentView == null) return; // NEKO:SC93 this page lies under another one and has no view\n')
BAR = 'TMessagesProj/src/main/java/org/telegram/ui/ActionBar/'
p.after(BAR + 'BaseFragment.java', '                header.setBackground(simpleGlass.createActionBarFadeDrawable(header));\n', '                org.nekograph.design.TitleEdge.fit(header); // NEKO:GC93\n')
p.after(BAR + 'SimpleActionBar.java', '    public void setSubtitle(CharSequence value) {\n        titleLayout.setSubtitle(value);\n', '        org.nekograph.design.TitleEdge.fit(this); // NEKO:GC94\n')
# a page below another one has no bar while everything is drawn anew, and a start from a notification draws the list only later
p.sub('TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java', '        org.nekograph.Hook.chatActionsUpdate(this, actionBar.getActionMode(),', '        if (actionBar != null) org.nekograph.Hook.chatActionsUpdate(this, actionBar.getActionMode(),')
# our pages of bubbles are pages of a hashtag for Telegram; when a bubble goes, it asks for the results behind them
p.before('TMessagesProj/src/main/java/org/telegram/messenger/HashtagSearchController.java', '        throw new RuntimeException("Unknown search type");\n',
         '        if (searchType == org.nekograph.feature.multichat.MultiChatPage.SEARCH_TYPE) return new SearchResult(currentAccount); // NEKO:M12\n')
# the tests look at the map itself
G = 'TMessagesProj_AppStandalone/build.gradle'
if (p.root / G).exists():
    p.once(G, "    implementation files('../TMessagesProj/libs/libgsaverification-client.aar')\n", "    compileOnly 'org.maplibre.gl:android-sdk-opengl:13.8.1' // NEKO:B13\n")
    # libraries of others come for every processor: a phone takes the first folder it knows, and ours is only in one
    p.once(G, '                abiFilters "armeabi-v7a", "arm64-v8a", "x86", "x86_64"\n', "                abiFilters.retainAll((project.findProperty('android.injected.build.abi') ?: 'arm64-v8a').split(',').toList()) // NEKO:B15\n")
    p.once(G, '''            if (project.hasProperty('nekoLean')) applicationIdSuffix ".beta"\n''', "            if (project.hasProperty('nekoLean')) proguardFile rootProject.file('../logs/lean.pro') // NEKO:B9c\n")
    # after Telegram's plugin has made its own number, whichever of Android's two ways it takes
    NUMBER = '// Version code digit by flavor and the variant filter are in TelegramBuildAppPlugin.\n'
    p.files[G] = re.sub(r'def nekoBuild = \d+ // NEKO:B16\r?\n', '', p.load(G))
    p.once(G, NUMBER, """def nekoCode = Integer.parseInt(APP_VERSION_CODE) * 1000 + nekoBuild, nekoName = APP_VERSION_NAME + '-' + nekoBuild // NEKO:B16b
androidComponents.onVariants(androidComponents.selector().all()) { it.outputs.each { o -> o.versionCode.set(nekoCode); o.versionName.set(nekoName) } } // NEKO:B16c
if (android.hasProperty('applicationVariants')) android.applicationVariants.all { it.outputs.each { o -> o.versionCodeOverride = nekoCode; o.versionNameOverride = nekoName } } // NEKO:B16d
""")
    p.after(G, NUMBER, f'def nekoBuild = {BUILD} // NEKO:B16\n')
p.finish()
