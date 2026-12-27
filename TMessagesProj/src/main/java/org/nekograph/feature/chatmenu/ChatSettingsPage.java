package org.nekograph.feature.chatmenu;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.nekograph.design.Ask;
import org.nekograph.design.RowPage;
import org.nekograph.feature.kept.Kept;
import org.nekograph.feature.kept.KeptPage;
import org.nekograph.feature.lock.LockSettings;
import org.nekograph.feature.lock.Locks;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;
import java.util.Collections;

/** The settings of one chat. */
public final class ChatSettingsPage extends RowPage {

    private static final int RESET = 1, READ_ONLY = 1, WALLPAPER = 2, DOWNLOADS = 3, LOCK = 4, EXPORT = 5, KEPT = 6, TEXTS = 7;

    private final long dialogId;

    public ChatSettingsPage(long dialogId) {
        this.dialogId = dialogId;
    }

    public long getDialogId() {
        return dialogId;
    }

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.NekoChatSettings);
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        menu.addItem(RESET, R.drawable.msg_reset).setContentDescription(getString(R.string.Reset));
    }

    @Override
    protected void onMenu(int id) {
        if (id == RESET) Ask.confirm(this, getString(R.string.NekoReset), formatString(R.string.NekoResetSectionText, getTitle()), getString(R.string.Reset), true, this::reset);
    }

    private void reset() {
        if (Locks.isLocked(currentAccount, dialogId)) LockSettings.toggleLock(this, Collections.singletonList(dialogId), () -> listView.adapter.update(true));
        ChatSettings.setReadOnly(currentAccount, dialogId, false);
        ChatSettings.setDownloads(currentAccount, dialogId, 0);
        OwnWallpaper.remove(currentAccount, dialogId);
        listView.adapter.update(true);
    }

    @Override
    public void onResume() {
        super.onResume();
        OwnWallpaper.stopChoosing();
        listView.adapter.update(false);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asCheck(LOCK, getString(R.string.NekoLockChat)).setChecked(Locks.isLocked(currentAccount, dialogId)));
        items.add(UItem.asShadow(getString(R.string.NekoLockChatInfo)));
        items.add(UItem.asCheck(READ_ONLY, getString(R.string.NekoNoWriting)).setChecked(ChatSettings.isReadOnly(currentAccount, dialogId)));
        items.add(UItem.asShadow(getString(R.string.NekoNoWritingInfo)));
        items.add(UItem.asButton(WALLPAPER, getString(R.string.NekoChatWallpaper), getString(OwnWallpaper.has(currentAccount, dialogId) ? R.string.NekoChatWallpaperOwn : R.string.Default)));
        items.add(UItem.asShadow(getString(R.string.NekoChatWallpaperInfo)));
        items.add(UItem.asButton(DOWNLOADS, getString(R.string.NekoChatDownloads), Ask.names(ChatSettings.downloads(currentAccount, dialogId), ChatSettings.KINDS)));
        items.add(UItem.asShadow(getString(R.string.NekoChatDownloadsInfo)));
        // nothing of a secret chat is kept or leaves it
        if (DialogObject.isEncryptedDialog(dialogId)) return;
        if (Kept.deleted.on() || Kept.hasDeleted(currentAccount, dialogId)) {
            items.add(UItem.asButton(KEPT, getString(R.string.NekoKeptTitle)));
            items.add(UItem.asShadow(getString(R.string.NekoKeptRow)));
        }
        if (Kept.edits.on() || Kept.hasTexts(currentAccount, dialogId)) {
            items.add(UItem.asButton(TEXTS, getString(R.string.NekoEditsTitle)));
            items.add(UItem.asShadow(getString(R.string.NekoEditsRow)));
        }
        if (!ChatExport.fits(currentAccount, dialogId)) return;
        items.add(UItem.asButton(EXPORT, getString(R.string.NekoExport)));
        items.add(UItem.asShadow(getString(R.string.NekoExportRow)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == LOCK) {
            LockSettings.toggleLock(this, Collections.singletonList(dialogId), () -> listView.adapter.update(true));
        } else if (item.id == READ_ONLY) {
            ChatSettings.setReadOnly(currentAccount, dialogId, !ChatSettings.isReadOnly(currentAccount, dialogId));
            listView.adapter.update(true);
        } else if (item.id == WALLPAPER) {
            Ask.pick(this, getString(R.string.NekoChatWallpaper), new CharSequence[]{getString(R.string.Default), getString(R.string.NekoChatWallpaperChoose)}, OwnWallpaper.has(currentAccount, dialogId) ? 1 : 0, own -> {
                if (own == 1) {
                    OwnWallpaper.choose(this, dialogId);
                } else {
                    OwnWallpaper.remove(currentAccount, dialogId);
                    listView.adapter.update(true);
                }
            });
        } else if (item.id == KEPT) {
            presentFragment(KeptPage.deleted(dialogId));
        } else if (item.id == TEXTS) {
            presentFragment(KeptPage.texts(dialogId, 0));
        } else if (item.id == EXPORT) {
            ChatExport.ask(this, dialogId);
        } else if (item.id == DOWNLOADS) {
            Ask.tick(this, getString(R.string.NekoChatDownloads), ChatSettings.downloads(currentAccount, dialogId), ChatSettings.KINDS, kinds -> {
                ChatSettings.setDownloads(currentAccount, dialogId, kinds);
                listView.adapter.update(true);
            });
        }
    }
}
