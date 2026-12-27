package org.nekograph.feature.ai;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.KeyStore;
import java.util.Arrays;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.spec.GCMParameterSpec;

/** The owner's API key: encrypted, in its own file, readable on this phone only. It is never logged and in no backup. */
final class ClaudeKey {

    private static final String NAME = "neko_claude", STORE = "AndroidKeyStore", CIPHER = "AES/GCM/NoPadding";
    private static final int IV = 12;

    private static String known;

    private ClaudeKey() {
    }

    private static SharedPreferences file() {
        return ApplicationLoader.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    static boolean isSet() {
        return file().contains(NAME);
    }

    static boolean looksRight(String key) {
        return key.matches("sk-ant-[A-Za-z0-9_-]{20,}");
    }

    /** null if there is none, or if this phone can no longer read it. */
    static synchronized String get() {
        final String saved = file().getString(NAME, null);
        if (saved == null) return null;
        if (known != null) return known;
        try {
            final byte[] bytes = Base64.decode(saved, Base64.NO_WRAP);
            final Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(Cipher.DECRYPT_MODE, secret(), new GCMParameterSpec(128, bytes, 0, IV));
            return known = new String(cipher.doFinal(bytes, IV, bytes.length - IV), StandardCharsets.UTF_8);
        } catch (AEADBadTagException e) {
            // another phone or a reset: nobody can read it any more
            remove();
            return null;
        } catch (Exception e) {
            // the store of the phone does not answer now; the next time it can
            return null;
        }
    }

    static synchronized boolean set(String key) {
        if (save(key)) return true;
        // an entry that this phone can no longer use would refuse every new key
        remove();
        return save(key);
    }

    private static boolean save(String key) {
        try {
            final Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(Cipher.ENCRYPT_MODE, secret());
            final byte[] iv = cipher.getIV(), text = cipher.doFinal(key.getBytes(StandardCharsets.UTF_8));
            final byte[] bytes = Arrays.copyOf(iv, IV + text.length);
            System.arraycopy(text, 0, bytes, IV, text.length);
            file().edit().putString(NAME, Base64.encodeToString(bytes, Base64.NO_WRAP)).apply();
            known = key;
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static synchronized void remove() {
        known = null;
        file().edit().clear().apply();
        try {
            store().deleteEntry(NAME);
        } catch (Exception ignore) {
            // without the file it opens nothing
        }
    }

    static String shown() {
        final String key = get();
        return key == null ? getString(R.string.NekoAiKeyNone) : "sk-ant-…" + key.substring(key.length() - 4);
    }

    private static KeyStore store() throws Exception {
        final KeyStore store = KeyStore.getInstance(STORE);
        store.load(null);
        return store;
    }

    private static Key secret() throws Exception {
        final Key key = store().getKey(NAME, null);
        return key != null ? key : create();
    }

    private static Key create() throws GeneralSecurityException {
        final KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE);
        generator.init(new KeyGenParameterSpec.Builder(NAME, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());
        return generator.generateKey();
    }
}
