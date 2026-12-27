package org.nekograph.feature.map;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.Resources;

import java.io.File;

/** The app as the library sees it: without its name, which would go out with every question, and with a folder that is emptied as cache. */
final class MapSpace extends ContextWrapper {

    private final Resources resources;

    MapSpace(Context app, Resources resources) {
        super(app);
        this.resources = resources;
    }

    @Override public Context getApplicationContext() { return this; }
    @Override public String getPackageName() { return ""; }
    @Override public File getFilesDir() { return getCacheDir(); }
    @Override public Resources getResources() { return resources; }
}
