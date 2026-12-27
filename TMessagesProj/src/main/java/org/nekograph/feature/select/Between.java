package org.nekograph.feature.select;

import org.telegram.messenger.Utilities;

import java.util.ArrayList;
import java.util.List;

/** "Select between": everything from the first to the last selected entry of a list becomes selected. */
public final class Between {

    private Between() {
    }

    public static <T> void select(List<? extends T> list, Utilities.CallbackReturn<T, Boolean> selected, Utilities.Callback<T> select) {
        // a copy: selecting may change the list
        final List<T> all = new ArrayList<>(list);
        int first = -1, last = -1;
        for (int i = 0; i < all.size(); i++) {
            if (!selected.run(all.get(i))) continue;
            if (first < 0) first = i;
            last = i;
        }
        for (int i = first + 1; i < last; i++) if (!selected.run(all.get(i))) select.run(all.get(i));
    }

    public static <T> void all(List<? extends T> list, Utilities.CallbackReturn<T, Boolean> selected, Utilities.Callback<T> select) {
        for (T t : new ArrayList<T>(list)) if (!selected.run(t)) select.run(t);
    }
}
