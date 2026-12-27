package org.nekograph.feature.general;

import org.nekograph.Proof;
import org.telegram.messenger.AndroidUtilities;

import java.util.ArrayList;
import java.util.List;

/** Faults of made-up threads, handed to a made-up handler, so that the app lives on. */
public final class CrashTest {

    private CrashTest() {
    }

    public static String run() throws Exception {
        final Thread.UncaughtExceptionHandler real = Thread.getDefaultUncaughtExceptionHandler();
        final List<Throwable> handed = new ArrayList<>();
        Thread.setDefaultUncaughtExceptionHandler((thread, fault) -> handed.add(fault));
        try {
            LastCrash.install();
            final Throwable fault = new IllegalStateException("made up fault");
            final String kept = fail(fault);
            Proof.that(kept.contains("made up fault") && kept.contains("made up thread") && kept.contains(fault.getStackTrace()[0].toString()), "a fault is kept with its thread and its place", kept);
            Proof.that(handed.size() == 1 && handed.get(0) == fault, "the one who handles faults gets it too, once", handed);
            Proof.that(LastCrash.row.isVisible(), "its row is there", "hidden");
            final String long_ = fail(new IllegalStateException(new String(new char[500_000]).replace('\0', 'x'), fault));
            Proof.that(LastCrash.file().length() < LastCrash.LONGEST + 100 && long_.contains("Nekograph") && long_.contains("made up fault"), "a very long one is cut in the middle", LastCrash.file().length());
            final String after = fail(new RuntimeException() {
                @Override
                public String getMessage() {
                    throw new IllegalStateException("a fault in the fault");
                }
            });
            Proof.that(handed.size() == 3 && after.equals(long_), "a fault that cannot be written down neither loops nor spoils the file", handed.size());
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(real);
        }
        return "crash finished";
    }

    /** What the file says after a thread ended with it. */
    private static String fail(Throwable fault) throws InterruptedException {
        final Thread thread = new Thread(() -> CrashTest.<RuntimeException>raise(fault), "made up thread");
        thread.start();
        thread.join();
        return AndroidUtilities.readRes(LastCrash.file());
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void raise(Throwable fault) throws T {
        throw (T) fault;
    }

    /** A real one: the app ends. */
    public static String end() {
        AndroidUtilities.runOnUIThread(() -> {
            throw new IllegalStateException("made up end");
        }, 300);
        return "the app ends now";
    }

    public static String kept() {
        return "kept " + LastCrash.file().exists() + " " + LastCrash.row.isVisible();
    }
}
