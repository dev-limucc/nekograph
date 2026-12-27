"""Menus open like liquid, the two round buttons of the list are one glass, knobs have a colour."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/ui/'
G = 'org.nekograph.design.glass.'
O = J + 'ActionBar/SimpleActionBarMenuOverlay.java'
x.sub(O, "    private boolean opened;\n    private boolean startFromPill;\n", "    private boolean opened;\n    private " + G + "GlassPour pour; // NEKO:GC41\n    private boolean startFromPill;\n")
x.sub(O, "        final ViewParent parent = getParent();\n        if (parent instanceof ViewGroup) {\n            ((ViewGroup) parent).bringChildToFront(this);", "        pour = " + G + "GlassPour.of(bar, item, glass); // NEKO:GC42\n        final ViewParent parent = getParent();\n        if (parent instanceof ViewGroup) {\n            ((ViewGroup) parent).bringChildToFront(this);")
x.sub(O, "        if (!startFromPill && item != null) {\n", "        if (pour == null) // NEKO:GC43\n        if (!startFromPill && item != null) {\n")
x.sub(O, "        final float t = animationTime();\n        final float f = animFrom;\n", "        final float t = animationTime();\n        if (pour != null) { pour.step(t, opened, menuW, menuH); menuW = pour.unroll; menuH = pour.travel; if (pour.done && opened) setAnimating(false); else if (pour.done) post(() -> { if (!opened && animating) finish(); }); return; } // NEKO:GC44\n        final float f = animFrom;\n")
x.sub(O, "    private int getRawContentTop() {\n", "    private int getRawContentTop() {\n        if (pour != null) return pour.top(startRect); // NEKO:GC45\n")
x.sub(O, "        computeContentRect(endRect);\n\n        final float pw = menuW", "        computeContentRect(endRect);\n        if (pour != null) { glassColorsFactor = 1; bar.setMenuGlassFrostedProgress(Utilities.clamp01(menuW)); glass.updateColors(); reserveGlass(); computeViewRect(item.getIconView(), tmpRect); pour.header(canvas, glass, startRect, startFromPill, bar.getButtonsGlassBackgroundColor(), item.getIconView(), tmpRect, endRect, c -> super.dispatchDraw(c)); if (animating) invalidate(); return; } // NEKO:GC46\n\n        final float pw = menuW")
x.sub(O, "    public boolean isOpened() {\n        return opened;\n    }\n", "    public boolean isOpened() {\n        return opened;\n    }\n\n    boolean pours() { return pour != null; } // NEKO:GC47\n")
for f in ('ActionBar', 'SimpleActionBar'):
    x.sub(J + 'ActionBar/' + f + '.java', "    private boolean isMenuPillInOverlay() {\n", "    private boolean isMenuPillInOverlay() {\n        if (openMenuOverlay != null && openMenuOverlay.pours()) return false; // NEKO:GC" + ('48' if f == 'ActionBar' else '49') + "\n")
W = J + 'ActionBar/ActionBarPopupWindow.java'
x.sub(W, "        private float reactionsEnterProgress = 1f;\n", "        private float reactionsEnterProgress = 1f;\n        public " + G + "GlassPour pour; // NEKO:GC50\n")
x.sub(W, "                backgroundDrawable = getResources().getDrawable(resId).mutate();\n                setPadding(dp(8), dp(8), dp(8), dp(8));\n", "                backgroundDrawable = getResources().getDrawable(resId).mutate();\n                " + G + "GlassMenu.plain(this, resId); // NEKO:GC51\n                setPadding(dp(8), dp(8), dp(8), dp(8));\n")
x.sub(W, "        public void setBackgroundColor(int color) {\n", "        public void setBackgroundColor(int color) {\n            if (" + G + "GlassMenu.color(backgroundDrawable, color)) { backgroundColor = color; invalidate(); return; } // NEKO:GC52\n")
x.sub(W, "                setTranslationY(getMeasuredHeight() * (1f - backScaleY));\n            }\n            if (backgroundDrawable != null) {\n", "                setTranslationY(getMeasuredHeight() * (1f - backScaleY));\n            }\n            if (" + G + "GlassPour.window(this, canvas, c -> super.dispatchDraw(c))) return; // NEKO:GC53\n            if (backgroundDrawable != null) {\n")
x.sub(W, "            if (outEmptyTime > 0) {\n", "            if (outEmptyTime <= 0 && " + G + "GlassPour.hidden(viewGroup, windowAnimatorSet)) { } else // NEKO:GC54\n            if (outEmptyTime > 0) {\n")
x.sub(W, "    public void showAtLocation(View parent, int gravity, int x, int y) {\n", "    public void showAtLocation(View parent, int gravity, int x, int y) {\n        " + G + "GlassPour.shown(this, animationEnabled); // NEKO:GC55\n")
x.sub(W, "        try {\n            super.showAsDropDown(anchor, xoff, yoff);\n", "        try {\n            " + G + "GlassPour.shown(this, animationEnabled); // NEKO:GC56\n            super.showAsDropDown(anchor, xoff, yoff);\n")
x.sub(J + 'ActionBar/ActionBarLayout.java', "        final boolean tabs = ev.getY() > getHeight() - getBottomTabsHeight(true)", "        " + G + "GlassPour.touch(ev); // NEKO:GC57\n        final boolean tabs = ev.getY() > getHeight() - getBottomTabsHeight(true)")
F = J + 'Components/FragmentFloatingButton.java'
x.sub(F, "    private Drawable themedBackground;\n", "    public void setGlass(BlurredBackgroundDrawable glass) { iBlur3Background = glass; updateColors(); } // NEKO:GC58\n    private Drawable themedBackground;\n")
x.sub(F, "// NEKO:GC22\n        }\n", "// NEKO:GC22\n        }\n        org.nekograph.design.glass.GlassFab.colors(this, iBlur3Background); // NEKO:GC59\n")
x.sub(J + 'DialogsActivity.java', "        contentView.addView(floatingButton3, FragmentFloatingButton.createDefaultLayoutParams());\n", "        contentView.addView(floatingButton3, FragmentFloatingButton.createDefaultLayoutParams());\n        " + G + "GlassFab.glass(iBlur3FactoryLiquidGlass, floatingButtonStories, floatingButton3); // NEKO:GC60\n")
x.sub(J + 'Components/Switch.java', "GlassControls.switchBead(canvasToDraw, this, progress, isChecked, paint.getColor())", "GlassControls.switchBead(canvasToDraw, this, progress, isChecked)")
x.finish()
