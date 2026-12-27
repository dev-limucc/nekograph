package org.nekograph.feature.lock;

import org.nekograph.core.Setting;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;

import java.util.function.BooleanSupplier;

/** How the pattern of one lock is drawn. */
public final class PatternLook {

    public static final PatternLook
            APP = new PatternLook("app", () -> !SharedConfig.passcodeHash.isEmpty() && PatternPad.isPattern(SharedConfig.passcodeType)),
            LOCKS = new PatternLook("lock", Vault.LOCKS),
            HIDDEN = new PatternLook("hidden", Vault.HIDDEN),
            ACCOUNTS = new PatternLook("accounts", Vault.ACCOUNTS);

    public final Setting vibrate, unseen, noError, size;

    /** Whoever looks on may not see more of the pattern than before. */
    private PatternLook(String name, Vault vault) {
        this(name, () -> vault.isSet() && PatternPad.isPattern(vault.type()));
        unseen.guard(vault::isSet, 1);
        noError.guard(vault::isSet, 1);
    }

    private PatternLook(String name, BooleanSupplier used) {
        vibrate = Setting.toggle(name + "_pattern_vibrate", R.string.NekoPatternVibrate, true).when(used);
        unseen = Setting.toggle(name + "_pattern_unseen", R.string.NekoPatternUnseen, false).info(R.string.NekoPatternUnseenInfo).when(used);
        noError = Setting.toggle(name + "_pattern_no_error", R.string.NekoPatternNoError, false).info(R.string.NekoPatternNoErrorInfo).when(used);
        size = Setting.pick(name + "_pattern_size", R.string.NekoPatternSize, 1, R.string.NekoPatternSize2, R.string.NekoPatternSize3, R.string.NekoPatternSize4, R.string.NekoPatternSize5).info(R.string.NekoPatternSizeInfo).when(used);
    }

    static PatternLook of(Vault vault) {
        return vault == Vault.LOCKS ? LOCKS : vault == Vault.HIDDEN ? HIDDEN : ACCOUNTS;
    }
}
