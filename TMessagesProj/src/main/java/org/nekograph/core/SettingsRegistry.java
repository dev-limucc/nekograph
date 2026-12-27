package org.nekograph.core;

import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;

import org.telegram.messenger.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

/** All settings in screen order. Feature code adds its section once at start-up; screens, search, backup and reset read from here. */
public final class SettingsRegistry {

    /** A page, or one row of it. */
    public static final class Hit {
        public final Section section;
        /** null for the page itself */
        public final Setting setting;
        private final int header;

        Hit(Section section, Setting setting, int header) {
            this.section = section;
            this.setting = setting;
            this.header = header;
        }

        /** Its name in a link. */
        public String key() {
            return setting == null ? section.id : setting.key;
        }

        /** Tells it from all others: a page and a row of it may have the same name. */
        public String id() {
            return setting == null ? section.id + "/" : setting.key;
        }

        public String title() {
            return getString(setting == null ? section.title : setting.title);
        }

        /** The page that it is on. */
        public String place() {
            return getString(setting != null ? section.title : section.parent != null ? section(section.parent).title : R.string.NekoSettings);
        }

        private boolean has(String[] words) {
            final String text = plain(title() + (setting == null ? "" : ' ' + (setting.info != 0 ? getString(setting.info) : "") + ' ' + (header != 0 ? getString(header) : "") + ' ' + place() + ' ' + setting.keywords + (setting.inside == null ? "" : ' ' + setting.inside.get())));
            for (String word : words) if (!text.contains(word)) return false;
            return true;
        }
    }

    private static final List<Section> sections = new ArrayList<>();
    private static final HashSet<String> keys = new HashSet<>();

    private SettingsRegistry() {
    }

    public static void add(Section section) {
        for (Section.Group g : section.groups) {
            for (Setting s : g.settings) {
                if (!keys.add(s.key)) throw new IllegalStateException("setting declared twice: " + s.key);
            }
        }
        sections.add(section);
    }

    public static List<Section> sections() {
        return Collections.unmodifiableList(sections);
    }

    static List<Setting> all() {
        final List<Setting> all = new ArrayList<>();
        for (Section section : sections) {
            for (Section.Group g : section.groups) Collections.addAll(all, g.settings);
        }
        return all;
    }

    public static Section section(String id) {
        for (Section s : sections) {
            if (s.id.equals(id)) return s;
        }
        return null;
    }

    public static Hit find(String key) {
        for (Section section : sections) {
            for (Section.Group g : section.groups) {
                for (Setting s : g.settings) {
                    if (s.key.equals(key)) return new Hit(section, s, g.header);
                }
            }
        }
        return null;
    }

    /** What a link names: a page by its id, or a row by its key. */
    public static Hit named(String name) {
        final Section section = section(name);
        return section != null ? new Hit(section, null, 0) : find(name);
    }

    /** All that can be found: the pages, then the rows, also those that wait for a switch. A page without a row of its own, or that is one editor, is found by its rows. What a page says about itself is not a row. */
    public static List<Hit> hits() {
        final List<Hit> hits = new ArrayList<>();
        for (Section section : sections) if (!section.inline && !section.direct && !section.isEmpty()) hits.add(new Hit(section, null, 0));
        for (Section section : sections) {
            for (Section.Group g : section.groups) {
                for (Setting s : g.settings) if (s.row() != null && (s.view == null || s.title != section.title)) hits.add(new Hit(section, s, g.header));
            }
        }
        return hits;
    }

    /** Every word of the query must be in the title, the description, the names of the card and of the page, or the keywords. */
    public static List<Hit> search(String query) {
        final List<Hit> hits = new ArrayList<>();
        final String[] words = plain(query.trim()).split("\\s+");
        if (words.length == 0 || TextUtils.isEmpty(words[0])) return hits;
        for (Hit hit : hits()) if (hit.has(words)) hits.add(hit);
        return hits;
    }

    /** Small letters, and the marks of Uzbek (oʻ, gʻ, ʼ) as they are typed. */
    private static String plain(String text) {
        return text.toLowerCase(Locale.ROOT).replace('ʻ', '\'').replace('ʼ', '\'').replace('‘', '\'').replace('’', '\'').replace('`', '\'');
    }

    /** section == null resets everything that needs no code; the page of a section has asked for its own. Returns whether something changed that needs a restart. */
    public static boolean reset(Section section, int account) {
        boolean restart = false;
        for (Section one : new ArrayList<>(sections)) {
            if (section != null && one != section) continue;
            for (Section.Group g : one.groups) {
                for (Setting s : g.settings) if (section != null || s.takes(null)) restart |= s.reset(account) && s.needsRestart;
            }
        }
        return restart;
    }
}
