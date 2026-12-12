package com.bbwolf;

/**
 * Wolf3D proportional font. Binary layout (little endian, 16-bit fields):
 * height (word), location[256] (words), width[256] (bytes), glyph bitmaps.
 */
public class Font {

    public final int height;
    public final int[] location = new int[256];
    public final int[] width = new int[256];
    private final byte[] data;

    public Font(byte[] chunk) {
        height = Util.le16(chunk, 0);
        int o = 2;
        for (int i = 0; i < 256; i++) {
            location[i] = Util.le16(chunk, o);
            o += 2;
        }
        for (int i = 0; i < 256; i++) {
            width[i] = chunk[o + i] & 255;
        }
        data = chunk;
    }

    public int measure(String s) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) {
            w += width[s.charAt(i) & 255];
        }
        return w;
    }

    /** Draws text into a palette-indexed framebuffer. */
    public void draw(byte[] screen, int sw, int sh, int x, int y, String s, int color) {
        for (int c = 0; c < s.length(); c++) {
            int ch = s.charAt(c) & 255;
            int w = width[ch];
            int base = location[ch];
            for (int col = 0; col < w; col++) {
                int px = x + col;
                if (px < 0 || px >= sw) {
                    continue;
                }
                for (int row = 0; row < height; row++) {
                    int py = y + row;
                    if (py < 0 || py >= sh) {
                        continue;
                    }
                    if (data[base + row * w + col] != 0) {
                        screen[py * sw + px] = (byte) color;
                    }
                }
            }
            x += w;
        }
    }
}
