package com.bbwolf;

public final class Util {

    private Util() {
    }

    public static int le16(byte[] b, int o) {
        return (b[o] & 255) | ((b[o + 1] & 255) << 8);
    }

    public static int le24(byte[] b, int o) {
        return (b[o] & 255) | ((b[o + 1] & 255) << 8) | ((b[o + 2] & 255) << 16);
    }

    public static int le32(byte[] b, int o) {
        return (b[o] & 255) | ((b[o + 1] & 255) << 8)
                | ((b[o + 2] & 255) << 16) | ((b[o + 3] & 255) << 24);
    }

    /** 16.16 fixed point multiply. */
    public static int fmul(int a, int b) {
        return (int) (((long) a * (long) b) >> 16);
    }

    /** 16.16 fixed point divide. */
    public static int fdiv(int a, int b) {
        if (b == 0) {
            return a < 0 ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        }
        return (int) ((((long) a) << 16) / b);
    }

    public static int abs(int v) {
        return v < 0 ? -v : v;
    }

    public static int clamp(int v, int lo, int hi) {
        if (v < lo) {
            return lo;
        }
        if (v > hi) {
            return hi;
        }
        return v;
    }

    public static byte[] slice(byte[] src, int off, int len) {
        byte[] out = new byte[len];
        System.arraycopy(src, off, out, 0, len);
        return out;
    }
}
