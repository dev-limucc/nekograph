"""Skin "Material iOS": Telegram's own controls drawn in glass."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
C = 'TMessagesProj/src/main/java/org/telegram/ui/Components/'
G = 'org.nekograph.design.glass.'
on = G + 'Glass.on()'
S = C + 'Switch.java'
x.sub(S, '            canvasToDraw.drawRoundRect(rectF, AndroidUtilities.dpf2(7), AndroidUtilities.dpf2(7), paint);\n            canvasToDraw.drawCircle(tx, ty, AndroidUtilities.dpf2(10), paint);\n',
      '            if (' + on + ') ' + G + 'GlassControls.switchTrack(canvasToDraw, rectF, paint.getColor()); else // NEKO:GC1\n            canvasToDraw.drawRoundRect(rectF, AndroidUtilities.dpf2(7), AndroidUtilities.dpf2(7), paint);\n            if (!' + on + ') // NEKO:GC2\n            canvasToDraw.drawCircle(tx, ty, AndroidUtilities.dpf2(10), paint);\n')
x.before(S, '            canvasToDraw.drawCircle(tx, ty, AndroidUtilities.dp(8), paint);\n', '            if (' + on + ') tx = ' + G + 'GlassControls.switchBead(canvasToDraw, this, progress, isChecked, paint.getColor()); else // NEKO:GC3\n')
B = C + 'CheckBoxBase.java'
x.before(B, '                    canvas.drawRoundRect(sizeHalf - rad, sizeHalf - rad, sizeHalf + rad, sizeHalf + rad, rad2, rad2, circlePaint);\n', '                    if (circlePaint == paint && ' + on + ') ' + G + 'GlassControls.rounded(canvas, sizeHalf, sizeHalf, rad, rad2, paint.getColor()); else // NEKO:GC4\n')
x.before(B, '                    canvas.drawCircle(sizeHalf, sizeHalf, rad, circlePaint);\n', '                    if (circlePaint == paint && ' + on + ') ' + G + 'GlassControls.circle(canvas, sizeHalf, sizeHalf, rad, paint.getColor()); else // NEKO:GC5\n')
Q = C + 'CheckBoxSquare.java'
x.before(Q, '        float checkProgress;\n        float bounceProgress;\n', '        if (' + on + ') { final int fill = getThemedColor(isDisabled ? isAlert ? Theme.key_dialogCheckboxSquareDisabled : Theme.key_checkboxSquareDisabled : key2); ' + G + 'GlassControls.checkbox(canvas, AndroidUtilities.dp(9), AndroidUtilities.dp(9), AndroidUtilities.dp(18), progress, isDisabled ? fill : getThemedColor(key1), fill, getThemedColor(key3)); return; } // NEKO:GC6\n')
x.before(C + 'RadioButton.java', '        float circleProgress;\n        if (progress <= 0.5f) {', '        if (icon == null && ' + on + ') { ' + G + 'GlassControls.radio(canvas, getMeasuredWidth() / 2f, getMeasuredHeight() / 2f, size, progress, color, checkedColor); return; } // NEKO:GC7\n')
K = C + 'SeekBarView.java'
x.before(K, '            canvas.drawCircle(thumbX + selectorWidth / 2, y + thumbSize / 2, currentRadius, outerPaint1);\n', '            if (' + on + ') ' + G + 'GlassControls.slider(canvas, thumbX + selectorWidth / 2f, y + thumbSize / 2f, (currentRadius - AndroidUtilities.dp(6)) / AndroidUtilities.dp(2), left, right, bottom - top, outerPaint1.getColor(), getThemedColor(Theme.key_player_progressBackground)); else // NEKO:GC8\n')
L = C + 'SlideChooseView.java'
x.before(L, '        canvas.drawCircle(cx, cy, AndroidUtilities.dp(12 * movingAnimated), paint);\n', '        if (!' + on + ') // NEKO:GC9\n')
x.before(L, '        canvas.drawCircle(cx, cy, AndroidUtilities.dp(6), paint);\n', '        if (' + on + ') ' + G + 'GlassControls.slider(canvas, cx, cy, movingAnimated, sideSide, getMeasuredWidth() - sideSide, AndroidUtilities.dp(2), paint.getColor(), getThemedColor(Theme.key_switchTrack)); else // NEKO:GC10\n')
x.before(C + 'ScaleStateListAnimator.java', '        AnimatorSet pressedAnimator = new AnimatorSet();\n', '        if (' + on + ') { ' + G + 'GlassPress.apply(view, scale); return; } // NEKO:GC11\n')
W = 'TMessagesProj/src/main/java/org/telegram/ui/Stories/recorder/ButtonWithCounterView.java'
x.sub(W, '    public void updateColors() {\n        if (!customBackgroundColor) {\n', '    public void updateColors() {\n        ' + G + 'GlassRim.set(this, filled, radiusDp); // NEKO:GC12\n        if (!customBackgroundColor) {\n')
V = C + 'glass/GlassTabView.java'
x.sub(V, '        if (selectedFactor > 0 && !skipDrawSelector) {\n', '        if (selectedFactor > 0 && !skipDrawSelector && !(' + on + ' && getParent() instanceof MainTabsLayout)) { // NEKO:GC13\n')
x.before(V, '    public void setSkipDrawSelector(boolean skipDrawSelector) {\n', '    public float pulled() { return hasGestureSelectedOverride ? gestureSelectedOverride : 0; } // NEKO:GC14\n\n')
M = 'TMessagesProj/src/main/java/org/telegram/ui/MainTabsLayout.java'
x.before(M, '        if (drawCustomSelector) {\n            final float x = animatedLongSelectedViewCenterX', '        if (' + on + ') { final float middle = animatedLongSelectedViewCenterX + animatedLongSelectedViewOffsetX; ' + G + 'GlassTabs.draw(canvas, this, drawCustomSelector, middle, getInterpolatedWidthByX(middle, this), resourcesProvider); } else // NEKO:GC15\n')
F = C + 'FilterTabsView.java'
x.after(F, '                    counterVisible = lerp(prevH, newH, animatingIndicatorProgress);\n', '                    if (' + on + ') { final float[] pill = ' + G + 'GlassMotion.pill(prevX, prevW, newX, newW, animatingIndicatorProgress); indicatorX += pill[0] - lerp(prevX, newX, animatingIndicatorProgress); indicatorWidth = pill[1] - pill[0]; } // NEKO:GC16\n')
x.sub(F, '            selectorDrawable.setAlpha(31);\n            selectorDrawable.draw(canvas);\n', '            selectorDrawable.setAlpha(31);\n            ' + G + 'GlassTabs.pill(canvas, selectorDrawable); // NEKO:GC17\n')
Z = C + 'ViewPagerFixed.java'
x.after(Z, '                            indicatorWidth = (int) (prevW + (newW - prevW) * animatingIndicatorProgress);\n', '                            if (' + on + ') { final float[] pill = ' + G + 'GlassMotion.pill(prevX, prevW, newX, newW, animatingIndicatorProgress); indicatorX += (int) (pill[0] - prevX - (newX - prevX) * animatingIndicatorProgress); indicatorWidth = (int) (pill[1] - pill[0]); } // NEKO:GC18\n')
x.sub(Z, '                            selectorDrawable.setAlpha(31);\n                            selectorDrawable.draw(canvas);\n', '                            selectorDrawable.setAlpha(31);\n                            ' + G + 'GlassTabs.pill(canvas, selectorDrawable); // NEKO:GC19\n')
Y = 'TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarPopupWindow.java'
x.sub(Y, '            windowAnimatorSet.start();\n        }\n    }\n', '            windowAnimatorSet.start();\n            ' + G + 'GlassMotion.open(content); // NEKO:GC20\n        }\n    }\n')
x.sub(Y, '        windowAnimatorSet.start();\n        return windowAnimatorSet;\n', '        windowAnimatorSet.start();\n        ' + G + 'GlassMotion.open(content); // NEKO:GC21\n        return windowAnimatorSet;\n')
x.finish()
