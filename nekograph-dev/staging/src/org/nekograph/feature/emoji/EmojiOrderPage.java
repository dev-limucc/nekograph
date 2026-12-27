package org.nekograph.feature.emoji;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.design.ManageCell;
import org.telegram.messenger.Emoji;
import org.telegram.messenger.R;
import org.telegram.ui.Components.AnimatedEmojiDrawable;
import org.telegram.ui.Components.BackupImageView;

public final class EmojiOrderPage extends OrderPage<String> {

    public EmojiOrderPage() {
        super(FavoriteEmojis.all());
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoFavEmojisOrder);
    }

    @Override
    protected int emptyText() {
        return R.string.NekoFavEmojisEmpty;
    }

    @Override
    protected void bind(ManageCell cell, String emoji, boolean divider) {
        final BackupImageView picture = cell.setPicture("", "", true, divider);
        final boolean animated = FavoriteEmojis.isAnimated(emoji);
        picture.setAnimatedEmojiDrawable(animated ? AnimatedEmojiDrawable.make(currentAccount, AnimatedEmojiDrawable.CACHE_TYPE_KEYBOARD, FavoriteEmojis.animated(emoji)) : null);
        if (!animated) picture.setImageDrawable(Emoji.getEmojiBigDrawable(emoji));
        cell.setContentDescription(emoji);
    }

    @Override
    protected void saveOrder() {
        FavoriteEmojis.save(items);
    }
}
