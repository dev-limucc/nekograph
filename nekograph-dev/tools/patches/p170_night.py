"""AV12, AV13, LG9, LG10, LG11, LG12, LG13, LG14: what goes wrong when the theme changes while a page is open. usage: p170_night.py <app> [--check]"""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
p = Patch(sys.argv[1])
p.sub('TMessagesProj/src/main/java/org/telegram/ui/ProfileActivity.java',
      '        arrayList.add(new ThemeDescription(avatarImage, 0, null, null, new Drawable[]{avatarDrawable}, null, Theme.key_avatar_backgroundInProfileBlue));\n',
      '        // NEKO:AV12 the letters of the picture keep the colour of the person\n')
# the blurred wallpaper learns the size of the page only when the page is measured
SOURCE = '            final GlassSource source = wallpaperBitmapProvider.updateSourceFromBackgroundViewDrawable(drawable);\n'
for page, indent, width in (('ChatActivity', '', 'getMeasuredWidth() - insetSystemLeft - insetSystemRight'), ('ChannelAdminLogActivity', '    ', 'getMeasuredWidth()')):
    p.after('TMessagesProj/src/main/java/org/telegram/ui/%s.java' % page, indent + SOURCE,
            indent + '            if (source instanceof GlassSourceBitmap && getMeasuredHeight() > 0) ((GlassSourceBitmap) source).setParentSize(%s, getMeasuredHeight(), 0); // NEKO:AV13 a picture that comes later is as large as the page too\n' % width)
# the keys of these two are not the ones the page is painted with
p.sub('TMessagesProj/src/main/java/org/telegram/ui/ContactsActivity.java',
      '            themeDescriptions.add(new ThemeDescription(fragmentView, ThemeDescription.FLAG_BACKGROUND, null, null, null, null, Theme.key_windowBackgroundWhite));\n',
      '            themeDescriptions.add(new ThemeDescription(fragmentView, ThemeDescription.FLAG_BACKGROUND, null, null, null, null, Theme.key_windowBackgroundGray)); // NEKO:LG9\n')
p.sub('TMessagesProj/src/main/java/org/telegram/ui/PasscodeActivity.java',
      '        themeDescriptions.add(new ThemeDescription(titleTextView, ThemeDescription.FLAG_TEXTCOLOR, null, null, null, null, Theme.key_windowBackgroundWhiteGrayText6));\n',
      '        themeDescriptions.add(new ThemeDescription(titleTextView, ThemeDescription.FLAG_TEXTCOLOR, null, null, null, null, Theme.key_windowBackgroundWhiteBlackText)); // NEKO:LG10\n')
# while the colours fade the strip under a page asked for the old one, and nobody asked again
p.after('TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java',
        '        themeAnimationValue = value;\n        applyAnimatedThemeKeys(value);\n',
        '        org.telegram.messenger.NotificationCenter.getGlobalInstance().postNotificationName(org.telegram.messenger.NotificationCenter.needCheckSystemBarColors, true); // NEKO:LG11 the strip under the page fades with it\n')
p.sub('TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java',
      '                int color = currentFragment != null && useCurrentFragment ? currentFragment.getNavigationBarColor() :',
      '                int color = currentFragment != null /* NEKO:LG12 && useCurrentFragment */ ? currentFragment.getNavigationBarColor() :')
p.after('TMessagesProj/src/main/java/org/telegram/ui/ActionBar/DrawerLayoutContainer.java',
        '                getChildAt(a).invalidate();\n',
        '                if (getChildAt(a) instanceof ActionBarLayout) ((ActionBarLayout) getChildAt(a)).containerView.invalidate(); // NEKO:LG13 it paints the strip\n')
# the attach menu lives as long as its chat
p.after('TMessagesProj/src/main/java/org/telegram/ui/ActionBar/BottomSheet.java',
        '    public void show() {\n        if (!AndroidUtilities.isSafeToShow(getContext())) return;\n',
        '        org.nekograph.Hook.sheetOpens(container); // NEKO:LG14\n')
p.finish()
