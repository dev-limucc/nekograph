package org.nekograph.core;

import org.nekograph.Check;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.List;

/** No sign is cut in half: not in short texts, not as the letter of a contact. */
public final class TextsTest {

    private static final String SMILE = "\ud83d\ude00", FAMILY = "\ud83d\udc68\u200d\ud83d\udc69\u200d\ud83d\udc67", UZ = "\ud83c\uddfa\ud83c\uddff", DE = "\ud83c\udde9\ud83c\uddea", SCRIPT_X = "\ud835\udcb3";

    private TextsTest() {
    }

    public static void run(int account) {
        Check.same("a plain text", "abcd", Texts.head("abcdef", 4));
        Check.same("a short text", "abc", Texts.head("abc", 4));
        Check.same("nothing", null, Texts.head(null, 4));
        Check.same("an emoji on the edge", "abc", Texts.head("abc" + SMILE + "def", 4));
        Check.same("a family on the edge", "ab", Texts.head("ab" + FAMILY + "cd", 5));
        Check.same("two flags", UZ, Texts.head(UZ + DE, 6));
        Check.same("a letter of two characters", "a", Texts.head("a" + SCRIPT_X + "b", 2));
        Check.same("the first sign stays whole", SMILE, Texts.head(SMILE + SMILE, 1));
        Check.same("shortened: it fits", "abc" + SMILE, Texts.shortened("abc" + SMILE, 5));
        Check.same("shortened: an emoji on the edge", "abc…", Texts.shortened("abc" + SMILE + "def", 4));

        Check.same("letter: emoji", SMILE, ContactsController.Contact.getLetter(SMILE + " Ann", ""));
        Check.same("letter: family", FAMILY, ContactsController.Contact.getLetter(FAMILY + "x", ""));
        Check.same("letter: two characters", SCRIPT_X, ContactsController.Contact.getLetter(SCRIPT_X + "yz", ""));
        Check.same("letter: plain", "A", ContactsController.Contact.getLetter("Ann", "Lee"));
        Check.same("letter: last name", "L", ContactsController.Contact.getLetter("", "Lee"));
        Check.same("letter: no name", "#", ContactsController.Contact.getLetter("", ""));
        Check.same("a short name", "Ann " + SMILE, ContactsController.formatName("Ann", SMILE + " Smith", 5));
        sections(account);
    }

    /** The list of contacts makes its sections with the same letter. */
    private static void sections(int account) {
        final ContactsController contacts = ContactsController.getInstance(account);
        final ArrayList<TLRPC.TL_contact> before = new ArrayList<>(contacts.contacts);
        contacts.contacts.clear();
        final String[] names = {SMILE + " Ann", SMILE + " Bob", UZ + " Carl", "Dora"};
        for (int i = 0; i < names.length; i++) {
            final TLRPC.User user = new TLRPC.TL_user();
            user.id = 880_000_190L + i;
            user.first_name = names[i];
            user.contact = true;
            user.flags = 2;
            MessagesController.getInstance(account).putUser(user, false);
            final TLRPC.TL_contact row = new TLRPC.TL_contact();
            row.user_id = user.id;
            contacts.contacts.add(row);
        }
        contacts.nekoRebuildSections();
        final StringBuilder got = new StringBuilder();
        for (String letter : new String[]{SMILE, UZ, "D"}) {
            final List<TLRPC.TL_contact> section = contacts.usersSectionsDict.get(letter);
            got.append(section == null ? 0 : section.size()).append(' ');
        }
        Check.same("sections of the contacts", "2 1 1 of 3", got + "of " + contacts.sortedUsersSectionsArray.size());
        contacts.contacts.clear();
        contacts.contacts.addAll(before);
        contacts.nekoRebuildSections();
    }
}
