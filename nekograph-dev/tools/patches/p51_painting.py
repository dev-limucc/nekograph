"""The painting button in the input bar and its four tools in the official editor."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
O = 'TMessagesProj/src/main/java/org/telegram/ui/'
E = O + 'Components/ChatActivityEnterView.java'
L = O + 'Components/Paint/Views/LPhotoPaintView.java'
V = O + 'PhotoViewer.java'
x.before(E, '            attachButton = new ImageView(context) {\n', '            paintButton = org.nekograph.Hook.paintButton(attachLayout, parentFragment, isStories); // NEKO:PT1\n')
x.before(E, '    private void updateFieldRight(int attachVisible) {\n', '    private View paintButton; // NEKO:PT2\n\n')
x.sub(E, '            if (suggestButtonVisible) {\n                layoutParams.rightMargin += dp(48);\n            }\n', '            if (suggestButtonVisible) {\n                layoutParams.rightMargin += dp(48);\n            }\n            if (paintButton != null) layoutParams.rightMargin += dp(DEFAULT_HEIGHT); // NEKO:PT3\n', 1)
x.after(L, '        topLayout.addView(undoAllButton, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, 32, Gravity.RIGHT, 0, 0, 4, 0));\n', '        paintTools = org.nekograph.Hook.paintTools(topLayout, () -> getBitmap(null, null)); // NEKO:PT4\n')
x.before(L, '    private boolean zoomOutVisible = false;\n', '    private View paintTools; // NEKO:PT5\n')
x.before(L, '            zoomOutButton.animate().cancel();\n            zoomOutButton.animate().alpha(', '            if (paintTools != null) paintTools.setVisibility(shouldBeVisible ? GONE : VISIBLE); // NEKO:PT6\n')
x.sub(V, '        photoPaintView.maybeShowDismissalAlert(PhotoViewer.this, parentActivity, () -> switchToEditMode(EDIT_MODE_NONE));', '        photoPaintView.maybeShowDismissalAlert(PhotoViewer.this, parentActivity, () -> { if (org.nekograph.Hook.leavesPainting()) closePhoto(true, false); else switchToEditMode(EDIT_MODE_NONE); }); // NEKO:PT7', 1)
x.before(V, '    public void switchToEditMode(final int mode) {\n', '    public void setPaintingGround(Bitmap ground) { // NEKO:PT8\n        centerImage.setImageBitmap(ground);\n    }\n\n')
x.finish()
