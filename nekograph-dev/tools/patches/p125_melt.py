"""Glass that melts: round buttons of a chat, camera button of the list, send button, header menus."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/ui/'
G = 'org.nekograph.design.glass.'

F = U + 'Components/blur3/drawable/BlurredBackgroundDrawable.java'
x.before(F, '    private boolean liquidGlassEffectAllowed;\n', f'    public {G}GlassMelt melt; // NEKO:GC23\n')
x.after(F, '        Impl impl = resolveImpl();\n', '        if (melt != null && melt.draw(canvas, boundProps.boundsWithPadding, source, getSourceOffsetX(), getSourceOffsetY(), boundProps.liquidIntensity, boundProps.liquidIndex, backgroundColor, Theme.multAlpha(shadowColor, shadowAlpha), shadowLayerRadius, shadowLayerDy)) return; // NEKO:GC24\n')

F = U + 'Components/chat/buttons/ChatActivityBlurredRoundButton.java'
x.after(F, '        backgroundDrawable.setRadius(dp(BUTTON_SIZE / 2f));\n', f'        {G}GlassMelt.piece(this, drawable); // NEKO:GC25\n')

F = U + 'Components/chat/layouts/ChatActivitySideControlsButtonsLayout.java'
x.before(F, '            final int height = dp(44);\n', f'            if (buttonId != BUTTON_ATTACH && visibility > 0) {G}GlassMelt.inColumn(this, holder.button, holder.visibilityAnimator.getValue(), visibility, totalHeight); // NEKO:GC26\n')

F = U + 'ChatActivity.java'
x.after(F, '            contentView.addView(sideControlsButtonsLayout, indexToAdd, LayoutHelper.createFrame(57, 300, Gravity.RIGHT | Gravity.BOTTOM));\n', f'            {G}GlassMelt.column(sideControlsButtonsLayout, chatInputViewsContainer.blurredBackgroundDrawable); // NEKO:GC27\n')

F = U + 'Components/FragmentFloatingButton.java'
x.after(F, '            iBlur3Background.setPadding(dp(5.66f));\n', f'            {G}GlassMelt.piece(this, iBlur3Background); // NEKO:GC28\n')
x.after(F, '        if (id == ANIMATOR_ID_BUTTON_VISIBLE) {\n', f'            final float over = isSubButton ? {G}GlassMelt.over(this, animatorButtonVisible.getValue(), factor) : -1; if (over >= 0) {{ setAdditionalTranslationY(over); setClickable(factor >= 0.99f); return; }} // NEKO:GC29\n')

F = U + 'Components/ChatActivityEnterView.java'
x.before(F, '                    canvas.drawRoundRect(backgroundRect, r, r, paint);\n', f'                    if ({G}Glass.on()) {G}GlassMelt.circle(this, canvas, backgroundRect, r, paint); else // NEKO:GC30\n')
x.before(F, '                canvas.drawRoundRect(backgroundRect, dp(RADIUS), dp(RADIUS), backgroundPaint);\n', f'                if ({G}Glass.on()) {{ {G}GlassMelt.send(this); {G}GlassMelt.circle(this, canvas, backgroundRect, dp(RADIUS), backgroundPaint); }} else // NEKO:GC31\n')

F = U + 'ActionBar/ActionBarMenuItem.java'
x.after(F, '    SimpleActionBarMenuOverlay getSubMenuOverlay() {\n', f'        if (subMenuOverlayProvider == null) return {G}GlassMenu.overlay(parentMenu != null && parentMenu.parentActionBar != null ? parentMenu.parentActionBar.parentFragment : null); // NEKO:GC32\n')
x.after(F, '    MenuOverlayHost getSubMenuOverlayHost() {\n', '        if (subMenuOverlayProvider == null) return getSubMenuOverlay() != null ? parentMenu.parentActionBar : null; // NEKO:GC33\n')

F = U + 'ActionBar/ActionBar.java'
x.before(F, '        if (factory == null) {\n            return null;\n', f'        if (factory == null) return {G}GlassMenu.glass(); // NEKO:GC34\n')
x.after(F, '    public BlurredBackgroundColorProvider getMenuGlassColorProvider() {\n', f'        if (glassColorProvider == null) glassColorProvider = {G}GlassMenu.colors(resourcesProvider); // NEKO:GC35\n')
x.finish()
