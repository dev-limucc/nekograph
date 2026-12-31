package org.nekograph.feature.files;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.design.Choices;
import org.nekograph.design.Clip;
import org.nekograph.design.PhotoPlace;
import org.nekograph.feature.download.MediaFile;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.ContextLinkCell;
import org.telegram.ui.Cells.GraySectionCell;
import org.telegram.ui.Cells.SharedAudioCell;
import org.telegram.ui.Cells.SharedDocumentCell;
import org.telegram.ui.Cells.SharedLinkCell;
import org.telegram.ui.Cells.SharedMediaSectionCell;
import org.telegram.ui.Cells.SharedPhotoVideoCell2;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.PhotoViewer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Telegram's own cells of the shared media, and what a tap on them does there. */
final class FileRows {

    private static final int PHOTO = 0, GIF = 1, FILE = 2, LINK = 3, AUDIO = 4, MONTH = 5;

    private final BaseFragment page;
    private final Set<MessageObject> chosen;
    private SharedPhotoVideoCell2.SharedResources shared;

    FileRows(BaseFragment page, Set<MessageObject> chosen) {
        this.page = page;
        this.chosen = chosen;
    }

    Adapter adapter(Shelf shelf) {
        return new Adapter(shelf);
    }

    final class Adapter extends RecyclerListView.SelectionAdapter {

        final Shelf shelf;
        private final List<Object> lines = new ArrayList<>();

        private Adapter(Shelf shelf) {
            this.shelf = shelf;
            fill();
        }

        void update() {
            fill();
            notifyDataSetChanged();
        }

        private void fill() {
            lines.clear();
            String month = null;
            for (MessageObject m : shelf.rows) {
                final String next = LocaleController.formatSectionDate(m.messageOwner.date);
                if (!next.equals(month)) lines.add(month = next);
                lines.add(m);
            }
        }

        /** Null for the name of a month. */
        MessageObject message(int i) {
            return i >= 0 && i < lines.size() && lines.get(i) instanceof MessageObject ? (MessageObject) lines.get(i) : null;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return holder.getItemViewType() != MONTH;
        }

        @Override
        public int getItemCount() {
            return lines.size();
        }

        @Override
        public int getItemViewType(int position) {
            if (message(position) == null) return MONTH;
            switch (shelf.kind) {
                case GIFS:
                    return GIF;
                case FILES:
                    return FILE;
                case LINKS:
                    return LINK;
                case MUSIC:
                case VOICE:
                case ROUND:
                    return AUDIO;
                default:
                    return PHOTO;
            }
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            final View cell = create(type, shelf);
            cell.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return new RecyclerListView.Holder(cell);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int i) {
            final MessageObject m = message(i);
            final View cell = holder.itemView;
            if (m == null) {
                if (cell instanceof GraySectionCell) ((GraySectionCell) cell).setText((String) lines.get(i));
                else ((SharedMediaSectionCell) cell).setText((String) lines.get(i));
                return;
            }
            final boolean divider = message(i + 1) != null;
            if (cell instanceof SharedPhotoVideoCell2) ((SharedPhotoVideoCell2) cell).setMessageObject(m, 3);
            else if (cell instanceof ContextLinkCell) ((ContextLinkCell) cell).setGif(m.getDocument(), m, m.messageOwner.date, false);
            else if (cell instanceof SharedDocumentCell) ((SharedDocumentCell) cell).setDocument(m, divider);
            else if (cell instanceof SharedLinkCell) ((SharedLinkCell) cell).setLink(m, divider);
            else ((SharedAudioCell) cell).setMessageObject(m, divider);
            tick(cell, m, false);
        }
    }

    private View create(int type, Shelf shelf) {
        switch (type) {
            case MONTH:
                return shelf.kind.isGrid() ? new SharedMediaSectionCell(page.getContext()) : new GraySectionCell(page.getContext(), page.getResourceProvider());
            case PHOTO:
                if (shared == null) shared = new SharedPhotoVideoCell2.SharedResources(page.getContext(), page.getResourceProvider());
                return new SharedPhotoVideoCell2(page.getContext(), shared, page.getCurrentAccount());
            case GIF:
                final ContextLinkCell gif = new ContextLinkCell(page.getContext(), true, page.getResourceProvider());
                gif.setCanPreviewGif(true);
                return gif;
            case FILE:
                return new SharedDocumentCell(page.getContext(), SharedDocumentCell.VIEW_TYPE_DEFAULT, page.getResourceProvider());
            case LINK:
                final SharedLinkCell link = new SharedLinkCell(page.getContext(), SharedLinkCell.VIEW_TYPE_DEFAULT, page.getResourceProvider());
                link.setDelegate(links);
                return link;
            default:
                final SharedAudioCell audio = new SharedAudioCell(page.getContext(), SharedAudioCell.VIEW_TYPE_DEFAULT, page.getResourceProvider()) {
                    @Override
                    public boolean needPlayMessage(MessageObject m) {
                        if (m.isMusic()) return MediaController.getInstance().setPlaylist(shelf.rows, m, 0, false, null);
                        final boolean plays = MediaController.getInstance().playMessage(m);
                        MediaController.getInstance().setVoiceMessagesPlaylist(plays ? shelf.rows : null, false);
                        return plays;
                    }
                };
                audio.initStreamingIcons();
                return audio;
        }
    }

    private static MessageObject message(View cell) {
        if (cell instanceof SharedPhotoVideoCell2) return ((SharedPhotoVideoCell2) cell).getMessageObject();
        if (cell instanceof ContextLinkCell) return (MessageObject) ((ContextLinkCell) cell).getParentObject();
        if (cell instanceof SharedDocumentCell) return ((SharedDocumentCell) cell).getMessage();
        if (cell instanceof SharedLinkCell) return ((SharedLinkCell) cell).getMessage();
        return cell instanceof SharedAudioCell ? ((SharedAudioCell) cell).getMessage() : null;
    }

    private void tick(View cell, MessageObject m, boolean animated) {
        final boolean on = chosen.contains(m);
        if (cell instanceof SharedPhotoVideoCell2) ((SharedPhotoVideoCell2) cell).setChecked(on, animated);
        else if (cell instanceof ContextLinkCell) ((ContextLinkCell) cell).setChecked(on, animated);
        else if (cell instanceof SharedDocumentCell) ((SharedDocumentCell) cell).setChecked(on, animated);
        else if (cell instanceof SharedLinkCell) ((SharedLinkCell) cell).setChecked(on, animated);
        else if (cell instanceof SharedAudioCell) ((SharedAudioCell) cell).setChecked(on, animated);
    }

    void showTicks(RecyclerListView list) {
        for (int i = 0; i < list.getChildCount(); i++) {
            final MessageObject m = message(list.getChildAt(i));
            if (m != null) tick(list.getChildAt(i), m, true);
        }
    }

    // region opening

    void open(Shelf shelf, View cell, MessageObject m) {
        if (cell instanceof SharedAudioCell) ((SharedAudioCell) cell).didPressedButton();
        else if (cell instanceof SharedLinkCell) openLink((SharedLinkCell) cell, m);
        else if (cell instanceof SharedDocumentCell) openFile(shelf, (SharedDocumentCell) cell, m);
        else openPhoto(shelf, cell, m);
    }

    private void openPhoto(Shelf shelf, View cell, MessageObject m) {
        final RecyclerListView list = (RecyclerListView) cell.getParent();
        PhotoViewer.getInstance().setParentActivity(page);
        PhotoViewer.getInstance().openPhoto(shelf.rows, shelf.rows.indexOf(m), 0, 0, 0, new PhotoViewer.EmptyPhotoViewerProvider() {
            @Override
            public PhotoViewer.PlaceProviderObject getPlaceForPhoto(MessageObject shown, TLRPC.FileLocation location, int index, boolean needPreview, boolean closing) {
                for (int i = 0; i < list.getChildCount(); i++) {
                    if (message(list.getChildAt(i)) == shown) return place(list, list.getChildAt(i));
                }
                return null;
            }
        });
    }

    private static PhotoViewer.PlaceProviderObject place(RecyclerListView list, View cell) {
        final ImageReceiver image;
        if (cell instanceof SharedPhotoVideoCell2) image = ((SharedPhotoVideoCell2) cell).imageReceiver;
        else if (cell instanceof ContextLinkCell) image = ((ContextLinkCell) cell).getPhotoImage();
        else image = ((SharedDocumentCell) cell).getImageView().getImageReceiver();
        return PhotoPlace.of(list, cell instanceof SharedDocumentCell ? ((SharedDocumentCell) cell).getImageView() : cell, image);
    }

    private void openFile(Shelf shelf, SharedDocumentCell cell, MessageObject m) {
        if (cell.isLoaded()) {
            if (m.canPreviewDocument()) openPhoto(shelf, cell, m);
            else AndroidUtilities.openDocument(m, page.getParentActivity(), page);
            return;
        }
        if (cell.isLoading()) {
            MediaFile.stop(m);
            page.getFileLoader().cancelLoadFile(m.getDocument());
        } else {
            m.putInDownloadsStore = true;
            page.getFileLoader().loadFile(m.getDocument(), m, FileLoader.PRIORITY_LOW, 0);
        }
        cell.updateFileExistIcon(true);
    }

    private void openLink(SharedLinkCell cell, MessageObject m) {
        final TLGen_WebPage web = MessageObject.getMedia(m.messageOwner) == null ? null : MessageObject.getMedia(m.messageOwner).webpage;
        if (web != null && web.cached_page != null) page.createArticleViewer(false).open(m);
        else if (web != null && web.url != null) Browser.openUrl(page.getParentActivity(), web.url);
        else if (cell.getLink(0) != null) Browser.openUrl(page.getParentActivity(), cell.getLink(0));
    }

    private final SharedLinkCell.SharedLinkCellDelegate links = new SharedLinkCell.SharedLinkCellDelegate() {
        @Override
        public void needOpenWebView(TLGen_WebPage web, MessageObject m) {
            Browser.openUrl(page.getParentActivity(), web.url);
        }

        @Override
        public boolean canPerformActions() {
            return chosen.isEmpty();
        }

        @Override
        public void onLinkPress(String url, boolean hold) {
            if (!hold) {
                Browser.openUrl(page.getParentActivity(), url);
                return;
            }
            new Choices()
                    .add(R.drawable.msg_openin, getString(R.string.Open), () -> Browser.openUrl(page.getParentActivity(), url))
                    .add(R.drawable.msg_copy, getString(R.string.Copy), () -> Clip.text(page, url.replaceFirst("^(mailto|tel):", "")))
                    .sheet(page);
        }
    };

    // endregion
}
