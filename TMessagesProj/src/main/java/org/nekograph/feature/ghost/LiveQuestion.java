package org.nekograph.feature.ghost;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Dialog;
import android.content.Context;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Stories.PeerStoriesView;
import org.telegram.ui.Stories.StoryViewer;

import java.util.HashSet;
import java.util.Set;

/** The author of a live story sees everybody who joins it, in Ghost mode too. So the user is asked first, once for every live story. */
public final class LiveQuestion {

    /** Until the app ends. */
    private static final Set<String> joined = new HashSet<>();

    private LiveQuestion() {
    }

    /** @return whether the viewer must not join now; open is the dialog that it shows */
    public static boolean asks(StoryViewer viewer, Dialog open, Context context, long author, TL_stories.StoryItem story, TLRPC.InputGroupCall call) {
        if (!Ghost.hidesStories() || call == null || story.out || author == UserConfig.getInstance(viewer.currentAccount).getClientUserId()) return false;
        final String live = viewer.currentAccount + "_" + author + "_" + call.id;
        if (joined.contains(live)) return false;
        if (open != null && open.isShowing() || !viewer.isShown()) return true;
        final AlertDialog question = new AlertDialog.Builder(context, viewer.getResourceProvider())
                .setTitle(getString(R.string.NekoGhostLive))
                .setMessage(getString(R.string.NekoGhostLiveInfo))
                .setPositiveButton(getString(R.string.VoipChatJoin), (d, w) -> {
                    joined.add(live);
                    final PeerStoriesView page = viewer.getCurrentPeerView();
                    if (page != null && viewer.isShown()) page.updatePosition();
                })
                .setNegativeButton(getString(R.string.Cancel), null)
                .setOnCancelListener(d -> moveOn(viewer))
                .create();
        if (!viewer.showDialog(question)) AndroidUtilities.runOnUIThread(() -> moveOn(viewer));
        return true;
    }

    /** To the next story, or out of the viewer. */
    private static void moveOn(StoryViewer viewer) {
        if (viewer.isShown()) viewer.switchByTap(true);
    }
}
