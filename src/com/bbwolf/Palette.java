package com.bbwolf;

import java.io.IOException;

/** Decodes an external 256-entry, 6-bit-per-channel VGA palette. */
public final class Palette {
    private Palette() {}
    public static int[] decode(byte[] bytes) throws IOException {
        if (bytes == null || bytes.length != 768)
            throw new IOException("Missing or invalid 768-byte palette.vga");
        int[] colors = new int[256];
        for (int i = 0; i < colors.length; i++) {
            int color = 0xff000000;
            for (int ch = 0; ch < 3; ch++) {
                int v = bytes[i * 3 + ch] & 255;
                if (v > 63) throw new IOException("Invalid VGA palette component");
                color |= ((v * 255 + 31) / 63) << (16 - 8 * ch);
            }
            colors[i] = color;
        }
        return colors;
    }
}
