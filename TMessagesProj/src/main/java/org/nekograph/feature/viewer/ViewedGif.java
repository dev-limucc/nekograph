package org.nekograph.feature.viewer;

import org.nekograph.feature.message.MediaHabits;
import org.telegram.messenger.MessageObject;

import java.util.ArrayList;

/** A GIF the viewer plays with the bar of a video; a real .gif file is no video. */
public final class ViewedGif extends MessageObject {
    private ViewedGif(MessageObject gif) {
        super(gif.currentAccount, gif.messageOwner, false, true);
        scheduled = gif.scheduled;
        eventId = gif.eventId;
    }

    @Override
    public boolean isVideo() {
        return true;
    }

    public static MessageObject of(MessageObject message) {
        return message != null && MediaHabits.gifBar.on() && message.isNewGif() && !message.isSponsored() && !message.isSecretMedia() && !(message instanceof ViewedGif) ? new ViewedGif(message) : message;
    }

    public static ArrayList<MessageObject> of(ArrayList<MessageObject> messages) {
        if (messages == null || !MediaHabits.gifBar.on()) return messages;
        final ArrayList<MessageObject> viewed = new ArrayList<>(messages.size());
        for (MessageObject message : messages) viewed.add(of(message));
        return viewed;
    }
}
