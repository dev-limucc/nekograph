"""App files are checked wherever they are opened and never load by themselves; suspicious links are asked about before they open."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
AU, DC, B = P + 'messenger/AndroidUtilities.java', P + 'messenger/DownloadController.java', P + 'messenger/browser/Browser.java'
APP, LINK = 'org.nekograph.feature.files.AppCheck.', 'org.nekograph.feature.links.LinkCheck.'

# ---- app files: every place that opens them asks first
x.after(AU, '''            } else {
                String realMimeType = null;
                try {
''', f'''                    if ({APP}opens(f, message, activity, parentFragment)) return; // NEKO:AL1
''')
OPEN = 'boolean openForView(File f, String fileName, String mimeType, final Activity activity, Theme.ResourcesProvider resourcesProvider, boolean restrict'
x.sub(AU, f'''    public static {OPEN}) {{
''', f'''    public static {OPEN}) {{
        return openForView(f, fileName, mimeType, activity, resourcesProvider, restrict, null);
    }}

    public static {OPEN}, MessageObject message /* NEKO:AL2 */) {{
''')
x.sub(AU, 'return openForView(f, message.getFileName(), mimeType, activity, resourcesProvider, restrict);', 'return openForView(f, message.getFileName(), mimeType, activity, resourcesProvider, restrict, message); // NEKO:AL2')
# our question comes before the one of Android, and for bundles of several parts too
PACKAGE = 'if (realMimeType != null && realMimeType.equals("application/vnd.android.package-archive")) {'
x.sub(AU, f'''            {PACKAGE}
                if (restrict) return true;
''', f'''            {PACKAGE}
                if (restrict) return true;
            }}
            if ({APP}ask(f, fileName, realMimeType, message, activity, resourcesProvider, () -> openForView(f, fileName, mimeType, activity, resourcesProvider, restrict, message))) return true; // NEKO:XS12
            {PACKAGE}
''')
x.sub(AU, f'''                    return true;
                }}
                if ({APP}ask(f, activity, resourcesProvider, () -> openForView(f, fileName, mimeType, activity, resourcesProvider, restrict))) return true; // NEKO:XS12
''', '''                    return true;
                }
''')

# ---- app files never load by themselves
x.after(DC, '''    private int canDownloadMediaInternal(MessageObject message) {
        if (message == null || message.messageOwner == null) return 0;
''', f'''        if ({APP}waits(message.getDocument())) return 0; // NEKO:AL3
''')
x.sub(DC, '''    public int canDownloadMedia(TLRPC.Message message) {
''', f'''    public int canDownloadMedia(TLRPC.Message message) {{
        if (message != null && {APP}waits(MessageObject.getDocument(message))) return 0; // NEKO:AL4
''')

# ---- Android 11 and later hide the other apps from us, so a fake of an installed one could not be told from the real one
x.before('TMessagesProj/src/main/AndroidManifest.xml', '''    </queries>
''', '''        <!-- NEKO: an app file from a chat is compared with the app that is installed -->
        <intent>
            <action android:name="android.intent.action.MAIN"/>
        </intent>
''')

# ---- links
x.before(B, '''        FeedReports.pendingLink.opened(uri.toString()); // a chat's open_link, sent at the open
''', f'''        final Uri link = uri; final boolean custom = _allowCustom, telegraph = tryTelegraph; // NEKO:AL5
        if ({LINK}asks(context, link.toString(), null, () -> openUrl(context, link, custom, telegraph, forceNotInternalForApps, inCaseLoading, browser, allowIntent, allowInAppBrowser, forceRequest, keepWebAuthTokens))) return;
''')
x.after(B, '''    public static boolean openInTelegramBrowser(Context context, String url, Browser.Progress progress) {
''', f'''        if ({LINK}asks(context, url, null, () -> openInTelegramBrowser(context, url, progress))) return true; // NEKO:AL6
''')
x.after(B, '''    public static boolean openInExternalBrowser(Context context, String url, boolean allowIntent, String browser) {
        if (url == null) return false;
''', f'''        if ({LINK}asks(context, url, null, () -> openInExternalBrowser(context, url, allowIntent, browser))) return true; // NEKO:AL7
''')
A = P + 'ui/Components/AlertsCreator.java'
x.after(A, '''        final Runnable open = () -> Browser.openUrl(context, Uri.parse(url), inlineReturn == 0, tryTelegraph, progress);
''', f'''        if ({LINK}asks(context, url, resourcesProvider, open)) return; // NEKO:AL8
''')
x.after(A, '''        Utilities.Callback2<Boolean, Boolean> whenDone
    ) {
        if (!AndroidUtilities.isContextSafe(context)) return;
''', f'''        if ({LINK}suspects(url)) {{ // NEKO:AL9
            whenDone.run(true, false);
            return;
        }}
''')
x.after(P + 'ui/ArticleViewer.java', '''    public void openWebpageUrl(String url, String anchor, Browser.Progress progress) {
        if (parentActivity == null || parentActivity.isFinishing()) return;
''', f'''        if ({LINK}asks(parentActivity, url, getResourcesProvider(), () -> openWebpageUrlInternal(url, anchor, progress))) return; // NEKO:AL10
''')
x.finish()
