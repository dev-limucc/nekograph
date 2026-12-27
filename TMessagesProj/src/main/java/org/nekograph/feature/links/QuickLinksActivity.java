package org.nekograph.feature.links;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.nekograph.core.Section;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.design.Ask;
import org.nekograph.design.Choices;
import org.nekograph.design.ManageCell;
import org.nekograph.design.ManagePage;
import org.nekograph.design.TextPrompt;
import org.nekograph.feature.chatlist.MainMenu;
import org.nekograph.items.ItemSet;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ItemOptions;

import java.util.List;
import java.util.function.Consumer;

/** The entries of Quick Links: tap shows or hides, hold and drag sorts, gear changes, bin removes, plus adds. */
public final class QuickLinksActivity extends ManagePage<QuickLink> {

    private static final int RESET = 1;

    /** All of them, and those that may be seen now. */
    private List<QuickLink> links, shown;

    @Override
    public boolean onFragmentCreate() {
        links = QuickLinks.load();
        shown = QuickLinks.shown(links);
        return super.onFragmentCreate();
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoLinks);
    }

    @Override
    protected int infoText() {
        return R.string.NekoLinksInfo;
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        super.fillMenu(menu);
        menu.addItem(RESET, R.drawable.msg_reset).setContentDescription(getString(R.string.NekoReset));
    }

    @Override
    protected void onMenu(int id) {
        if (id != RESET) {
            super.onMenu(id);
            return;
        }
        Ask.confirm(this, getString(R.string.NekoReset), getString(R.string.NekoDmSure), getString(R.string.Reset), true, () -> {
            QuickLinks.reset();
            links = QuickLinks.load();
            changed();
        });
    }

    @Override
    protected List<QuickLink> rows() {
        return shown;
    }

    @Override
    protected void saveOrder() {
        links = QuickLinks.ordered(shown, links);
        QuickLinks.save(links);
    }

    @Override
    protected void bind(ManageCell cell, QuickLink l, boolean divider) {
        cell.set(QuickLinks.icon(l), QuickLinks.title(l), kind(l), 0, null, true, divider);
        cell.setOff(!l.shown);
    }

    @Override
    protected void onTap(QuickLink l) {
        l.shown = !l.shown;
        for (QuickLink child : links) {
            if (l.type == QuickLink.FOLDER && child.parent == l.id) child.shown = l.shown;
        }
        changed();
    }

    private void changed() {
        QuickLinks.save(links);
        shown = QuickLinks.shown(links);
        refresh();
    }

    @Override
    protected void onAdd(View anchor) {
        final ItemOptions o = ItemOptions.makeOptions(this, anchor);
        o.add(R.drawable.msg_list, getString(R.string.NekoItemGap), () -> insert(new QuickLink(QuickLinks.nextId(links), QuickLink.GAP, "", "")));
        o.add(R.drawable.msg_folders, getString(R.string.NekoLinksFolder), () -> askName("", R.string.Add, true, name -> insert(new QuickLink(QuickLinks.nextId(links), QuickLink.FOLDER, name, ""))));
        o.add(R.drawable.msg_link, getString(R.string.NekoLinksLink), () -> create(QuickLink.LINK));
        o.add(R.drawable.msg_discussion, getString(R.string.NekoLinksChat), () -> create(QuickLink.CHAT));
        o.add(R.drawable.msg_bot, getString(R.string.NekoMiniApps), () -> insert(new QuickLink(QuickLinks.nextId(links), QuickLink.BOTS, "", "")));
        o.add(R.drawable.msg_settings, getString(R.string.NekoLinksSettings), () -> create(QuickLink.SETTINGS));
        o.add(R.drawable.msg_customize, getString(R.string.NekoLinksApp), () -> create(QuickLink.APP));
        o.show();
    }

    /** First what it opens, then what it is called. A page of the app has a name already, in every language: it may stay without one. */
    private void create(int type) {
        final boolean page = type == QuickLink.APP || type == QuickLink.SETTINGS;
        askData(type, "", R.string.Add, data -> askName(page ? "" : data, R.string.Add, !page, name -> insert(new QuickLink(QuickLinks.nextId(links), type, name, data))));
    }

    private void askName(String name, int button, boolean needed, Consumer<String> done) {
        TextPrompt.show(this, getString(R.string.NekoLinksName), name, button, TextPrompt.NAME, text -> {
            if (needed && text.isEmpty()) return false;
            done.accept(text);
            return true;
        });
    }

    private void askData(int type, String now, int button, Consumer<String> done) {
        // the next prompt opens when this one has closed
        final Consumer<String> then = data -> AndroidUtilities.runOnUIThread(() -> done.accept(data), 200);
        if (type == QuickLink.LINK || type == QuickLink.CHAT) {
            final boolean link = type == QuickLink.LINK;
            TextPrompt.show(this, getString(link ? R.string.NekoLinksAddress : R.string.NekoLinksUsername), now, button, TextPrompt.ADDRESS, link ? R.string.NekoLinksBadAddress : R.string.NekoLinksBadUsername, text -> {
                final String data = link ? QuickLinks.address(text) : QuickLinks.username(text);
                if (data != null) then.accept(data);
                return data != null;
            });
            return;
        }
        final Choices choices = new Choices();
        if (type == QuickLink.SETTINGS) {
            for (Section s : SettingsRegistry.sections()) choices.add(s.icon, getString(s.title), () -> then.accept(s.id));
        } else {
            for (ItemSet.Item item : MainMenu.SET.all()) {
                if (QuickLinks.offers(item)) choices.add(MainMenu.icon(item), MainMenu.label(item), () -> then.accept(item.key));
            }
        }
        choices.show(this, getString(type == QuickLink.SETTINGS ? R.string.NekoLinksSettings : R.string.NekoLinksApp));
    }

    private void insert(QuickLink l) {
        links.add(l);
        changed();
        scrollToEnd();
        BulletinFactory.of(this).createSuccessBulletin(getString(R.string.NekoLinksAdded)).show();
    }

    @Override
    protected void onGear(QuickLink l, View anchor) {
        final ItemOptions o = ItemOptions.makeOptions(this, anchor);
        if (l.type != QuickLink.FOLDER) o.add(R.drawable.msg_folders, getString(R.string.NekoLinksParent), () -> chooseFolder(l));
        if (l.canBeNamed()) {
            o.add(R.drawable.msg_edit, getString(R.string.NekoLinksName), () -> askName(l.name, R.string.Change, l.type == QuickLink.FOLDER, name -> {
                l.name = name;
                changed();
            }));
            if (l.type != QuickLink.FOLDER) o.add(R.drawable.msg_settings, getString(R.string.NekoLinksOpens), () -> askData(l.type, l.data, R.string.Change, data -> {
                l.data = data;
                l.dialog = 0;
                changed();
            }));
        }
        o.add(R.drawable.msg_delete, getString(R.string.Delete), true, () -> onBin(l));
        o.show();
    }

    private void chooseFolder(QuickLink l) {
        final Choices choices = new Choices().add(getString(R.string.NekoLinksNoFolder), () -> moveTo(l, 0));
        for (QuickLink f : links) {
            if (f.type == QuickLink.FOLDER) choices.add(QuickLinks.title(f), () -> moveTo(l, f.id));
        }
        if (choices.size() == 1) BulletinFactory.of(this).createErrorBulletin(getString(R.string.NekoLinksNoFolders)).show();
        else choices.show(this, getString(R.string.NekoLinksParent));
    }

    private void moveTo(QuickLink l, int folder) {
        l.parent = folder;
        changed();
    }

    @Override
    protected void onBin(QuickLink l) {
        Ask.confirm(this, QuickLinks.title(l), getString(R.string.NekoDmSure), getString(R.string.Delete), true, () -> {
            QuickLinks.remove(links, l);
            changed();
        });
    }

    private String kind(QuickLink l) {
        final int[] names = {R.string.NekoLinksFolder, R.string.NekoItemGap, R.string.NekoLinksSettings, R.string.NekoLinksApp, R.string.NekoLinksLink, R.string.NekoLinksChat, R.string.NekoMiniApps};
        final QuickLink folder = l.parent == 0 ? null : QuickLinks.folder(links, l.parent);
        final String kind = getString(names[l.type]);
        return folder == null ? kind : kind + " · " + QuickLinks.title(folder);
    }
}
