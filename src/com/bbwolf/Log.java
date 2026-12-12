package com.bbwolf;

/** Captures the last error so it can be shown on the device screen. */
public final class Log {

    private static String lastError;

    private Log() {
    }

    public static void error(String where, Throwable t) {
        String msg;
        try {
            msg = t.toString();
            String m = t.getMessage();
            if (m != null && msg.indexOf(m) < 0) {
                msg = msg + ": " + m;
            }
        } catch (Throwable t2) {
            msg = "unknown error";
        }
        lastError = where + " -> " + msg;
        mark("ERROR " + lastError);
    }

    /** Writes to System.out, which BlackBerry OS mirrors into the device event log. */
    public static void mark(String message) {
        try {
            System.out.println("WOLF: " + message);
        } catch (Throwable t) {
            // ignore
        }
    }

    public static void error(Throwable t) {
        error("app", t);
    }

    public static String lastError() {
        return lastError;
    }

    public static void clear() {
        lastError = null;
    }
}
