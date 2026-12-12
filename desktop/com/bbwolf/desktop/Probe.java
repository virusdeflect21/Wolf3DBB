package com.bbwolf.desktop;

import com.bbwolf.Assets;
import com.bbwolf.Font;
import com.bbwolf.Gfx;
import com.bbwolf.MapData;
import com.bbwolf.Util;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Desktop sanity check for the Wolf3D data loaders. */
public class Probe {

    public static void main(String[] args) throws Exception {
        File dir = new File(args[0]);
        File out = new File(args.length > 1 ? args[1] : "out");
        out.mkdirs();

        Assets a = new Assets(new FileDataSource(dir), "wl1");
        System.out.println("VSWAP pages=" + a.numPages + " walls=" + a.spriteStart
                + " soundStart=" + a.soundStart);
        System.out.println("VGAGRAPH chunks=" + a.numChunks + " pictable=" + a.pictable.length);
        System.out.println("font1 height=" + a.font1.height + " font2 height=" + a.font2.height);
        System.out.println("MAPS num=" + a.numMaps + " rlewTag=0x" + Integer.toHexString(a.rlewTag));
        MapData m = a.loadMap(0);
        System.out.println("map0 '" + m.name + "' " + m.width + "x" + m.height
                + " wall(1,1)=" + m.wallAt(1, 1) + " thing(3,3)=" + m.thingAt(3, 3));

        // wall texture sheet (16 per row)
        int n = a.spriteStart;
        int cols = 16;
        int rows = (n + cols - 1) / cols;
        BufferedImage walls = new BufferedImage(cols * 64, rows * 64, BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < n; i++) {
            byte[] p = a.wallPage(i);
            if (p == null) {
                continue;
            }
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    // wall pages are stored column-major
                    walls.setRGB((i % cols) * 64 + x, (i / cols) * 64 + y,
                            a.palette[p[x * 64 + y] & 255]);
                }
            }
        }
        ImageIO.write(walls, "png", new File(out, "walls.png"));

        // sprite sheet
        int ns = a.numPages - a.spriteStart;
        rows = (ns + cols - 1) / cols;
        BufferedImage sprites = new BufferedImage(cols * 64, rows * 64, BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < ns; i++) {
            byte[] p = a.spritePage(i);
            if (p == null) {
                continue;
            }
            int[] dec;
            try {
                dec = decodeSprite(p);
            } catch (RuntimeException e) {
                System.out.println("sprite " + i + " len=" + p.length
                        + " left=" + Util.le16(p, 0) + " right=" + Util.le16(p, 2));
                StringBuffer sb = new StringBuffer();
                for (int k = 0; k < Math.min(48, p.length / 2); k++) {
                    sb.append(k).append(':').append(Util.le16(p, k * 2)).append(' ');
                }
                System.out.println(sb);
                throw e;
            }
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    int c = dec[y * 64 + x];
                    sprites.setRGB((i % cols) * 64 + x, (i / cols) * 64 + y,
                            c < 0 ? 0 : a.palette[c]);
                }
            }
        }
        ImageIO.write(sprites, "png", new File(out, "sprites.png"));

        // a few pictures
        int[] pics = {Gfx.TITLE, Gfx.STATUSBAR, Gfx.PG13, Gfx.CREDITS, Gfx.HIGHSCORES,
                Gfx.C_OPTIONS, Gfx.FACE1A, Gfx.GUN, Gfx.N_0, Gfx.L_GUY, Gfx.L_A};
        String[] names = {"title", "statusbar", "pg13", "credits", "highscores",
                "options", "face1a", "gun", "n0", "lguy", "la"};
        for (int i = 0; i < pics.length; i++) {
            dumpPic(a, pics[i], new File(out, names[i] + ".png"));
        }

        // font test
        BufferedImage fontImg = new BufferedImage(320, 80, BufferedImage.TYPE_INT_RGB);
        byte[] fb = new byte[320 * 80];
        for (int i = 0; i < fb.length; i++) {
            fb[i] = (byte) 1;
        }
        a.font1.draw(fb, 320, 80, 2, 2, "WOLFENSTEIN 3D PORT", 15);
        a.font2.draw(fb, 320, 80, 2, 30, "The quick brown fox jumps!", 15);
        for (int y = 0; y < 80; y++) {
            for (int x = 0; x < 320; x++) {
                fontImg.setRGB(x, y, a.palette[fb[y * 320 + x] & 255]);
            }
        }
        ImageIO.write(fontImg, "png", new File(out, "font.png"));

        System.out.println("Wrote PNGs to " + out.getAbsolutePath());
    }

    static void dumpPic(Assets a, int chunk, File f) throws Exception {
        byte[] pic = a.picData(chunk);
        if (pic == null) {
            System.out.println("missing chunk " + chunk);
            return;
        }
        int w = a.picWidth(chunk);
        int h = a.picHeight(chunk);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        int nonBlack = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = a.palette[pic[y * w + x] & 255];
                img.setRGB(x, y, c);
                if ((c & 0xFFFFFF) != 0) {
                    nonBlack++;
                }
            }
        }
        System.out.println("chunk " + chunk + " " + w + "x" + h + " nonBlack=" + nonBlack);
        ImageIO.write(img, "png", f);
    }

    /** Decodes a t_compshape sprite page into 64x64 palette indices (-1 = transparent). */
    static int[] decodeSprite(byte[] p) {
        int[] out = new int[64 * 64];
        for (int i = 0; i < out.length; i++) {
            out[i] = -1;
        }
        int left = Util.le16(p, 0);
        int right = Util.le16(p, 2);
        for (int col = left; col <= right; col++) {
            int cmd = Util.le16(p, 4 + (col - left) * 2);
            while (true) {
                int end = Util.le16(p, cmd) >> 1;
                cmd += 2;
                if (end == 0) {
                    break;
                }
                int top = (short) Util.le16(p, cmd);
                cmd += 2;
                int start = Util.le16(p, cmd) >> 1;
                cmd += 2;
                for (int y = start; y < end; y++) {
                    out[y * 64 + col] = p[top + y] & 255;
                }
            }
        }
        return out;
    }
}
