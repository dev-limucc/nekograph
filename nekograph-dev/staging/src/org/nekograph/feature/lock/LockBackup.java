package org.nekograph.feature.lock;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.nekograph.core.BackupPart;
import org.telegram.messenger.AndroidUtilities;

import java.util.HashSet;
import java.util.Set;

/** Which chats are hidden and which are locked. The codes are never saved: a chat is guarded again as soon as there is a new one. */
public final class LockBackup implements BackupPart.Own {

    @Override
    public JSONObject save(int account) throws JSONException {
        final Set<Long> locked = Vault.LOCKS.all(account), hidden = Vault.HIDDEN.all(account);
        return locked.isEmpty() && hidden.isEmpty() ? null : new JSONObject().put("locked", new JSONArray(locked)).put("hidden", new JSONArray(hidden));
    }

    /** Only adds: a chat that is guarded now stays so. */
    @Override
    public void load(int account, JSONObject saved) {
        for (long chat : chats(saved, "locked")) Vault.LOCKS.mark(account, chat, true);
        for (long chat : chats(saved, "hidden")) {
            Vault.HIDDEN.mark(account, chat, true);
            AndroidUtilities.runOnUIThread(() -> LockSettings.forget(account, chat));
        }
    }

    /** All of both kinds. */
    public static Set<Long> chats(JSONObject saved) {
        final Set<Long> all = chats(saved, "locked");
        all.addAll(chats(saved, "hidden"));
        return all;
    }

    private static Set<Long> chats(JSONObject saved, String kind) {
        final Set<Long> ids = new HashSet<>();
        final JSONArray list = saved.optJSONArray(kind);
        for (int i = 0; list != null && i < list.length(); i++) if (list.optLong(i) != 0) ids.add(list.optLong(i));
        return ids;
    }
}
