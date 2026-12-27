package org.nekograph.design;

import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;

import java.util.ArrayList;
import java.util.List;

/** A dialog with a list of actions. */
public final class Choices {

    private final List<CharSequence> names = new ArrayList<>();
    private final List<Integer> icons = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();
    private final List<Integer> red = new ArrayList<>();
    private CharSequence text;


    public Choices add(CharSequence name, Runnable action) {
        return add(0, name, action);
    }

    public Choices add(int icon, CharSequence name, Runnable action) {
        names.add(name);
        icons.add(icon);
        actions.add(action);
        return this;
    }

    /** Stands above the actions of a dialog. */
    public Choices text(CharSequence text) {
        this.text = text;
        return this;
    }

    /** The last one is dangerous. */
    public Choices red() {
        red.add(names.size() - 1);
        return this;
    }

    public int size() {
        return names.size();
    }

    /** False when the page can show nothing now. */
    public boolean show(BaseFragment page, CharSequence title) {
        if (page.getParentActivity() == null) return false;
        final AlertDialog dialog = dialog(page, title);
        if (page.showDialog(dialog) == null) return false;
        redden(page, dialog);
        return true;
    }

    /** The same without closing a sheet that is open. */
    public void over(BaseFragment page, CharSequence title) {
        if (page.getParentActivity() == null) return;
        final AlertDialog dialog = dialog(page, title);
        dialog.show();
        redden(page, dialog);
    }

    private AlertDialog dialog(BaseFragment page, CharSequence title) {
        return new AlertDialog.Builder(page.getParentActivity(), page.getResourceProvider()).setTitle(title).setMessage(text)
                .setItems(names.toArray(new CharSequence[0]), images(), (d, i) -> actions.get(i).run()).create();
    }

    private void redden(BaseFragment page, AlertDialog dialog) {
        for (int i : red) dialog.setItemColor(i, page.getThemedColor(Theme.key_text_RedBold), page.getThemedColor(Theme.key_text_RedRegular));
    }

    /** The same from the bottom edge. */
    public void sheet(BaseFragment page) {
        sheet(page, null);
    }

    public void sheet(BaseFragment page, CharSequence title) {
        if (page.getParentActivity() == null) return;
        final BottomSheet sheet = new BottomSheet.Builder(page.getParentActivity(), false, page.getResourceProvider()).setTitle(title).setTitleMultipleLines(title != null)
                .setItems(names.toArray(new CharSequence[0]), images(), (d, i) -> actions.get(i).run()).create();
        page.showDialog(sheet);
        for (int i : red) sheet.setItemColor(i, page.getThemedColor(Theme.key_text_RedBold), page.getThemedColor(Theme.key_text_RedRegular));
    }

    private int[] images() {
        return icons.stream().mapToInt(i -> i).toArray();
    }
}
