package org.nekograph.feature.voice;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Dialog;
import android.content.Context;

import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;

import java.nio.ByteBuffer;
import java.util.Objects;
import java.util.function.Consumer;

/** The chosen voice, one for messages and one for calls, the work on the sound, and how finely a message is recorded. */
public final class Voice {

    static final int OFF = 0, SPEED = 1;
    private static final int ROBOT = 2, ALIEN = 3, HOARSE = 4, MODULATION = 5, ECHO = 11, NOISE = 12, CAVE = 15;

    private static final String[] SIGNS = {"❌", "⏩", "🤖", "👽", "🗣️", "🎛️", "🧒", "🐁", "👨", "👩", "👺", "🎙️", "💥", "🎈", "🎈", "🕳️"};

    /** Half tones of the voices that are only higher or lower. */
    private static final int[] HALF_TONES = {0, 0, 0, 0, 0, 0, 9, 11, -3, 3, -8, 0, 0, 12, -5, 0};

    /** Recorded at this part of the rate and played at the whole, from thick to thin. */
    private static final float[] SPEEDS = {2f, 1.378f, .689f, .5f};

    /** A break this long starts from silence, so that nothing of an older recording is heard. */
    private static final long BREAK = 500_000_000L;

    public static final Voice MESSAGE = new Voice("voice"), CALL = new Voice("voice_call");

    public static final Setting quality = Setting.pick("voice_quality", R.string.NekoVoiceQuality, 0, R.string.NekoVoiceQuality768, R.string.NekoVoiceQuality256, R.string.NekoVoiceQuality128)
            .info(R.string.NekoVoiceQualityInfo).keywords("sample rate microphone recorder");
    /** The names count 16 bits for each of these. */
    private static final int[] RATES = {48_000, 16_000, 8_000};

    final Setting kind;
    private final Setting speed, halfTones, echoVolume, echoDelay, noiseVolume;
    private final Setting[] all;

    private VoiceFilter filter;
    private VoiceBand band;
    private int made = -1;
    private long last;

    private Voice(String key) {
        kind = Setting.pick(key, R.string.NekoVoice, OFF, R.string.NekoVoiceOff, R.string.NekoVoiceSpeed, R.string.NekoVoiceRobot, R.string.NekoVoiceAlien, R.string.NekoVoiceHoarse,
                R.string.NekoVoiceModulation, R.string.NekoVoiceChild, R.string.NekoVoiceMouse, R.string.NekoVoiceMan, R.string.NekoVoiceWoman, R.string.NekoVoiceMonster, R.string.NekoVoiceEcho,
                R.string.NekoVoiceNoise, R.string.NekoVoiceHelium, R.string.NekoVoiceHexafluoride, R.string.NekoVoiceCave);
        speed = Setting.pick(key + "_speed", R.string.NekoVoiceSpeed, 2, R.string.NekoVoiceSpeed1, R.string.NekoVoiceSpeed2, R.string.NekoVoiceSpeed3, R.string.NekoVoiceSpeed4);
        halfTones = Setting.slider(key + "_half_tones", R.string.NekoVoiceHalfTones, 5, -12, 12);
        echoVolume = Setting.slider(key + "_echo_volume", R.string.NekoVoiceVolume, 7, 1, 9);
        echoDelay = Setting.slider(key + "_echo_delay", R.string.NekoVoiceDelay, 5, 1, 9);
        noiseVolume = Setting.slider(key + "_noise_volume", R.string.NekoVoiceVolume, 7, 1, 9);
        all = new Setting[]{kind, speed, halfTones, echoVolume, echoDelay, noiseVolume};
        for (Setting one : all) one.when(() -> false);
    }

    /** They are chosen on the page of the voices and have no rows. */
    public Setting[] all() {
        return all;
    }

    /** The rate whose tones the next voice message keeps. Telegram's recorder has one rate only, so the others are made by {@link VoiceBand}. */
    public static int recorded() {
        return RATES[quality.get()];
    }

    /** The rate the microphone has to use. */
    public int rate(int rate) {
        return kind.get() == SPEED ? Math.round(rate * SPEEDS[speed.get()]) : rate;
    }

    public void change(ByteBuffer sound, int length, int rate) {
        final int kept = this == MESSAGE ? recorded() : rate;
        final int now = Objects.hash(rate, kept, kind.get(), halfTones.get(), echoVolume.get(), echoDelay.get(), noiseVolume.get());
        final long time = System.nanoTime();
        if (now != made || time - last > BREAK) {
            filter = make(rate);
            band = kept < rate ? new VoiceBand(rate, kept) : null;
        }
        made = now;
        last = time;
        if (filter != null) filter.process(sound, length);
        if (band != null) band.process(sound, length);
    }

    private VoiceFilter make(int rate) {
        final int now = kind.get();
        switch (now) {
            case OFF:
            case SPEED:
                return null;
            case ROBOT:
                return new VoiceFilter(VoiceFilter.Kind.ROBOT, rate, 1, 0, 0);
            case ALIEN:
                return new VoiceFilter(VoiceFilter.Kind.ALIEN, rate, 1, 0, 0);
            case HOARSE:
                return new VoiceFilter(VoiceFilter.Kind.HOARSE, rate, 1, 0, 0);
            case ECHO:
                return new VoiceFilter(VoiceFilter.Kind.ECHO, rate, 1, echoVolume.get() * .1f, echoDelay.get() * .1f);
            case CAVE:
                return new VoiceFilter(VoiceFilter.Kind.ECHO, rate, 1, .7f, .1f);
            case NOISE:
                return new VoiceFilter(VoiceFilter.Kind.NOISE, rate, 1, noiseVolume.get() * .1f, 0);
            default:
                return new VoiceFilter(VoiceFilter.Kind.PITCH, rate, (float) Math.pow(2, (now == MODULATION ? halfTones.get() : HALF_TONES[now]) / 12.), 0, 0);
        }
    }

    boolean isOn() {
        return kind.get() != OFF;
    }

    int count() {
        return SIGNS.length - (this == CALL ? 1 : 0);
    }

    /** A call has no speed: what comes in must go out at once. */
    int at(int row) {
        return this == CALL && row >= SPEED ? row + 1 : row;
    }

    String name(int kind) {
        return SIGNS[kind] + "  " + getString(this.kind.options[kind]);
    }

    String value(int kind) {
        switch (kind) {
            case SPEED:
                return getString(speed.options[speed.get()]);
            case MODULATION:
                return String.valueOf(halfTones.get());
            case ECHO:
                return formatString(R.string.NekoVoiceEchoValue, echoVolume.get() * 10, echoDelay.get() / 10f);
            case NOISE:
                return noiseVolume.get() * 10 + "%";
            default:
                return "";
        }
    }

    void choose(Context context, Theme.ResourcesProvider colors, Consumer<Dialog> show, int value, Runnable done) {
        kind.set(value);
        done.run();
        switch (value) {
            case SPEED:
                final CharSequence[] names = new CharSequence[speed.options.length];
                for (int i = 0; i < names.length; i++) names[i] = getString(speed.options[i]);
                show.accept(Ask.pick(context, colors, getString(speed.title), names, speed.get(), at -> {
                    speed.set(at);
                    done.run();
                }));
                break;
            case MODULATION:
                show.accept(Ask.number(context, colors, halfTones, String::valueOf, done));
                break;
            case ECHO:
                show.accept(Ask.number(context, colors, echoVolume, n -> n * 10 + "%", () -> {
                    done.run();
                    show.accept(Ask.number(context, colors, echoDelay, n -> formatString(R.string.NekoVoiceSeconds, n / 10f), done));
                }));
                break;
            case NOISE:
                show.accept(Ask.number(context, colors, noiseVolume, n -> n * 10 + "%", done));
                break;
        }
    }
}
