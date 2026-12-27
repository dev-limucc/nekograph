package org.nekograph.core;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** One box of the backup: settings, rows of our database, and what is kept anywhere else. */
public final class BackupPart {

    /** Both run on the thread of the database. */
    public interface Own {
        /** null when there is nothing to save */
        JSONObject save(int account) throws JSONException;

        /** Empty when the file has nothing of it. */
        void load(int account, JSONObject saved) throws JSONException;
    }

    public final String key;
    public final int title;
    public final boolean ofAccount;
    final List<BackupRows> rows = new ArrayList<>();
    final Map<String, Own> own = new LinkedHashMap<>();
    private Predicate<Setting> settings = s -> false;
    private String[] silent = {};
    boolean rest;

    private BackupPart(String key, int title, boolean ofAccount) {
        this.key = key;
        this.title = title;
        this.ofAccount = ofAccount;
    }

    /** Belongs to all accounts. */
    public static BackupPart app(String key, int title) {
        return new BackupPart(key, title, false);
    }

    public static BackupPart account(String key, int title) {
        return new BackupPart(key, title, true);
    }

    public BackupPart settings(Setting... ones) {
        return settings(Arrays.asList(ones)::contains);
    }

    public BackupPart settings(Predicate<Setting> which) {
        settings = which;
        return this;
    }

    /** All settings that none of the others has. */
    public BackupPart rest(List<BackupPart> others) {
        final List<BackupPart> known = new ArrayList<>(others);
        rest = true;
        return settings(s -> known.stream().noneMatch(part -> part.has(s)));
    }

    /** The settings of these pages tell that something is hidden: they are never saved, and what a file does not say of them stays as it is. */
    public BackupPart silentAbout(String... pages) {
        silent = pages;
        return this;
    }

    public BackupPart rows(BackupRows... tables) {
        Collections.addAll(rows, tables);
        return this;
    }

    public BackupPart own(String name, Own keeper) {
        own.put(name, keeper);
        return this;
    }

    boolean has(Setting s) {
        return s.perAccount == ofAccount && settings.test(s);
    }

    boolean isSilentAbout(Setting s) {
        for (String page : silent) {
            for (Section.Group g : SettingsRegistry.section(page).groups) if (Arrays.asList(g.settings).contains(s)) return true;
        }
        return false;
    }
}
