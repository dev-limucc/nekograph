"""Media tabs of a profile: order, visibility, Photos and Videos as tabs of the official media page (SM1..SM12)."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch

x = Patch(sys.argv[1])
F = "TMessagesProj/src/main/java/org/telegram/ui/Components/SharedMediaLayout.java"
T = "org.nekograph.feature.profile.ProfileTabs."
x.sub(F, """            animated = false;
        }
        boolean hasRecommendations = false;
""", f"""            animated = false;
        }}
        final int[] hasMedia = {T}counts(this.hasMedia); // NEKO:SM1
        boolean hasRecommendations = false;
""")
x.before(F, """            hasRecommendations = !channelRecommendationsAdapter.chats.isEmpty();
            if (hasRecommendations != scrollSlidingTextTabStrip""", f"""            if ({T}changed(scrollSlidingTextTabStrip, sharedMediaPreloader)) changed++; // NEKO:SM2
""")
x.after(F, """                    tabs.add(new Pair(TAB_COMMON_GROUPS, getString(R.string.SharedGroupsTab2)));
                }
""", f"""                {T}arrange(tabs, sharedMediaPreloader); // NEKO:SM3
""")
x.before(F, """        int id = getSelectedTab();
        if (id >= 0) {
            mediaPages[0].selectedType = id;
""", f"""        {T}leaveHidden(scrollSlidingTextTabStrip); // NEKO:SM4
        if ({T}filter(scrollSlidingTextTabStrip.getCurrentTabId()) != FILTER_PHOTOS_AND_VIDEOS) nekoShow(scrollSlidingTextTabStrip.getCurrentTabId()); // NEKO:SM5
""")
x.before(F, """    private void changeMediaFilterType() {
        MediaPage mediaPage = getMediaPage(0);
""", f"""    private void nekoShow(int tab) {{ // NEKO:SM6
        if ({T}page(tab) != TAB_PHOTOVIDEO || {T}filter(tab) == sharedMediaData[0].filterType) return;
        sharedMediaData[0].filterType = {T}filter(tab);
        changeMediaFilterType();
    }}

""")
x.after(F, """        sharedMediaData[0].fastScrollDataLoaded = false;
        jumpToDate(0, DialogObject.isEncryptedDialog(dialog_id) ? Integer.MIN_VALUE : Integer.MAX_VALUE, 0, true);
""", """        if (getSelectedTab() == TAB_PHOTOVIDEO) selectTabWithId(TAB_PHOTOVIDEO, 1f); // NEKO:SM7
""")
x.sub(F, """            public void onPageSelected(int id, boolean forward) {
                if (mediaPages[0].selectedType == id) {
""", f"""            public void onPageSelected(int id, boolean forward) {{
                nekoShow(id); // NEKO:SM8
                id = {T}page(id); // NEKO:SM8
                if (mediaPages[0].selectedType == id) {{
""")
x.sub(F, "                if (progress == 1 && mediaPages[1].getVisibility() != View.VISIBLE) {\n",
         "                if (mediaPages[1].getVisibility() != View.VISIBLE) { // NEKO:SM9\n")
x.sub(F, "        int currentTab = scrollSlidingTextTabStrip.getCurrentTabId();\n",
         f"        int currentTab = {T}page(scrollSlidingTextTabStrip.getCurrentTabId()); // NEKO:SM10\n")
x.sub(F, "            final int id = isStoryAlbumPageType(tabType) ? TAB_STORIES : tabType;\n",
         f"            final int id = isStoryAlbumPageType(tabType) ? TAB_STORIES : {T}tab(scrollSlidingTextTabStrip, tabType, sharedMediaData[0].filterType); // NEKO:SM11\n")
x.before(F, """        updateOptionsSearch();

        getParent().requestDisallowInterceptTouchEvent(true);
        hideFloatingDateView(true);
        maybeStartTracking = false;
""", f"""        if ({T}page(id) == mediaPages[0].selectedType) {{ // NEKO:SM12
            maybeStartTracking = false;
            {T}step(scrollSlidingTextTabStrip, forward);
            return false;
        }}
        nekoShow(id); // NEKO:SM12
        id = {T}page(id); // NEKO:SM12
""")
x.sub(F, """            mediaPages[0].selectedType = id;
            switchToCurrentSelectedMode(false);
        }
    }

    public void setNewMediaCounts""", f"""            nekoShow(id); // NEKO:SM13
            mediaPages[0].selectedType = {T}page(id); // NEKO:SM13
            switchToCurrentSelectedMode(false);
        }}
    }}

    public void setNewMediaCounts""")
x.finish()
