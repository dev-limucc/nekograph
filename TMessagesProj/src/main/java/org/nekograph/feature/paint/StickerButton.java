package org.nekograph.feature.paint;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.telegram.messenger.MediaController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.LayoutHelper;

import java.util.function.BooleanSupplier;

/** In front of "crop" in the photo editor: the photo goes out as a sticker. */
@SuppressLint("ViewConstructor")
public final class StickerButton extends ImageView {

    private MediaController.PhotoEntry photo;

    public StickerButton(LinearLayout tools, BooleanSupplier isWriting, Runnable choose) {
        super(tools.getContext());
        setScaleType(ScaleType.CENTER);
        setImageResource(R.drawable.msg_sticker);
        setBackground(Theme.createInsetRoundRectDrawable(0x10FFFFFF, dp(22), dp(4), dp(6)));
        setContentDescription(getString(R.string.NekoPaintSticker));
        setVisibility(GONE);
        setOnClickListener(v -> {
            if (photo == null || isWriting.getAsBoolean()) return;
            turn();
            if (photo.sticker) choose.run();
        });
        tools.addView(this, LayoutHelper.createLinear(48, 48));
    }

    /** Called for every picture that comes on the screen. */
    public void show(Object picture, ChatActivity chat, boolean offered) {
        photo = picture instanceof MediaController.PhotoEntry ? (MediaController.PhotoEntry) picture : null;
        final boolean fits = offered && photo != null && !photo.isVideo && chat != null && Painting.button.on() && StickerPhoto.isAllowed(chat) && chat.editingMessageObject == null && !chat.isEditingMessageMedia();
        setVisibility(fits ? VISIBLE : GONE);
        mark();
    }

    void turn() {
        photo.sticker = !photo.sticker;
        mark();
        Toast.makeText(getContext(), getString(photo.sticker ? R.string.NekoPaintSticker : R.string.NekoPaintPhoto), Toast.LENGTH_SHORT).show();
    }

    private void mark() {
        setColorFilter(photo != null && photo.sticker ? new PorterDuffColorFilter(Theme.getColor(Theme.key_chat_editMediaButton), PorterDuff.Mode.MULTIPLY) : null);
    }
}
