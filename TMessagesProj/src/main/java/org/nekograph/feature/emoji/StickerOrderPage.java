package org.nekograph.feature.emoji;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.design.ManageCell;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;

public final class StickerOrderPage extends OrderPage<TLRPC.Document> {

    public StickerOrderPage() {
        super(MediaDataController.getInstance(UserConfig.selectedAccount).getRecentStickers(MediaDataController.TYPE_FAVE));
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoFavStickersOrder);
    }

    @Override
    protected int emptyText() {
        return R.string.NekoFavStickersEmpty;
    }

    @Override
    protected void bind(ManageCell cell, TLRPC.Document sticker, boolean divider) {
        cell.setPicture("", "", true, divider).setImage(ImageLocation.getForDocument(sticker), "40_40", null, null, sticker);
    }

    @Override
    protected void onRemoved(TLRPC.Document sticker) {
        remove(getCurrentAccount(), sticker);
    }

    static void remove(int account, TLRPC.Document sticker) {
        // with "fav" Telegram asks the server for a new reference when this one is too old
        MediaDataController.getInstance(account).addRecentSticker(MediaDataController.TYPE_FAVE, "fav", sticker, 0, true);
    }

    /** The one that was sent last comes first on the server. */
    @Override
    protected void saveOrder() {
        getMediaDataController().setFavorites(items);
        for (int i = items.size() - 1; i >= 0; i--) {
            final TLRPC.Document sticker = items.get(i);
            final TLMethod_messages_faveSticker request = new TLMethod_messages_faveSticker();
            request.id = new TLGen_InputDocument_inputDocument();
            request.id.id = sticker.id;
            request.id.access_hash = sticker.access_hash;
            request.id.file_reference = sticker.file_reference == null ? new byte[0] : sticker.file_reference;
            getConnectionsManager().sendRequest(request, null);
        }
    }
}
