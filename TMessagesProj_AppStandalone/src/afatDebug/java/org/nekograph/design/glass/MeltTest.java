package org.nekograph.design.glass;

import android.view.View;
import android.view.ViewTreeObserver;

import org.nekograph.Proof;
import org.telegram.messenger.R;
import org.telegram.ui.Components.ChatActivityEnterView;

/** The send button melts in when it comes, once. Telegram can leave it there unseen, and nothing may move then. A chat is open. */
public final class MeltTest {

    /** Milliseconds: until a change is over, and how long the pictures are counted. */
    private static final int REST = 1500, COUNTED = 2000;
    /** Pictures in that time that something else may ask for. A movement asks for more than a hundred, on a busy test phone for forty. */
    private static final int FEW = 12;

    private static int drawn, before;
    private static boolean flowed;
    private static final ViewTreeObserver.OnDrawListener COUNT = () -> drawn++;

    private MeltTest() {
    }

    public static String run() {
        final Proof proof = new Proof("melt");
        final ChatActivityEnterView field = Proof.chat().getChatActivityEnterView();
        final View send = field.getSendButtonInternal();
        proof.then(0, () -> {
            field.getEditField().setCursorVisible(false);
            field.getViewTreeObserver().addOnDrawListener(COUNT);
            flowed = false;
        }).then(REST, () -> drawn = 0).then(COUNTED, () -> {
            before = drawn;
            send.setAlpha(0);
            send.setVisibility(View.VISIBLE);
            send.invalidate();
        }).then(REST, () -> drawn = 0).then(COUNTED, () -> rests("a send button that is left there unseen moves nothing")).then(0, () -> {
            send.setVisibility(View.GONE);
            field.setFieldText("Text");
            send.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
                @Override
                public boolean onPreDraw() {
                    flowed |= flows(send);
                    if (!flowed) return true;
                    send.getViewTreeObserver().removeOnPreDrawListener(this);
                    return true;
                }
            });
        }).then(REST, () -> {
            Proof.that(flowed == Glass.on(), "it melts in with the first letter, as glass", flowed + ", glass " + Glass.on());
            Proof.that(send.getVisibility() == View.VISIBLE && send.getAlpha() == 1 && !flows(send), "and is there", send.getAlpha());
            drawn = 0;
        }).then(COUNTED, () -> rests("and then rests")).then(0, () -> field.setFieldText("")).then(REST, () -> drawn = 0)
                .then(COUNTED, () -> rests("so does the microphone after it")).then(0, () -> {
                    field.getViewTreeObserver().removeOnDrawListener(COUNT);
                    field.getEditField().setCursorVisible(true);
                });
        return proof.run();
    }

    private static void rests(String claim) {
        Proof.that(drawn <= before + FEW, claim, drawn + " pictures in two seconds, before " + before);
    }

    private static boolean flows(View button) {
        final GlassMelt melt = (GlassMelt) button.getTag(R.id.neko_glass_melt);
        return melt != null && melt.flowing;
    }
}
