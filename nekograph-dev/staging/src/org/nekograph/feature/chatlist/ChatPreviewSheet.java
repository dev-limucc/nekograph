package org.nekograph.feature.chatlist;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Outline;
import android.graphics.PorterDuff;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import org.nekograph.core.ChatFlags;
import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.design.Press;
import org.nekograph.feature.categories.CategorySheet;
import org.nekograph.feature.lock.LockPins;
import org.nekograph.feature.lock.LockSettings;
import org.nekograph.feature.lock.Locks;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarLayout;
import org.telegram.ui.ActionBar.BackDrawable;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.INavigationLayout;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.DialogCell;
import org.telegram.ui.Cells.ProfileSearchCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.Premium.LimitReachedBottomSheet;
import org.telegram.ui.PhotoViewer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.IntConsumer;

/** A chat in a sheet over the chat list: read it without opening it, with its actions as icons underneath. */
public final class ChatPreviewSheet extends BottomSheet implements INavigationLayout.INavigationLayoutDelegate {

    /** What holding the picture of a chat does. The last two came later, so the numbers do not follow the list. */
    private static final int OFF = 0, TELEGRAM = 1, SHEET = 2, MENU = 3, BOTH = 4;
    private static final int[] ORDER = {OFF, TELEGRAM, MENU, BOTH, SHEET};
    public static final Setting type = Setting.pick("chat_preview", R.string.NekoChatPreview, SHEET, R.string.NekoPreviewOff, R.string.NekoPreviewTelegram, R.string.NekoPreviewSheet, R.string.NekoPreviewMenu, R.string.NekoPreviewBoth).info(R.string.NekoPreviewInfo).page(ChatPreviewSheet::choose).keywords("hold avatar peek photo");
    public static final Setting vibrate = Setting.toggle("chat_preview_vibrate", R.string.NekoPreviewVibrate, true);
    /** Numbers of DialogsActivity's own actions. */
    private static final int DELETE = 102, CLEAR = 103;
    private static final int ICONS = 42;

    private final BaseFragment page;
    private final long dialogId;
    private final ActionBarLayout layout;
    private final ChatActivity chat;
    private final LinearLayout actions;
    private Runnable next;

    private static void choose(BaseFragment page) {
        final CharSequence[] names = new CharSequence[ORDER.length];
        int now = 0;
        for (int i = 0; i < ORDER.length; i++) {
            names[i] = getString(type.options[ORDER[i]]);
            if (ORDER[i] == type.get()) now = i;
        }
        Ask.pick(page, getString(type.title), names, now, i -> {
            type.set(ORDER[i]);
            ((NekoSettingsActivity) page).applied(type);
        });
    }

    private static boolean isHeld() {
        return type.get() != OFF && type.get() != MENU;
    }

    /** Holding the picture shows the chat; otherwise it selects the chat. ownOnly: Telegram's preview cannot be used there. */
    public static boolean peeks(int account, DialogCell cell, boolean ownOnly) {
        return isHeld() && !DialogObject.isEncryptedDialog(cell.getDialogId()) && !Locks.isLocked(account, cell.getDialogId()) && (!ownOnly || type.get() == SHEET && !cell.isDialogCommunity());
    }

    /** The same for a chat found by its name, where Telegram has no preview. */
    public static boolean peeksFound(BaseFragment page, View view, float x, float y) {
        if (!isHeld() || !(view instanceof ProfileSearchCell) || !((ProfileSearchCell) view).avatarImage.isInsideImage(x, y)) return false;
        final long id = ((ProfileSearchCell) view).getDialogId();
        return canShow(page, id) && !page.getMessagesController().isForum(id);
    }

    /** Locked chats, and hidden ones while their section is closed, are not to be seen here. */
    static boolean canShow(BaseFragment page, long dialogId) {
        final int account = page.getCurrentAccount();
        return dialogId != 0 && !DialogObject.isEncryptedDialog(dialogId) && !page.getMessagesController().isCommunity(dialogId) && !Locks.isLocked(account, dialogId) && !Locks.sealed(account, dialogId);
    }

    /** From the menu of a selected chat or from the search, whatever holding a picture does. */
    public static void open(BaseFragment page, long dialogId, Runnable read, IntConsumer act) {
        if (page.getParentActivity() == null || !canShow(page, dialogId)) return;
        final MessagesController mc = page.getMessagesController();
        final Bundle args = new Bundle();
        if (DialogObject.isUserDialog(dialogId)) args.putLong("user_id", dialogId);
        else args.putLong("chat_id", -dialogId);
        show(page, dialogId, mc.isDialogUnreadForList(mc.dialogs_dict.get(dialogId)), args, read, act);
    }

    /** A held picture. False: Telegram's own preview opens. */
    public static boolean hold(BaseFragment page, long dialogId, boolean unread, Bundle args, Runnable read, IntConsumer act) {
        if (type.get() != SHEET || page.getParentActivity() == null) return false;
        show(page, dialogId, unread, args, read, act);
        return true;
    }

    /** read marks the chat as read, act runs one of the chat list's own actions with its questions. */
    private static void show(BaseFragment page, long dialogId, boolean unread, Bundle args, Runnable read, IntConsumer act) {
        if (!page.getMessagesController().checkCanOpenChat(args, page)) return;
        if (vibrate.on()) page.getFragmentView().performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        final ChatPreviewSheet sheet = new ChatPreviewSheet(page, dialogId, unread, args, read, act);
        if (page.showDialog(sheet) == null) sheet.layout.removeAllFragments();
    }

    private ChatPreviewSheet(BaseFragment page, long dialogId, boolean unread, Bundle args, Runnable read, IntConsumer act) {
        super(page.getParentActivity(), false, page.getResourceProvider());
        this.page = page;
        this.dialogId = dialogId;
        final Context context = page.getParentActivity();
        setApplyBottomPadding(false);
        setApplyTopPadding(false);
        final int radius = dp(24);
        final FrameLayout box = new FrameLayout(context) {
            @Override
            protected void onMeasure(int w, int h) {
                super.onMeasure(w, MeasureSpec.makeMeasureSpec((int) ((MeasureSpec.getSize(h) - AndroidUtilities.statusBarHeight) * 0.8f), MeasureSpec.EXACTLY));
            }
        };
        ThemeBind.backgroundColor(box, Theme.key_windowBackgroundWhite, resourcesProvider);
        box.setClipToOutline(true);
        box.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight() + radius, radius);
            }
        });
        layout = new ActionBarLayout(context, false);
        layout.setFragmentStack(new ArrayList<>());
        layout.setDelegate(this);
        chat = new ChatActivity(args) {
            @Override
            public View createView(Context context) {
                final View view = super.createView(context);
                dressHeader(this);
                return view;
            }
        };
        chat.setInPreviewMode(true);
        layout.addFragmentToStack(chat);
        actions = new LinearLayout(context);
        final int bottom = AndroidUtilities.navigationBarHeight;
        actions.setPadding(dp(4), 0, dp(4), bottom);
        box.addView(layout.getView(), LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        ((FrameLayout.LayoutParams) layout.getView().getLayoutParams()).bottomMargin = dp(ICONS) + bottom;
        box.addView(actions, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(ICONS) + bottom, Gravity.BOTTOM));
        containerView = box;
        fill(unread, read, act);
    }

    /** Telegram's own preview has neither a button to close it nor a menu. */
    private static void dressHeader(ChatActivity chat) {
        chat.getActionBar().setBackButtonDrawable(new BackDrawable(true));
        ((FrameLayout.LayoutParams) chat.getAvatarContainer().getLayoutParams()).leftMargin = dp(52);
        if (chat.getHeaderItem() != null) chat.getHeaderItem().setAlpha(1f);
    }

    /** The order is Telegraph's. */
    private void fill(boolean unread, Runnable read, IntConsumer act) {
        final MessagesController mc = MessagesController.getInstance(currentAccount);
        final TLRPC.Dialog dialog = mc.dialogs_dict.get(dialogId);
        add(R.drawable.msg_openin, R.string.Open, this::openChat);
        if (dialog == null) return;
        final TLRPC.Chat group = DialogObject.isChatDialog(dialogId) ? mc.getChat(-dialogId) : null;
        final boolean channel = ChatObject.isChannel(group), muted = mc.isDialogMuted(dialogId, 0), favorite = ChatFlags.has(currentAccount, dialogId, ChatFlags.FAVORITE);
        final boolean self = dialogId == UserConfig.getInstance(currentAccount).getClientUserId();
        final List<Long> one = Collections.singletonList(dialogId);
        add(dialog.pinned ? R.drawable.msg_unpin : R.drawable.msg_pin, dialog.pinned ? R.string.UnpinFromTop : R.string.PinToTop, () -> pin(mc, dialog));
        if (unread) add(R.drawable.msg_markread, R.string.MarkAsRead, read);
        // a public history belongs to all, only what this phone keeps of it can go
        final boolean stored = channel && (!group.megagroup || ChatObject.isPublic(group));
        add(R.drawable.msg_clear, stored ? R.string.ClearHistoryCache : R.string.ClearHistory, () -> act.accept(CLEAR));
        add(group != null ? R.drawable.msg_leave : R.drawable.msg_delete, group == null ? R.string.DeleteChatUser : channel && !group.megagroup ? R.string.LeaveChannelMenu : R.string.LeaveMegaMenu, () -> act.accept(DELETE));
        if (!self) add(muted ? R.drawable.msg_unmute : R.drawable.msg_mute, muted ? R.string.ChatsUnmute : R.string.ChatsMute, () -> {
            if (!muted) {
                page.showDialog(AlertsCreator.createMuteAlert(page, dialogId, 0, page.getResourceProvider()));
                return;
            }
            NotificationsController.getInstance(currentAccount).setDialogNotificationsSettings(dialogId, 0, NotificationsController.SETTING_MUTE_UNMUTE);
            BulletinFactory.createMuteBulletin(page, false, null).show();
        });
        add(favorite ? R.drawable.msg_unfave : R.drawable.msg_fave, favorite ? R.string.NekoFavoriteRemove : R.string.NekoFavoriteAdd, () -> ChatFlags.set(currentAccount, one, ChatFlags.FAVORITE, !favorite));
        add(R.drawable.neko_category_add, R.string.NekoCatAddDialog, () -> CategorySheet.add(page, one, () -> { }));
        final boolean hide = LockSettings.hides(currentAccount, one);
        add(hide ? R.drawable.neko_hide : R.drawable.neko_eye, hide ? R.string.Hide : R.string.Unhide, () -> LockSettings.toggleHidden(page, one, () -> { }));
    }

    private void add(int icon, int name, Runnable action) {
        final ImageView v = new ImageView(getContext());
        v.setScaleType(ImageView.ScaleType.CENTER);
        v.setImageResource(icon);
        ThemeBind.colorFilter(v, Theme.key_windowBackgroundWhiteGrayIcon, PorterDuff.Mode.SRC_IN);
        Press.icon(v, resourcesProvider);
        v.setContentDescription(getString(name));
        if (Build.VERSION.SDK_INT >= 26) v.setTooltipText(getString(name));
        // the action may open a page or a question, so the sheet goes first
        v.setOnClickListener(x -> {
            if (isDismissed()) return;
            next = action;
            dismiss();
        });
        actions.addView(v, LayoutHelper.createLinear(0, ICONS, 1f));
    }

    /** Where the reading stopped here, else at the first unread message. A message that was found is only where the preview begins. */
    private void openChat() {
        final Bundle args = new Bundle(chat.getArguments());
        args.remove("message_id");
        page.presentFragment(new ChatActivity(args));
    }

    private void pin(MessagesController mc, TLRPC.Dialog dialog) {
        if (!dialog.pinned) {
            int pinned = 0;
            for (TLRPC.Dialog d : LockPins.complete(currentAccount, dialog.folder_id, mc.getDialogs(dialog.folder_id))) {
                if (!(d instanceof TLRPC.TL_dialogFolder) && d.pinned && DialogObject.isEncryptedDialog(d.id) == DialogObject.isEncryptedDialog(dialogId)) pinned++;
            }
            final boolean premium = UserConfig.getInstance(currentAccount).isPremium();
            final int max = dialog.folder_id != 0 ? premium ? mc.maxFolderPinnedDialogsCountPremium : mc.maxFolderPinnedDialogsCountDefault
                    : premium ? mc.config.maxPinnedDialogsCountPremium.get() : mc.config.maxPinnedDialogsCountDefault.get();
            if (pinned >= max) {
                page.showDialog(new LimitReachedBottomSheet(page, page.getParentActivity(), LimitReachedBottomSheet.TYPE_PIN_DIALOGS, currentAccount, null));
                return;
            }
        }
        mc.pinDialog(dialogId, !dialog.pinned, null, 0);
    }

    @Override
    public boolean needCloseLastFragment(INavigationLayout l) {
        if (l.getFragmentStack().size() <= 1) dismiss();
        return true;
    }

    @Override
    protected boolean canDismissWithSwipe() {
        return false;
    }

    @Override
    public void onStart() {
        super.onStart();
        layout.onResume();
    }

    /** The chat's page ends with the sheet. Not in a listener: the page that shows a dialog puts its own there. */
    @Override
    public void onStop() {
        super.onStop();
        layout.removeAllFragments();
        if (next != null) AndroidUtilities.runOnUIThread(next);
    }

    @Override
    public void onBackPressed() {
        if (PhotoViewer.hasInstance() && PhotoViewer.getInstance().isVisible()) {
            PhotoViewer.getInstance().closePhoto(true, false);
        } else if (layout.getFragmentStack().size() > 1) {
            layout.onBackPressed();
        } else {
            super.onBackPressed();
        }
    }
}
