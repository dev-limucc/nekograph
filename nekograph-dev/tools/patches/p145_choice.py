"""The bar of the folders, the round buttons and the answers of a question are the pieces of MaterialGlass."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/ui/'
G = 'org.nekograph.design.glass.'
F = U + 'Components/FilterTabsView.java'
x.sub(F, "if (org.nekograph.design.glass.Glass.on()) { final float[] pill = org.nekograph.design.glass.GlassMotion.pill(prevX, prevW, newX, newW, animatingIndicatorProgress);",
      f"if ({G}Glass.on()) {{ final float[] pill = {G}GlassFolders.way(prevX, prevW, newX, newW, animatingIndicatorProgress, manualScrollingToPosition != -1);")
x.sub(F, f"            {G}GlassTabs.pill(canvas, selectorDrawable); // NEKO:GC17", f"            {G}GlassFolders.pill(this, listView, positionToX, selectorDrawable, manualScrollingToPosition != -1, canvas); // NEKO:GC17")
x.sub(F, """            RecyclerListView.ViewHolder holder = listView.findViewHolderForAdapterPosition(currentPosition);
            if (holder != null) {
                final TabView tabView""", f"""            RecyclerListView.ViewHolder holder = listView.findViewHolderForAdapterPosition({G}GlassFolders.over(this, currentPosition)); // NEKO:GC76
            if (holder != null) {{
                final TabView tabView""")
x.sub(F, """        boolean result = super.drawChild(canvas, child, drawingTime);
        if (child == listView) {""", f"""        final boolean under = {G}GlassFolders.works(); if (under && child == listView) drawSelector(canvas); // NEKO:GC77
        boolean result = super.drawChild(canvas, child, drawingTime);
        if (child == listView && !under) {{ // NEKO:GC77b""")
x.after(F, "        protected void onDraw(@NonNull Canvas canvas) {\n", f"            if ({G}GlassFolders.twice(FilterTabsView.this, this, canvas, this::onDraw)) return; // NEKO:GC78\n")
x.before(F, "            emojiColorFilter = new PorterDuffColorFilter(textPaint.getColor()", f"            textPaint.setColor({G}GlassFolders.name(FilterTabsView.this, textPaint.getColor())); // NEKO:GC79\n")
x.before(F, "                float x;\n                float titleWidth = currentTab.titleWidth;\n", f"                {G}GlassFolders.counter(FilterTabsView.this, counterPaint, textCounterPaint); // NEKO:GC79b\n")
x.after(F, "            protected boolean canHighlightChildAt(View child, float x, float y) {\n", f"                if ({G}GlassFolders.works()) return false; // NEKO:GC80\n")
x.before(F, "    private void drawSelector(Canvas canvas) {\n", f"    @Override public boolean dispatchTouchEvent(android.view.MotionEvent e) {{ return {G}GlassFolders.touch(this, listView, e, isEditing ? -1 : currentPosition, p -> scrollToTab(tabs.get(p), p)) || super.dispatchTouchEvent(e); }} // NEKO:GC81\n\n")
x.after(U + 'DialogsActivity.java', "            filterTabsViewBackground.setPadding(dp(6.666f));\n", f"            {G}GlassFolders.glass(filterTabsView, filterTabsViewBackground); // NEKO:GC82\n")

A = U + 'ActionBar/AlertDialog.java'
C = f'{G}GlassChoice.'
s = x.load(A)
parts = s.split('                        super.setTextColor(color);')
if len(parts) != 5: x.fails.append(f'AlertDialog: {len(parts) - 1} colours')
s = parts[0]
for i, p in enumerate(parts[1:]):
    e = 'abcd'[i]
    s += f'                        super.setTextColor({C}text(this, color)); // NEKO:GC83{e}'
    for m in ('setBackground', 'setBackgroundDrawable'):
        p = p.replace(f'                        {m}(Theme.getRoundRectSelectorDrawable(dp(20), color));', f'                        setBackground({C}face(this, color, Theme.getRoundRectSelectorDrawable(dp(20), color))); // NEKO:GC84{e}')
    p = p.replace('textView.setBackground(Theme.getRoundRectSelectorDrawable(dp(20), getThemedColor(dialogButtonColorKey)));', f'textView.setBackground({C}face(textView, getThemedColor(dialogButtonColorKey), Theme.getRoundRectSelectorDrawable(dp(20), getThemedColor(dialogButtonColorKey)))); // NEKO:GC85{e}')
    s += p
if s.count('NEKO:GC84') != 4 or s.count('NEKO:GC85') != 4: x.fails.append('AlertDialog: backgrounds')
x.files[A] = s

B = U + 'Stories/recorder/ButtonWithCounterView.java'
x.sub(B, f"        {G}GlassRim.set(this, filled, radiusDp); // NEKO:GC12\n", "")
x.sub(B, "        countText.setTextColor(backgroundColor);\n", f"        countText.setTextColor(backgroundColor);\n        {C}sheet(this, filled, radiusDp, customTextColor ? 0 : Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider), text); // NEKO:GC12\n")
x.after(B, "            rippleView.setBackground(Theme.createRadSelectorDrawable(Theme.multAlpha(color, .10f), radiusDp, radiusDp));\n", f"            {C}sheet(this, false, radiusDp, color, text); // NEKO:GC12b\n")
H = U + 'ChatActivity.java'
x.sub(H, "        reportSpamButton = new TextView(getContext());", f"        reportSpamButton = new {C}Button(getContext(), false); // NEKO:GC86")
x.sub(H, "        addToContactsButton = new TextView(getContext());", f"        addToContactsButton = new {C}Button(getContext(), true); // NEKO:GC87")
x.finish()
