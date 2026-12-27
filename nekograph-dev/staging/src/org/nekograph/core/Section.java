package org.nekograph.core;

import java.util.ArrayList;
import java.util.List;

/** One settings screen: groups of settings, each group with an optional header. */
public final class Section {

    public static final class Group {
        public final int header;
        public final Setting[] settings;
        /** Under the card. */
        public int note;

        Group(int header, Setting[] settings) {
            this.header = header;
            this.settings = settings;
        }
    }

    public final String id;
    public final int title, info, icon, color;
    public final List<Group> groups = new ArrayList<>();
    /** On the first page: a new card with this header starts here. */
    public int header;
    /** Its row is the last one on the page of this section, not on the first page. */
    public String parent;
    /** Its settings are on the first page itself, not on a page of their own. */
    public boolean inline;
    /** Its row opens its only page at once. */
    public boolean direct;
    /** The switch at the end of its row on the first page. */
    public Setting power;

    public Section(String id, int title, int info, int icon, int color) {
        this.id = id;
        this.title = title;
        this.info = info;
        this.icon = icon;
        this.color = color;
    }

    public Section group(int header, Setting... settings) {
        groups.add(new Group(header, settings));
        return this;
    }

    public Section note(int res) {
        groups.get(groups.size() - 1).note = res;
        return this;
    }

    public Section inside(String section) {
        parent = section;
        return this;
    }

    public Section header(int res) {
        header = res;
        return this;
    }

    public Section inline() {
        inline = true;
        return this;
    }

    public Section direct() {
        direct = true;
        return this;
    }

    public Section power(Setting setting) {
        power = setting;
        return this;
    }

    /** The first row that is there now, or null. */
    public Setting first() {
        for (Group g : groups) {
            for (Setting s : g.settings) {
                if (s.isVisible()) return s;
            }
        }
        return null;
    }

    public boolean isEmpty() {
        return first() == null;
    }
}
