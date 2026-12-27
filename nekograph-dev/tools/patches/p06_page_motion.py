"""M2: Android page motion."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); L = 'TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java'; H = 'org.nekograph.Hook.'
x.sub(L, '                if (open) {\n                    float clampedInterpolated', f'                if (!preview && {H}pageStep(containerView, containerViewBack, open, animationProgress)) {{ }} else // NEKO:N1\n                if (open) {{\n                    float clampedInterpolated')
x.sub(L, 'float duration = preview && open ? 190.0f : 150.0f;', f'float duration = preview && open ? 190.0f : {H}pageDuration(150.0f); // NEKO:N1b')
x.after(L, '        containerViewBack.setScaleX(1.0f);\n        containerViewBack.setScaleY(1.0f);\n', f'        {H}pageReset(containerView, containerViewBack); // NEKO:N1c\n')
N2 = f'if ({H}androidBack()) {{ predictiveBackInProgress = predictiveBackHasProgress = predictiveBackLeft = true; predictiveBackY = ev.getY(); }} // NEKO:N2\n'
x.sub(L, 'startedTrackingX = (int) ev.getX();\n                            prepareForMoving();', 'startedTrackingX = (int) ev.getX();\n                            ' + N2 + '                            prepareForMoving();', 2)
x.sub(L, 'containerView.setTranslationX(dx / (float) getWidth() * (5 * dp(56)));', f'containerView.setTranslationX({H}backOffset(dx / (float) getWidth(), dx / (float) getWidth() * (5 * dp(56)))); // NEKO:N2b')
x.sub(L, 'setInnerTranslationX(dx / (float) getWidth() * (5 * dp(56)));', 'setInnerTranslationX(containerView.getTranslationX()); // NEKO:N2c')
x.sub(L, '                } else if (ev == null) {\n                    maybeStartTracking = false;', '                } else if (ev == null) {\n                    predictiveBackInProgress = false; // NEKO:N2d\n                    maybeStartTracking = false;')
x.sub(L, '        if (!backAnimation) {\n            distToMove = Math.abs(containerView.getMeasuredWidth() - x);', f'        if (!backAnimation && !overrideTransition && newBackTransitions()) overrideTransition = {H}pageExit(animatorSet, containerView, this); // NEKO:N3\n        if (!backAnimation) {{\n            distToMove = Math.abs(containerView.getMeasuredWidth() - x);')
x.sub(L, 'float opacity = MathUtils.clamp(widthOffset / (float) width, 0, 0.8f);', 'float opacity = MathUtils.clamp(widthOffset / (float) width, 0, 0.8f) * (predictiveBackInProgress ? containerView.getAlpha() : 1f); // NEKO:N3b')
x.finish()
