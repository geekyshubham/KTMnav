package app.ktmnav.backend;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.Process;

/** One high-priority thread for reading navigation notifications and running the countdown, away from the UI thread. */
final class GuidanceThread {
    private static Handler handler;

    private GuidanceThread() {
    }

    static synchronized Handler handler() {
        if (handler == null) {
            HandlerThread thread = new HandlerThread("ktmnav-guidance", Process.THREAD_PRIORITY_DISPLAY);
            thread.start();
            handler = new Handler(thread.getLooper());
        }
        return handler;
    }
}
