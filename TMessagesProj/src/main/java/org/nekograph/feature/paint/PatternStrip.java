package org.nekograph.feature.paint;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.design.Rows;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.PatternCell;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.utils.wallpaper.WallpaperMaskLoader;
import org.telegram.utils.wallpaper.drawable.MotionBackgroundDrawable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The patterns of Telegram's own chat backgrounds in a row; asks for them the way its background page does. */
@SuppressLint("ViewConstructor")
final class PatternStrip extends RecyclerListView implements NotificationCenter.NotificationCenterDelegate, PatternCell.PatternCellDelegate {

    private static final int LARGEST = 1920;

    private final int account;
    private final Gradient gradient;
    private final List<TLRPC.TL_wallPaper> patterns = new ArrayList<>();
    /** The tapped one; it is the gradient's as soon as its picture is there. */
    private TLRPC.TL_wallPaper wanted;

    PatternStrip(Context context, Theme.ResourcesProvider colors, int account, Gradient gradient, Runnable changed) {
        super(context, colors);
        this.account = account;
        this.gradient = gradient;
        wanted = gradient.pattern;
        setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
        addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(@NonNull Rect out, @NonNull View view, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
                out.left = dp(12);
                out.right = parent.getChildAdapterPosition(view) == state.getItemCount() - 1 ? dp(12) : 0;
            }
        });
        setSelectorDrawableColor(0);
        setAdapter(new Rows<>(patterns::size, c -> new PatternCell(c, LARGEST, this), (cell, position, divider) -> {
            cell.setPattern(patterns.get(position));
            cell.getImageReceiver().setColorFilter(new PorterDuffColorFilter(getPatternColor(), PorterDuff.Mode.SRC_IN));
        }));
        setOnItemClickListener((view, position) -> choose(patterns.get(position), changed));
    }

    private void choose(TLRPC.TL_wallPaper pattern, Runnable changed) {
        wanted = pattern;
        showChosen();
        WallpaperMaskLoader.load(account, pattern, holder -> {
            if (wanted != pattern || !isAttachedToWindow()) return;
            if (holder == null) {
                wanted = gradient.pattern;
            } else {
                gradient.pattern = pattern;
                gradient.mask = holder.bitmap;
                changed.run();
            }
            showChosen();
        });
    }

    /** The page with it opens; the colours may be others now. */
    void open() {
        if (patterns.isEmpty()) MessagesStorage.getInstance(account).getWallpapers();
        else getAdapter().notifyDataSetChanged();
    }

    void clear() {
        wanted = gradient.pattern = null;
        gradient.mask = null;
        showChosen();
    }

    private void showChosen() {
        for (int i = 0; i < getChildCount(); i++) ((PatternCell) getChildAt(i)).updateSelected(true);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.wallpapersDidLoad);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.wallpapersDidLoad);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void didReceivedNotification(int id, int unused, Object... args) {
        final ArrayList<TLRPC.WallPaper> kept = (ArrayList<TLRPC.WallPaper>) args[0];
        show(kept);
        final TL_account.getWallPapers request = new TL_account.getWallPapers();
        for (TLRPC.WallPaper paper : kept) {
            if (paper instanceof TLRPC.TL_wallPaper) request.hash = MediaDataController.calcHash(request.hash, paper.id);
        }
        ConnectionsManager.getInstance(account).sendRequest(request, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            if (!(response instanceof TL_account.TL_wallPapers)) return;
            final ArrayList<TLRPC.WallPaper> fresh = ((TL_account.TL_wallPapers) response).wallpapers;
            MessagesStorage.getInstance(account).putWallpapers(fresh, 1);
            show(fresh);
        }));
    }

    private void show(List<TLRPC.WallPaper> papers) {
        final Set<Long> pictures = new HashSet<>();
        patterns.clear();
        for (TLRPC.WallPaper paper : papers) {
            if (paper instanceof TLRPC.TL_wallPaper && paper.pattern && paper.document != null && pictures.add(paper.document.id)) patterns.add((TLRPC.TL_wallPaper) paper);
        }
        getAdapter().notifyDataSetChanged();
    }

    @Override
    public TLRPC.TL_wallPaper getSelectedPattern() {
        return wanted;
    }

    @Override
    public int getBackgroundColor() {
        return gradient.colors[0];
    }

    @Override
    public int getBackgroundGradientColor1() {
        return gradient.colors[1];
    }

    @Override
    public int getBackgroundGradientColor2() {
        return gradient.colors[2];
    }

    @Override
    public int getBackgroundGradientColor3() {
        return gradient.colors[3];
    }

    @Override
    public int getBackgroundGradientAngle() {
        return gradient.turn * 45;
    }

    @Override
    public int getPatternColor() {
        return MotionBackgroundDrawable.isDark(gradient.colors[0], gradient.colors[1], gradient.colors[2], gradient.colors[3]) ? 0x7fffffff : 0x64000000;
    }

    @Override
    public int getCheckColor() {
        return 0x2D000000;
    }

    /** The cells always show the pattern on the colours. */
    @Override
    public float getIntensity() {
        return 1;
    }
}
