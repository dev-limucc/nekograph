package org.nekograph.feature.links;

/** One entry of the Quick Links menu. */
public final class QuickLink {

    /** Stored numbers, in the order of the "Add" menu's meaning: never renumber. */
    public static final int FOLDER = 0, GAP = 1, SETTINGS = 2, APP = 3, LINK = 4, CHAT = 5, BOTS = 6;

    public final int id, type;
    /** Empty: the entry is called like the thing it opens. */
    public String name;
    /** Key of a settings section or of an entry of the main menu, an address, or a username. */
    public String data;
    /** Id of the folder it is in, 0 for none. */
    public int parent;
    /** The chat that it opens, 0 for none or a stranger. After a cold start few usernames are known. */
    public long dialog;
    public boolean shown = true;

    public QuickLink(int id, int type, String name, String data) {
        this.id = id;
        this.type = type;
        this.name = name;
        this.data = data;
    }

    boolean canBeNamed() {
        return type != GAP && type != BOTS;
    }
}
