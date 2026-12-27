package org.nekograph.feature.message;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.design.Pages;
import org.nekograph.feature.favorite.FavoriteMessages;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.utils.recorder.round.RoundVideoSession.CameraFacing;
import org.telegram.utils.settings.SharedSettings;

import java.util.ArrayList;
import java.util.Collections;

/** Small switches for playing, recording and what stands around the text field. */
public final class MediaHabits {

    public static final Setting tapEdge = Setting.official("media_tap_edge", R.string.NekoTapEdge, () -> SharedConfig.nextMediaTap, SharedConfig::toggleNextMediaTap).info(R.string.NekoTapEdgeInfo);
    public static final Setting sensor = Setting.official("media_sensor", R.string.NekoSensor, () -> SharedConfig.raiseToListen, SharedConfig::toggleRaiseToListen).info(R.string.NekoSensorInfo);
    public static final Setting keepNext = Setting.toggle("music_keep_next", R.string.NekoKeepNext, false);
    public static final Setting stopNext = Setting.toggle("music_stop_next", R.string.NekoStopNext, false);
    public static final Setting reactions = Setting.toggle("menu_reactions", R.string.NekoMenuReactions, true);
    public static final Setting noGreeting = Setting.toggle("chat_no_greeting", R.string.NekoNoGreeting, false).info(R.string.NekoNoGreetingInfo);
    public static final Setting botButton = Setting.toggle("chat_bot_button", R.string.NekoBotButton, true);
    public static final Setting attachCamera = Setting.toggle("attach_camera", R.string.NekoAttachCamera, true).info(R.string.NekoAttachCameraInfo);
    public static final Setting sendAs = Setting.toggle("chat_send_as", R.string.NekoSendAs, true).info(R.string.NekoSendAsInfo);
    public static final Setting backCamera = Setting.toggle("round_back_camera", R.string.NekoBackCamera, false).keywords("кружки");
    public static final Setting askCamera = Setting.toggle("round_ask_camera", R.string.NekoRoundAsk, false).info(R.string.NekoRoundAskInfo).keywords("front back selfie кружки");
    public static final Setting loadRound = Setting.toggle("round_auto_load", R.string.NekoRoundLoad, false).info(R.string.NekoRoundLoadInfo).keywords("auto download traffic кружки");
    public static final Setting stopMusic = Setting.official("record_stop_music", R.string.NekoStopMusic, () -> SharedConfig.pauseMusicOnRecord, SharedConfig::togglePauseMusicOnRecord);

    public static final Setting photoQuality = Setting.slider("photo_quality", R.string.NekoPhotoQuality, 87, 1, 100);
    /** Longest side of a sent photo. */
    public static final Setting photoSide = Setting.pick("photo_side", R.string.NekoPhotoSide, 1, R.string.NekoPhotoSide800, R.string.NekoPhotoSide1280, R.string.NekoPhotoSide1920, R.string.NekoPhotoSide2560);
    public static final int[] SIDES = {800, 1280, 1920, 2560};
    public static final Setting noThemes = Setting.toggle("chat_no_user_themes", R.string.NekoNoThemes, false).info(R.string.NekoNoThemesInfo);

    public static final Setting nextPhoto = Setting.toggle("media_next_photo", R.string.NekoNextPhoto, false).info(R.string.NekoNextPhotoInfo);
    public static final Setting gifBar = Setting.toggle("media_gif_bar", R.string.NekoGifBar, false).info(R.string.NekoGifBarInfo);
    public static final Setting ownPlayer = Setting.toggle("media_own_player", R.string.NekoOwnPlayer, true);
    public static final Setting wideMedia = Setting.toggle("media_wide", R.string.NekoWideMedia, true).info(R.string.NekoWideMediaInfo).onChange(MediaHabits::measureAgain);

    /** The last answer about the camera of round videos, null before the first one. */
    private static CameraFacing answer;

    private MediaHabits() {
    }

    /** The camera a round video starts with; last is the one that was used before. */
    public static CameraFacing roundCamera(CameraFacing last) {
        if (askCamera.on() && answer != null) return answer;
        return backCamera.on() ? CameraFacing.BACK : last;
    }

    /** The record button has become a camera: a small menu above it offers both sides. @return whether it is shown */
    public static boolean asksCamera(ViewGroup window, Theme.ResourcesProvider colors, View button) {
        if (!askCamera.on()) return false;
        final boolean back = roundCamera(SharedSettings.roundVideoLastCamera.get()) == CameraFacing.BACK;
        final ItemOptions menu = ItemOptions.makeOptions(window, colors, button)
                .addChecked(!back, getString(R.string.NekoCameraFront), () -> answer = CameraFacing.FRONT)
                .addChecked(back, getString(R.string.NekoCameraBack), () -> answer = CameraFacing.BACK)
                .dontFocus().setDimAlpha(0).forceTop(true).show();
        closeWith(button, menu);
        return true;
    }

    /** A menu without focus does not get the back key: it goes when the page goes. */
    private static void closeWith(View button, ItemOptions menu) {
        final View.OnAttachStateChangeListener page = new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View view) {
            }

            @Override
            public void onViewDetachedFromWindow(View view) {
                menu.dismiss();
            }
        };
        button.addOnAttachStateChangeListener(page);
        menu.setOnDismiss(() -> button.removeOnAttachStateChangeListener(page));
    }

    /** Round videos that the rules for videos would leave where they are. */
    public static boolean loadsRound(TLRPC.Message message) {
        return loadRound.on() && MessageObject.isRoundVideoMessage(message);
    }

    private static void measureAgain() {
        AndroidUtilities.roundMessageSize = 0;
        AndroidUtilities.checkDisplaySize(ApplicationLoader.applicationContext, null);
        Pages.rebuild();
    }

    /** Opens a downloaded video in another app when that is chosen; a GIF, which may have the bar of a video, stays here. */
    public static boolean playsOutside(MessageObject message, Activity activity) {
        if (ownPlayer.on() || SmallWindow.isWanted() || message == null || activity == null || !message.isVideo() || message.isNewGif() || message.isSecretMedia() || !message.mediaExists && !message.attachPathExists) return false;
        return AndroidUtilities.openForView(message, activity, null, false);
    }

    /** The end of the menus of the player. toSaved: sends the track to Saved Messages. */
    public static void musicRows(ItemOptions menu, MessageObject m, boolean mayLeave, BulletinFactory notes, Runnable toSaved, Context context, Theme.ResourcesProvider colors) {
        menu.addGap();
        final boolean marked = FavoriteMessages.has(m);
        menu.addIf(mayLeave && FavoriteMessages.canMark(m), marked ? R.drawable.msg_unfave : R.drawable.msg_fave, getString(marked ? R.string.NekoFavoriteRemove : R.string.NekoFavoriteAdd), () -> FavoriteMessages.toggle(m.currentAccount, Collections.singletonList(m), notes));
        menu.addIf(mayLeave, R.drawable.neko_cloud, getString(R.string.NekoSendToSaved), () -> {
            toSaved.run();
            notes.createSimpleBulletin(R.raw.saved_messages, getString(R.string.AudioSaveToSavedMessagesSaved)).show();
        });
        menu.add(R.drawable.msg_settings, getString(R.string.Settings), () -> askMusic(context, colors));
    }

    /** The settings in the menu of the player. */
    public static void askMusic(Context context, Theme.ResourcesProvider colors) {
        final int now = (keepNext.on() ? 1 : 0) | (stopNext.on() ? 2 : 0);
        Ask.ticks(context, colors, null, null, now, new int[]{keepNext.title, stopNext.title}, R.string.Save, bits -> {
            keepNext.set((bits & 1) != 0);
            stopNext.set((bits & 2) != 0);
        }).show();
    }

    /** A track has ended; next is its follower in the list. */
    public static boolean stopsMusic(ArrayList<MessageObject> list, int next) {
        return stopNext.on() || keepNext.on() && next >= 0 && next < list.size() && !list.get(next).mediaExists;
    }
}
