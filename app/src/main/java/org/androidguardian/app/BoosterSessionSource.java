package org.androidguardian.app;

import android.app.Activity;
import java.util.function.Consumer;

/** Session discovery has its own lifetime, confined to one user-approved gain request. */
interface BoosterSessionSource extends AutoCloseable {
    interface Factory {
        BoosterSessionSource create(Activity activity, int[] playerUids, Consumer<int[]> changed);
    }
    void start();
    @Override void close();
}
