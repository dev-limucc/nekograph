package org.nekograph.feature.lock;

import org.telegram.messenger.ContactsController;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/** The contacts that can be sent from the attach menu. A phone number that belongs to no known user has nothing to hide. UI thread. */
public final class PhoneBook {

    private final int account;
    private HashMap<String, ArrayList<Object>> source, sections;
    private ArrayList<String> letters;

    public PhoneBook(int account) {
        this.account = account;
    }

    /** Telegram moves a contact within its lists too, so the next question looks at them again. */
    public void changed() {
        source = null;
    }

    public HashMap<String, ArrayList<Object>> sections() {
        final ContactsController all = ContactsController.getInstance(account);
        if (source == all.phoneBookSectionsDict) return sections;
        source = sections = all.phoneBookSectionsDict;
        letters = all.phoneBookSectionsArray;
        if (LockLists.isComplete(account)) return sections;
        sections = new HashMap<>();
        for (Map.Entry<String, ArrayList<Object>> one : source.entrySet()) {
            final ArrayList<Object> people = LockLists.shown(account, one.getValue(), PhoneBook::id);
            if (!people.isEmpty()) sections.put(one.getKey(), people);
        }
        letters = new ArrayList<>(letters);
        letters.removeIf(letter -> !sections.containsKey(letter));
        return sections;
    }

    public ArrayList<String> letters() {
        sections();
        return letters;
    }

    /** 0 for a number that is no user. */
    public static long id(Object contact) {
        final TLRPC.User user = contact instanceof ContactsController.Contact ? ((ContactsController.Contact) contact).user : (TLRPC.User) contact;
        return user == null ? 0 : user.id;
    }
}
