package org.nekograph.core;

import static org.telegram.messenger.LocaleController.getString;

import org.telegram.messenger.R;

import java.util.Arrays;

/** Telegram's word list calls every app Telegram. Where this app is meant and not the network, it has its own name. */
public final class OwnName {

    private static final int[] NAMES = sorted(R.string.AppName, R.string.AppNameBeta, R.string.NotificationHiddenName, R.string.NotificationHiddenChatName, R.string.SecretChatName);
    private static final int[] SENTENCES = sorted(
            // what Android has to allow
            R.string.ContactsPermissionAlert, R.string.NotificationsPermissionAlertSubtitle, R.string.PermissionStorageWithHint, R.string.PermissionNoAudioWithHint,
            R.string.PermissionNoBluetoothWithHint, R.string.PermissionNoAudioVideoWithHint, R.string.PermissionNoCameraWithHint, R.string.PermissionNoCameraMicVideo,
            R.string.PermissionNoLocation, R.string.PermissionNoLocationStory, R.string.PermissionNoLocationFriends, R.string.PermissionNoLocationNavigation,
            R.string.PermissionNoContactsSharing, R.string.PermissionNoContactsSaving, R.string.PermissionNoStorageAvatar, R.string.PermissionNoAudioStorageStory,
            R.string.PermissionDrawAboveOtherApps, R.string.PermissionDrawAboveOtherAppsGroupCall, R.string.PermissionXiaomiLockscreen, R.string.PermissionFSILockscreen,
            R.string.QRCodePermissionNoCameraWithHint, R.string.VoipNeedMicPermissionWithHint, R.string.VoipNeedMicCameraPermissionWithHint, R.string.VoipNeedCameraPermission,
            R.string.AgeVerificationNeedCameraPermission, R.string.BotLocationPermissionRequestDeniedApp,
            // its lock
            R.string.UnlockToUse, R.string.AppLocked, R.string.CreatePasscodeInfoPIN, R.string.CreatePasscodeInfoPassword, R.string.EnterYourPasscodeInfo, R.string.EnterYourTelegramPasscode,
            R.string.WalletAuthorizeTransactionPasscode, R.string.ScreenCaptureAlert,
            // its files
            R.string.StorageUsageTelegram, R.string.StorageUsageTelegramLess, R.string.ClearTelegramCache, R.string.TelegramCacheSize, R.string.LocalDatabaseSize, R.string.ClearingCacheDescription,
            R.string.MigrateOldFolderDescription, R.string.SdCardAlert, R.string.SdCardErrorDescription, R.string.OptimizingTelegram, R.string.ImportImportingInfo,
            // its browser
            R.string.BrowserSettingsCustomTabs, R.string.BrowserSettingsNoCustomTabsInfo, R.string.BrowserSettingsEnableInfo, R.string.BrowserSettingsCookiesInfo, R.string.BrowserExternalRestricted,
            // its version
            R.string.TelegramVersion, R.string.AppUpdate, R.string.UpdateTelegram, R.string.UpdateAppAlert, R.string.UnsupportedMedia2, R.string.UnsupportedMessageMessage, R.string.UnsupportedBlockMessage,
            R.string.StoryUnsupported, R.string.GiftOnchainErrorUnsupported,
            // the rest
            R.string.NoChats, R.string.ProfilePopupNotificationInfo, R.string.IncomingCallsSystemSettingDescription, R.string.LiveLocationPausedText, R.string.RoundVideoCompositionInfo);

    private OwnName() {
    }

    private static int[] sorted(int... texts) {
        Arrays.sort(texts);
        return texts;
    }

    /** Only the name and nothing else. */
    public static boolean isName(int text) {
        return Arrays.binarySearch(NAMES, text) >= 0;
    }

    public static String in(int text, String said) {
        return said == null || Arrays.binarySearch(SENTENCES, text) < 0 ? said : said.replace("Telegram", getString(R.string.NekoName));
    }
}
