"""Special items, cache and ID in the menu of a profile; the folder sheet opens from any page."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/'
P = J + 'ui/ProfileActivity.java'; M = 'org.nekograph.feature.profile.ProfileMenu'
x.before(P, """        if (!isPulledDown) {
            otherItem.hideSubItem(gallery_menu_save);
""", f"        if (!myProfile && !isTopic) {M}.add(this, otherItem, getDialogId()); // NEKO:PM1\n")
x.sub(P, "                } else if (id == block_contact) {\n                    onBlockContactClicked(false);", f"                }} else if ({M}.click(ProfileActivity.this, id, getDialogId())) {{ // NEKO:PM2\n                }} else if (id == block_contact) {{\n                    onBlockContactClicked(false);")
F = J + 'ui/Components/FiltersListBottomSheet.java'
x.sub(F, '    private final DialogsActivity fragment;', '    private final BaseFragment fragment; // NEKO:PM3')
x.sub(F, '    public FiltersListBottomSheet(DialogsActivity baseFragment,', '    public FiltersListBottomSheet(BaseFragment baseFragment,')
x.before(J + 'messenger/FilePathDatabase.java', '    private String shield(String path) {', """    public ArrayList<String> nekoPaths(long dialog) { // NEKO:PM4
        final ArrayList<String> paths = new ArrayList<>();
        ensureDatabaseCreated();
        try {
            final SQLiteCursor cursor = database.queryFinalized("SELECT path FROM paths_by_dialog_id WHERE dialog_id = " + dialog);
            while (cursor.next()) paths.add(cursor.stringValue(0));
            cursor.dispose();
        } catch (Exception e) {
            FileLog.e(e);
        }
        return paths;
    }

""")
x.finish()
