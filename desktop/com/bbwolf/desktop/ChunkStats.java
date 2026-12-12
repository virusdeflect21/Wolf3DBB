package com.bbwolf.desktop;

import com.bbwolf.Assets;

import java.io.File;

/** Prints statistics for individual VGAGRAPH chunks. */
public class ChunkStats {

    public static void main(String[] args) throws Exception {
        Assets a = new Assets(new FileDataSource(new File(args[0])), "wl1");
        int[] chunks = {21, 98, 99, 100, 101, 102, 121, 142, 145, 146};
        for (int i = 0; i < chunks.length; i++) {
            int c = chunks[i];
            byte[] d = a.grChunk(c);
            if (d == null) {
                System.out.println(c + ": null");
                continue;
            }
            int[] hist = new int[256];
            for (int k = 0; k < d.length; k++) {
                hist[d[k] & 255]++;
            }
            int distinct = 0;
            int max = 0;
            int maxIdx = 0;
            for (int k = 0; k < 256; k++) {
                if (hist[k] > 0) {
                    distinct++;
                }
                if (hist[k] > max) {
                    max = hist[k];
                    maxIdx = k;
                }
            }
            System.out.println(c + ": len=" + d.length + " " + a.picWidth(c) + "x" + a.picHeight(c)
                    + " distinct=" + distinct + " dominant=" + maxIdx + " (" + max + ")");
        }
    }
}
