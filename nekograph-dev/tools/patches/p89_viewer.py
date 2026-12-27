"""QR code and text of a picture in the menu of the media viewer."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/ui/PhotoViewer.java'
V = 'org.nekograph.feature.viewer.ViewerMenu'
x.before(P, '        menuItem.addSubItem(gallery_menu_openin, R.drawable.msg_openin,', f'        {V}.add(menuItem, parentActivity); // NEKO:VM1\n')
x.after(P, '''        menuItem.setSubMenuDelegate(new ActionBarMenuItem.ActionBarSubMenuItemDelegate() {
            @Override
            public void onShowSubMenu() {
''', f'                {V}.show(menuItem, allowShare && (currentMessageObject != null ? currentMessageObject.isPhoto() : currentFileLocation != null && currentFileLocation == currentFileLocationVideo)); // NEKO:VM2\n')
x.sub(P, '                } else if (id == gallery_menu_paint) {', f'                }} else if ({V}.click(id, parentActivity, containerView, resourcesProvider, nekoFile(), PhotoViewer.this::showDownloadAlert, PhotoViewer.this::showAlertDialog)) {{ // NEKO:VM3\n                }} else if (id == gallery_menu_paint) {{')
x.before(P, '    private void onSharePressed() {', '''    private File nekoFile() { // NEKO:VM4
        File f = null;
        if (currentMessageObject != null) {
            if (!TextUtils.isEmpty(currentMessageObject.messageOwner.attachPath)) f = new File(currentMessageObject.messageOwner.attachPath);
            if (f == null || !f.exists()) f = FileLoader.getInstance(currentAccount).getPathToMessage(currentMessageObject.messageOwner);
        } else if (currentFileLocation != null) {
            f = FileLoader.getInstance(currentAccount).getPathToAttach(getFileLocation(currentFileLocation), getFileLocationExt(currentFileLocation), avatarsDialogId != 0 || isEvent);
        }
        return f == null || f.exists() ? f : new File(FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE), f.getName());
    }

''')
x.finish()
