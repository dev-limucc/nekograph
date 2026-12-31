package org.nekograph.feature.ai;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.text.InputType;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.CharacterStyle;
import android.text.style.URLSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.nekograph.core.Texts;
import org.nekograph.design.Ask;
import org.nekograph.design.Clip;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.ChatActionCell;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextCaption;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.SizeNotifierFrameLayout;
import org.telegram.ui.Components.URLSpanMono;
import org.telegram.utils.code.highlight.CodeHighlighting;

import java.util.ArrayList;
import java.util.List;

/** A chat with Claude in the look of a Telegram chat. */
public final class AiChatPage extends BaseFragment {

    private static final int DOTS = 0, NEW = 1, CHATS = 2, MODEL = 3, DELETE = 4;
    /** Tokens after which each question of a chat costs noticeably more. */
    private static final int LONG_CHAT = 100_000;

    private static final class Note {
        final String text;
        final boolean retry;

        Note(String text, boolean retry) {
            this.text = text;
            this.retry = retry;
        }
    }

    /** null until something is asked. */
    private AiChats.Chat chat;
    private final List<AiChats.Turn> turns = new ArrayList<>();
    /** {@link MessageObject} or {@link Note}. */
    private final List<Object> rows = new ArrayList<>();
    private JSONArray question;
    /** The message that the next question will be about, or null. */
    private String about;
    /** The chat that the question or the message is from. */
    private long dialog;
    private Claude.Call call;
    private String written;
    private boolean loading, warned;
    private int deletions = AiChats.deletions();
    private int lastRow;

    private SizeNotifierFrameLayout content;
    private RecyclerListView list;
    private LinearLayoutManager layout;
    private LinearLayout aboutBar;
    private TextView aboutText;
    private EditTextCaption field;
    private ImageView button;

    AiChatPage(AiChats.Chat chat) {
        this.chat = chat;
    }

    private AiChatPage(JSONArray question, long dialog) {
        this.question = question;
        this.dialog = dialog;
    }

    /** The chat that was used last. */
    public static void open(BaseFragment page) {
        if (!AiSettings.ready(page)) return;
        leaveOthers(page);
        AiChats.list(page.getCurrentAccount(), all -> page.presentFragment(new AiChatPage(all.isEmpty() ? null : all.get(0))));
    }

    /** One page at a time: two of them would each know only a part of a chat, and Claude refuses one that is put together from both. */
    private static void leaveOthers(BaseFragment page) {
        if (page.getParentLayout() == null) return;
        for (BaseFragment other : new ArrayList<>(page.getParentLayout().getFragmentStack())) if (other != page && (other instanceof AiChatPage || other instanceof AiChatsPage)) other.removeSelfFromStack(true);
    }

    /** A new chat that starts with a task on a text of this chat. */
    static void open(ChatActivity page, AiTool tool, String text, long dialog) {
        if (!AiSettings.ready(page)) return;
        leaveOthers(page);
        page.presentFragment(new AiChatPage(with(tool.order(), text), dialog));
    }

    /** A new chat whose first question, which the owner types, is about a text of this chat. */
    static void ask(ChatActivity page, String text, long dialog) {
        if (!AiSettings.ready(page)) return;
        leaveOthers(page);
        final AiChatPage next = new AiChatPage(null, dialog);
        next.about = text;
        page.presentFragment(next);
    }

    private static JSONArray with(String question, String message) {
        return Claude.text(question).put(Claude.text("<message>" + AiMarkup.escape(message) + "</message>").opt(0));
    }

    /** The chat a text on this page is from; 0: none. */
    public long getDialogId() {
        return chat == null ? dialog : chat.dialog;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle(getString(R.string.NekoAiChat));
        final ActionBarMenuItem dots = actionBar.createMenu().addItem(DOTS, R.drawable.ic_ab_other);
        dots.addSubItem(NEW, R.drawable.msg_edit, getString(R.string.NekoAiNewChat));
        dots.addSubItem(CHATS, R.drawable.msg_recent, getString(R.string.NekoAiChats));
        dots.addSubItem(MODEL, R.drawable.neko_ai_tools, getString(R.string.NekoAiModel));
        dots.addSubItem(DELETE, R.drawable.msg_delete, getString(R.string.NekoAiDeleteChat));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
                else if (id == NEW) show(null);
                else if (id == CHATS) presentFragment(new AiChatsPage(AiChatPage.this::show));
                else if (id == MODEL) AiSettings.pickModel(AiChatPage.this, AiChatPage.this::state);
                else if (id == DELETE) delete();
            }
        });

        content = new SizeNotifierFrameLayout(context, parentLayout) {
            @Override
            protected boolean isActionBarVisible() {
                return false;
            }

            @Override
            protected boolean isStatusBarVisible() {
                return false;
            }

            @Override
            protected void onLayout(boolean changed, int l, int t, int r, int b) {
                super.onLayout(changed, l, t, r, b);
                place();
            }
        };
        final Runnable paper = () -> content.setBackgroundImage(Theme.getCachedWallpaper(), Theme.isWallpaperMotion());
        paper.run();
        NotificationCenter.getGlobalInstance().listen(content, NotificationCenter.didSetNewWallpapper, args -> paper.run());

        final LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        list = new RecyclerListView(context, resourceProvider);
        layout = new LinearLayoutManager(context);
        layout.setStackFromEnd(true);
        list.setLayoutManager(layout);
        list.setItemAnimator(null);
        list.setClipToPadding(false);
        list.setPadding(0, dp(4), 0, dp(4));
        list.setAdapter(new Adapter());
        list.setSelectorDrawableColor(Color.TRANSPARENT);
        // of two quick taps the first one can have taken the row away
        list.setOnItemClickListener((view, position) -> {
            if (position >= 0 && position < rows.size()) tap(view, rows.get(position), position == rows.size() - 1);
        });
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView v, int dx, int dy) {
                place();
            }
        });
        column.addView(list, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f));
        column.addView(panel(context), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 7, 2, 7, 7));
        content.addView(column, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        show(chat);
        return fragmentView = content;
    }

    private View panel(Context context) {
        final LinearLayout whole = new LinearLayout(context), panel = new LinearLayout(context);
        whole.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.BOTTOM);
        ThemeBind.fillBackground(whole, Theme.createRoundRectDrawable(dp(23), getThemedColor(Theme.key_chat_messagePanelBackground)), ThemeBind.of(Theme.key_chat_messagePanelBackground), resourceProvider);
        field = new EditTextCaption(context, resourceProvider);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        field.setSingleLine(false);
        field.setMaxLines(6);
        field.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        field.setGravity(Gravity.BOTTOM);
        field.setPadding(0, dp(11), 0, dp(12));
        field.setBackground(null);
        ThemeBind.textColor(field, Theme.key_chat_messagePanelText, resourceProvider);
        ThemeBind.highlightColor(field, Theme.key_chat_inTextSelectionHighlight, resourceProvider);
        ThemeBind.editHintColor(field, Theme.key_chat_messagePanelHint, resourceProvider);
        ThemeBind.hintTextColor(field, Theme.key_chat_messagePanelHint, resourceProvider);
        ThemeBind.cursorColor(field, Theme.key_chat_messagePanelCursor, resourceProvider);
        ThemeBind.editHandlesColor(field, Theme.key_chat_TextSelectionCursor, resourceProvider);
        panel.addView(field, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 16, 0, 8, 0));
        button = new ImageView(context);
        button.setScaleType(ImageView.ScaleType.CENTER);
        ThemeBind.colorFilter(button, Theme.key_chat_messagePanelVoicePressed, resourceProvider, PorterDuff.Mode.SRC_IN);
        ThemeBind.selectorBackground(button, Theme.createSimpleSelectorCircleDrawable(dp(38), getThemedColor(Theme.key_chat_messagePanelSend), 0x33000000), ThemeBind.of(Theme.key_chat_messagePanelSend), null, resourceProvider);
        button.setOnClickListener(v -> {
            if (call != null) stop();
            else send();
        });
        panel.addView(button, LayoutHelper.createLinear(38, 38, 0, 4, 4, 4));
        whole.addView(aboutBar(context), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 44));
        whole.addView(panel, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        setAbout(about);
        return whole;
    }

    /** Over the field, where a chat shows what a message answers. */
    private View aboutBar(Context context) {
        aboutBar = new LinearLayout(context);
        aboutBar.setGravity(Gravity.CENTER_VERTICAL);
        final ImageView icon = new ImageView(context), close = new ImageView(context);
        icon.setScaleType(ImageView.ScaleType.CENTER);
        icon.setImageResource(R.drawable.msg2_ask_question);
        ThemeBind.colorFilter(icon, Theme.key_chat_replyPanelIcons, resourceProvider, PorterDuff.Mode.SRC_IN);
        aboutBar.addView(icon, LayoutHelper.createLinear(24, LayoutHelper.MATCH_PARENT, 14, 0, 10, 0));
        aboutText = new TextView(context);
        aboutText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        aboutText.setSingleLine();
        aboutText.setEllipsize(TextUtils.TruncateAt.END);
        ThemeBind.textColor(aboutText, Theme.key_chat_messagePanelText, resourceProvider);
        aboutBar.addView(aboutText, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        close.setScaleType(ImageView.ScaleType.CENTER);
        close.setImageResource(R.drawable.input_clear);
        close.setContentDescription(getString(R.string.Close));
        ThemeBind.colorFilter(close, Theme.key_chat_replyPanelClose, resourceProvider, PorterDuff.Mode.SRC_IN);
        close.setOnClickListener(v -> {
            setAbout(null);
            dialog = 0;
        });
        aboutBar.addView(close, LayoutHelper.createLinear(44, LayoutHelper.MATCH_PARENT));
        return aboutBar;
    }

    private void setAbout(String text) {
        about = text;
        aboutBar.setVisibility(text == null ? View.GONE : View.VISIBLE);
        aboutText.setText(text == null ? null : text.trim().replaceAll("\\s+", " "));
        field.setHintText(getString(text == null ? R.string.TypeMessage : R.string.NekoAiAskHint));
    }

    @Override
    public void onTransitionAnimationEnd(boolean isOpen, boolean backward) {
        super.onTransitionAnimationEnd(isOpen, backward);
        if (!isOpen || backward || about == null) return;
        field.requestFocus();
        AndroidUtilities.showKeyboard(field);
    }

    /** null: a new chat. */
    private void show(AiChats.Chat next) {
        stop();
        chat = next;
        turns.clear();
        rows.clear();
        warned = false;
        loading = next != null;
        if (next != null) setAbout(null);
        if (next == null) {
            rows.add(new Note(getString(R.string.NekoAiChatEmpty), false));
            changed();
            state();
            if (question != null) ask(question);
            question = null;
            if (about == null) dialog = 0;
            return;
        }
        changed();
        state();
        AiChats.turns(next, all -> {
            if (chat != next || !loading) return;
            loading = false;
            turns.addAll(all);
            for (AiChats.Turn turn : all) rows.add(row(turn));
            changed();
            list.scrollToPosition(rows.size() - 1);
        });
    }

    private void state() {
        if (actionBar != null) actionBar.setSubtitle(call != null ? getString(R.string.Typing) : AiSettings.modelName());
        button.setImageResource(call != null ? R.drawable.neko_stop : R.drawable.send_plane_24);
        button.setContentDescription(getString(call != null ? R.string.NekoAiStop : R.string.Send));
    }

    private void send() {
        final String text = field.getText().toString().trim();
        if (text.isEmpty() || loading || !AiSettings.ready(this)) return;
        field.setText("");
        final JSONArray content = about == null ? Claude.text(text) : with(text, about);
        setAbout(null);
        ask(content);
    }

    private void ask(JSONArray content) {
        if (turns.isEmpty()) rows.clear();
        dropNote();
        if (chat == null) {
            final String title = content.optJSONObject(content.length() - 1).optString("text").replaceAll("</?message>", "").replaceAll("\\s+", " ").trim();
            chat = AiChats.create(currentAccount, AiMarkup.unescape(Texts.shortened(title, 60)), dialog);
        }
        add(AiChats.add(chat, true, content));
        changed();
        list.scrollToPosition(rows.size() - 1);
        answer();
    }

    private void add(AiChats.Turn turn) {
        turns.add(turn);
        rows.add(row(turn));
    }

    private void answer() {
        call = Claude.ask(AiSettings.model(), chat.system, history(), true, new Claude.Listener() {
            @Override
            public void text(String soFar) {
                follow(() -> {
                    dropWritten();
                    written = soFar;
                    rows.add(row(false, AiMarkdown.read(soFar), (int) (System.currentTimeMillis() / 1000)));
                });
            }

            @Override
            public void done(Claude.Answer answer) {
                ended(() -> {
                    add(AiChats.add(chat, false, answer.content));
                    if (answer.note != 0) {
                        rows.add(new Note(getString(answer.note), false));
                    } else if (answer.size > LONG_CHAT && !warned) {
                        warned = true;
                        rows.add(new Note(getString(R.string.NekoAiLongChat), false));
                    }
                });
            }

            @Override
            public void failed(String error, boolean refused) {
                final String text = refused || written == null ? "" : written.trim();
                ended(() -> {
                    // with the refused question in it every later answer would be refused too
                    if (refused) AiChats.remove(turns.remove(turns.size() - 1));
                    if (!text.isEmpty()) add(AiChats.add(chat, false, Claude.text(text)));
                    rows.add(new Note(refused ? error : error + "\n" + getString(R.string.NekoAiTapRetry), !refused));
                });
            }
        });
        state();
    }

    private void ended(Runnable change) {
        call = null;
        follow(() -> {
            dropWritten();
            change.run();
        });
        state();
    }

    /** What is written so far stays. */
    private void stop() {
        if (call == null) return;
        call.cancel();
        final String text = written == null ? "" : written.trim();
        ended(() -> {
            if (text.isEmpty()) rows.add(new Note(getString(R.string.NekoAiStopped) + "\n" + getString(R.string.NekoAiTapRetry), true));
            else add(AiChats.add(chat, false, Claude.text(text)));
        });
    }

    private void dropWritten() {
        if (written != null) rows.remove(rows.size() - 1);
        written = null;
    }

    /** The offer to ask again; other notes stay under what they are about. */
    private void dropNote() {
        final Object last = rows.isEmpty() ? null : rows.get(rows.size() - 1);
        if (last instanceof Note && ((Note) last).retry) rows.remove(rows.size() - 1);
    }

    /** Asks the last question again. */
    private void retry() {
        if (call != null || turns.isEmpty() || !AiSettings.ready(this)) return;
        dropNote();
        final AiChats.Turn last = turns.get(turns.size() - 1);
        if (!last.user) {
            AiChats.remove(last);
            turns.remove(last);
            rows.remove(rows.size() - 1);
        }
        changed();
        answer();
    }

    private void delete() {
        if (chat == null) return;
        Ask.confirm(this, getString(R.string.NekoAiDeleteChat), getString(R.string.NekoAiDeleteChatAsk), getString(R.string.Delete), true, () -> {
            final AiChats.Chat gone = chat;
            show(null);
            AiChats.delete(gone);
            deletions = AiChats.deletions();
        });
    }

    /** Questions without an answer between them go as one. */
    private JSONArray history() {
        final JSONArray all = new JSONArray();
        for (int i = 0; i < turns.size(); i++) {
            final AiChats.Turn turn = turns.get(i);
            final JSONArray blocks = new JSONArray();
            for (int j = 0; j < turn.content.length(); j++) blocks.put(turn.content.opt(j));
            for (; i + 1 < turns.size() && turns.get(i + 1).user == turn.user; i++) {
                final JSONArray more = turns.get(i + 1).content;
                for (int j = 0; j < more.length(); j++) blocks.put(more.opt(j));
            }
            all.put(Claude.turn(turn.user, blocks));
        }
        return all;
    }

    private MessageObject row(AiChats.Turn turn) {
        final StringBuilder text = new StringBuilder();
        int quote = -1;
        for (int i = 0; i < turn.content.length(); i++) {
            final JSONObject block = turn.content.optJSONObject(i);
            if (!block.optString("type").equals("text")) continue;
            if (turn.user && i > 0) {
                text.append('\n');
                quote = text.length();
                text.append(AiMarkup.unescape(block.optString("text").replaceAll("</?message>", "")));
            } else {
                text.append(block.optString("text"));
            }
        }
        if (!turn.user) return row(false, AiMarkdown.read(text.toString()), turn.date);
        final TLRPC.TL_textWithEntities shown = AiMarkup.plain(text.toString());
        if (quote >= 0) {
            final TLRPC.TL_messageEntityBlockquote e = new TLRPC.TL_messageEntityBlockquote();
            e.offset = quote;
            e.length = text.length() - quote;
            shown.entities.add(e);
        }
        return row(true, shown, turn.date);
    }

    private MessageObject row(boolean out, TLRPC.TL_textWithEntities text, int date) {
        final TLRPC.TL_message m = new TLRPC.TL_message();
        m.id = ++lastRow;
        m.message = text.text;
        m.entities = text.entities;
        m.date = date;
        m.dialog_id = 1;
        m.flags = 259;
        m.out = out;
        m.media = new TLRPC.TL_messageMediaEmpty();
        m.from_id = new TLGen_Peer_peerUser();
        m.from_id.user_id = out ? getUserConfig().getClientUserId() : 0;
        m.peer_id = new TLGen_Peer_peerUser();
        return new MessageObject(currentAccount, m, true, false);
    }

    private void changed() {
        list.getAdapter().notifyDataSetChanged();
    }

    /** Stays at the end if the end was seen, else what is being read does not move. */
    private void follow(Runnable change) {
        final boolean end = !list.canScrollVertically(1);
        final int first = layout.findFirstVisibleItemPosition();
        final View top = layout.findViewByPosition(first);
        change.run();
        changed();
        if (end || top == null || first >= rows.size()) list.scrollToPosition(rows.size() - 1);
        else layout.scrollToPositionWithOffset(first, top.getTop() - list.getPaddingTop());
    }

    /** Each bubble draws its part of one background over the whole page. */
    private void place() {
        for (int i = 0; i < list.getChildCount(); i++) {
            final View view = list.getChildAt(i);
            final float y = view.getY() - content.getBackgroundTranslationY();
            if (view instanceof ChatMessageCell) {
                final int top = Math.max(0, -view.getTop());
                ((ChatMessageCell) view).setVisiblePart(top, Math.min(view.getHeight() - top, list.getHeight()), content.getHeightWithKeyboard(), 0, y, content.getMeasuredWidth(), content.getBackgroundSizeY(), 0, 0, 0);
            } else {
                ((ChatActionCell) view).setVisiblePart(y, content.getBackgroundSizeY());
            }
            view.invalidate();
        }
    }

    private void tap(View view, Object row, boolean last) {
        if (row instanceof Note) {
            if (((Note) row).retry) retry();
            return;
        }
        final CharSequence text = ((MessageObject) row).messageText;
        final ItemOptions options = ItemOptions.makeOptions(this, view)
                .add(R.drawable.msg_copy, getString(R.string.Copy), () -> Clip.text(this, text))
                .add(R.drawable.neko_copy_piece, getString(R.string.NekoCopyPiece), () -> showDialog(Ask.piece(getContext(), resourceProvider, getString(R.string.NekoCopyPiece), text, piece -> Clip.text(this, piece)).create()));
        if (last && call == null) options.add(R.drawable.msg_retry, getString(R.string.NekoAiRetry), this::retry);
        options.show();
    }

    @Override
    public void onResume() {
        super.onResume();
        AndroidUtilities.requestAdjustResize(getParentActivity(), classGuid);
        content.onResume();
        if (call == null) state();
        if (chat == null || deletions == AiChats.deletions()) return;
        deletions = AiChats.deletions();
        final AiChats.Chat now = chat;
        AiChats.all(currentAccount, all -> {
            for (AiChats.Chat c : all) if (c.id == now.id) return;
            if (chat != now) return;
            if (call != null) call.cancel();
            call = null;
            written = null;
            show(null);
        });
    }

    @Override
    public void onPause() {
        super.onPause();
        content.onPause();
    }

    @Override
    public void onFragmentDestroy() {
        stop();
        super.onFragmentDestroy();
    }

    private final class Adapter extends RecyclerListView.SelectionAdapter {

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return true;
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }

        @Override
        public int getItemViewType(int position) {
            return rows.get(position) instanceof Note ? 1 : 0;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            final View view;
            if (type == 1) {
                view = new ChatActionCell(getContext(), false, resourceProvider);
            } else {
                final ChatMessageCell cell = new ChatMessageCell(getContext(), currentAccount, false, null, resourceProvider);
                cell.setDelegate(new Touch());
                view = cell;
            }
            view.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            final Object row = rows.get(position);
            if (row instanceof Note) {
                ((ChatActionCell) holder.itemView).setCustomText(((Note) row).text);
                holder.itemView.requestLayout();
            } else {
                ((ChatMessageCell) holder.itemView).setMessageObject((MessageObject) row, null, false, false, false);
            }
        }
    }

    private final class Touch implements ChatMessageCell.ChatMessageCellDelegate {

        @Override
        public boolean canPerformActions() {
            return true;
        }

        @Override
        public void didPressUrl(ChatMessageCell cell, CharacterStyle url, boolean longPress) {
            if (url instanceof URLSpanMono) {
                ((URLSpanMono) url).copyToClipboard();
                BulletinFactory.of(AiChatPage.this).createCopyBulletin(getString(R.string.TextCopied)).show();
            } else if (url instanceof URLSpan) {
                AlertsCreator.showOpenUrlAlert(AiChatPage.this, ((URLSpan) url).getURL(), true, true);
            }
        }

        @Override
        public void didPressCodeCopy(ChatMessageCell cell, MessageObject.TextLayoutBlock block) {
            if (block == null || block.textLayout == null) return;
            final String text = block.textLayout.getText().toString();
            final SpannableString code = new SpannableString(text);
            code.setSpan(new CodeHighlighting.Span(false, 0, null, block.language, text), 0, code.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if (AndroidUtilities.addToClipboard(code)) BulletinFactory.of(AiChatPage.this).createCopyBulletin(getString(R.string.CodeCopied)).show();
        }
    }
}
