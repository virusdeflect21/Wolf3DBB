package com.bbwolf.desktop;

import com.bbwolf.Assets;
import com.bbwolf.Game;
import com.bbwolf.Input;

import java.io.File;

/** Checks elevator exit: Use facing a tile-21 wall ends the level. */
public class ExitTest {
    public static void main(String[] args) throws Exception {
        Assets a = new Assets(new FileDataSource(new File(args[0])), "wl1");
        Game g = new Game(a);
        g.startNewGame(1, 0, 0);
        int ex = -1, ey = -1;
        for (int y = 0; y < g.tilemap.length / 64 && ex < 0; y++) {
            for (int x = 0; x < 64; x++) {
                if (g.tilemap[y * 64 + x] == 21) {
                    ex = x;
                    ey = y;
                    break;
                }
            }
        }
        System.out.println("elevator tile at " + ex + "," + ey);
        // stand west of it, facing east
        g.playerX = ((ex - 1) << 16) + 0x8000;
        g.playerY = (ey << 16) + 0x8000;
        g.playerAngle = 0;
        g.tilemap[ey * 64 + (ex - 1)] = 0;
        Input in = new Input();
        in.use = true;
        g.update(in, 1);
        System.out.println("after use east: state=" + g.state
                + " (LEVELDONE=" + Game.STATE_LEVELDONE + ") tile="
                + g.tilemap[ey * 64 + ex]);
        if (g.state != Game.STATE_LEVELDONE) {
            System.out.println("FAIL");
            System.exit(1);
        }
        System.out.println("exit test ok");
    }
}
