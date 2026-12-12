package com.bbwolf.desktop;

import com.bbwolf.Assets;
import com.bbwolf.Game;
import com.bbwolf.Renderer;

import java.io.File;

/** Times renderGame over many frames in a fixed gameplay pose. */
public class Bench {
    public static void main(String[] args) throws Exception {
        Assets a = new Assets(new FileDataSource(new File(args[0])), "wl1");
        Game g = new Game(a);
        g.startNewGame(1, 0, 0);
        Renderer r = new Renderer(a);
        // warm caches (pic conversions, texture pages)
        for (int i = 0; i < 20; i++) {
            r.renderGame(g);
        }
        int n = 300;
        long t0 = System.nanoTime();
        for (int i = 0; i < n; i++) {
            r.renderGame(g);
        }
        long t1 = System.nanoTime();
        System.out.println("renderGame avg ms/frame: " + ((t1 - t0) / 1000000.0 / n));

        // a busier pose: mid-corridor with enemies ahead
        g.playerX = (31 << 16) + 0x8000;
        g.playerY = (57 << 16) + 0x8000;
        g.playerAngle = 450;
        for (int i = 0; i < 20; i++) {
            r.renderGame(g);
        }
        t0 = System.nanoTime();
        for (int i = 0; i < n; i++) {
            r.renderGame(g);
        }
        t1 = System.nanoTime();
        System.out.println("pose2 avg ms/frame: " + ((t1 - t0) / 1000000.0 / n));
    }
}
