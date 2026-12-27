"""One look and one motion for every menu (order 59)."""
import sys
from patchlib import Patch

x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
W = P + 'ui/ActionBar/ActionBarPopupWindow.java'
O = P + 'ui/ActionBar/SimpleActionBarMenuOverlay.java'
I = P + 'ui/Components/ItemOptions.java'
C = P + 'ui/ChatActivity.java'
G = 'org.nekograph.design.glass.'

x.sub(W, '                    if (child instanceof GapView && backgroundDrawable != null) {\n', '                    if (child instanceof GapView && backgroundDrawable != null && pour == null) { // NEKO:GR5\n')
x.sub(W, '        public void setEdgeRowsInset(int inset) {\n', '        public void setEdgeRowsInset(int inset) {\n            inset = ' + G + 'GlassMenu.edge(inset); // NEKO:GR6\n')
x.before(W, '''        Path path;

        @Override
        protected void dispatchDraw(Canvas canvas) {
''', '''        @Override
        public boolean dispatchTouchEvent(MotionEvent event) {
            return ''' + G + '''GlassRows.touch(this, event, e -> super.dispatchTouchEvent(e)); // NEKO:GR3
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            ''' + G + '''GlassPour.attached(this); // NEKO:GR4
        }

''')
x.sub(W, '    public static AnimatorSet startAnimation(ActionBarPopupWindowLayout content) {\n', '    public static AnimatorSet startAnimation(ActionBarPopupWindowLayout content) {\n        if (' + G + 'GlassPour.pours(content)) return new AnimatorSet(); // NEKO:GR1\n')
x.sub(W, '    public void startAnimation() {\n        if (animationEnabled) {\n', '    public void startAnimation() {\n        if (animationEnabled && ' + G + 'GlassPour.pours(getContentView())) return; // NEKO:GR2\n        if (animationEnabled) {\n')
x.sub(W, 'GlassPour.shown(this, animationEnabled); // NEKO:GC56', 'GlassPour.shown(this, anchor, animationEnabled); // NEKO:GC56')
x.sub(W, 'GlassPour.shown(this, animationEnabled); // NEKO:GC55', 'GlassPour.shown(this, parent, animationEnabled); // NEKO:GC55')

x.sub(O, 'pour = ' + G + 'GlassPour.of(bar, item, glass); // NEKO:GC42', 'pour = ' + G + 'GlassPour.of(animating ? pour : null, bar, item, glass, content, this); // NEKO:GC42')
x.sub(O, 'if (pour != null) { pour.step(t, opened, menuW, menuH); menuW = pour.unroll; menuH = pour.travel; if (pour.done', 'if (pour != null) { menuW = menuH = pour.step(opened); if (pour.done')

x.sub(P + 'ui/ActionBar/ActionBarMenuSubItem.java', '    public void updateBackground() {\n', '    public void updateBackground() {\n        if (' + G + 'GlassRows.plain(this)) return; // NEKO:GR7\n')
x.sub(P + 'ui/Components/PopupSwipeBackLayout.java', '        val.setInterpolator(CubicBezierInterpolator.DEFAULT);\n        int selectedAccount', '        val.setInterpolator(' + G + 'GlassMotion.page(CubicBezierInterpolator.DEFAULT)); // NEKO:GR8\n        int selectedAccount')

x.sub(I, '        setupSelectors();\n\n        if (menuGlassColors != null) {\n', '        setupSelectors();\n        ' + G + 'GlassPour.ready(layout); // NEKO:GR9\n\n        if (menuGlassColors != null) {\n')
x.sub(I, '''        x += scrimViewBounds.left;
        y += scrimViewBounds.top;
        if (ignoreX) {
            x = point[0] = 0;
        }

        occluders = null;
''', '''        ''' + G + '''GlassPour.at(scrimView, scrimViewBounds); // NEKO:GR10
        x += scrimViewBounds.left;
        y += scrimViewBounds.top;
        if (ignoreX) {
            x = point[0] = 0;
        }

        occluders = null;
''')
x.sub(I, '            dimAlpha = 0x1A;\n', '            dimAlpha = ' + G + 'GlassMenu.dim(0x1A); // NEKO:GR11\n')
x.sub(I, '        layout = lastLayout;\n    }\n\n    public ItemOptions makeSwipeback() {\n', '        layout = lastLayout;\n        dimAlpha = ' + G + 'GlassMenu.dim(dimAlpha); // NEKO:GR12\n    }\n\n    public ItemOptions makeSwipeback() {\n')

x.sub(C, '            ' + G + 'GlassMenu.corners(popupLayout); // NEKO:GC38\n', '')
x.sub(C, '''            scrimPopupWindow.setFocusable(true);
            scrimPopupContainerLayout.measure(View.MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(1000), View.MeasureSpec.AT_MOST), View.MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(1000), View.MeasureSpec.AT_MOST));
            scrimPopupWindow.setInputMethodMode(ActionBarPopupWindow.INPUT_METHOD_NOT_NEEDED);
            scrimPopupWindow.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);
            scrimPopupWindow.getContentView().setFocusableInTouchMode(true);
            popupLayout.setFitItems(true);

            ItemOptions.setGapBackgroundColor(popupLayout,''', '''            scrimPopupWindow.setFocusable(true);
            ''' + G + '''GlassMenu.look(popupLayout); // NEKO:GC38
            scrimPopupContainerLayout.measure(View.MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(1000), View.MeasureSpec.AT_MOST), View.MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(1000), View.MeasureSpec.AT_MOST));
            scrimPopupWindow.setInputMethodMode(ActionBarPopupWindow.INPUT_METHOD_NOT_NEEDED);
            scrimPopupWindow.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);
            scrimPopupWindow.getContentView().setFocusableInTouchMode(true);
            popupLayout.setFitItems(true);

            ItemOptions.setGapBackgroundColor(popupLayout,''')
x.sub(P + 'ui/ActionBar/ActionBarLayout.java', 'GlassPour.touch(ev); // NEKO:GC57', 'GlassPour.touch(this, ev); // NEKO:GC57')
x.finish()
