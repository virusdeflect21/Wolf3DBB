package com.bbwolf.desktop;

import com.bbwolf.Assets;
import com.bbwolf.Door;
import com.bbwolf.Game;
import com.bbwolf.Input;

import java.io.File;

/**
 * Verifies: one Use press opens a door and it stays open; a single
 * fire tap costs exactly one round; holding fire auto-repeats.
 */
public class DoorFireTest {
    public static void main(String[] args) throws Exception {
        Assets a = new Assets(new FileDataSource(new File(args[0])), "wl1");
        boolean ok = true;

        // --- door test: spawn faces the door at (32,57) from (31,57)
        Game g = new Game(a);
        g.startNewGame(1, 0, 0);
        int dn = -1;
        for (int i = 0; i < g.doorCount; i++) {
            if (g.doors[i].tilex == 32 && g.doors[i].tiley == 57) {
                dn = i;
            }
        }
        System.out.println("door at (32,57) index=" + dn);
        if (dn < 0) {
            System.out.println("FAIL no door found");
            System.exit(1);
        }
        g.playerX = (31 << 16) + 0x8000;
        g.playerY = (57 << 16) + 0x8000;
        g.playerAngle = 0; // east, facing the door
        Input in = new Input();
        in.use = true;
        g.update(in, 1);
        in.use = false;
        System.out.println("after 1 use press: door action=" + g.doors[dn].action
                + " (OPENING=" + Door.DR_OPENING + ")");
        for (int i = 0; i < 120; i++) {
            g.update(in, 1);
        }
        System.out.println("after 120 tics: door action=" + g.doors[dn].action
                + " (OPEN=" + Door.DR_OPEN + ") solid=" + g.doors[dn].isSolid()
                + " playerTile=" + g.playerTileX() + "," + g.playerTileY());
        if (g.doors[dn].action != Door.DR_OPEN || g.doors[dn].isSolid()) {
            System.out.println("FAIL door did not open and stay open");
            ok = false;
        }

        // --- single-tap fire test
        Game g2 = new Game(a);
        g2.startNewGame(1, 0, 0);
        int ammo0 = g2.ammo;
        Input fin = new Input();
        fin.fire = true;
        g2.update(fin, 1);
        fin.fire = false;
        for (int i = 0; i < 200; i++) {
            g2.update(fin, 1);
        }
        System.out.println("single tap: ammo " + ammo0 + " -> " + g2.ammo
                + " attackCount=" + g2.attackCount + " weaponFrame=" + g2.weaponFrame);
        if (g2.ammo != ammo0 - 1 || g2.attackCount != 0) {
            System.out.println("FAIL single tap did not fire exactly once");
            ok = false;
        }

        // --- held fire drains ammo then falls back to knife
        Game g3 = new Game(a);
        g3.startNewGame(1, 0, 0);
        Input hin = new Input();
        hin.fire = true;
        for (int i = 0; i < 600; i++) {
            g3.update(hin, 1);
        }
        System.out.println("held fire 600 tics: ammo=" + g3.ammo + " weapon=" + g3.weapon);
        if (g3.ammo != 0) {
            System.out.println("FAIL held fire should drain ammo");
            ok = false;
        }

        System.out.println(ok ? "door/fire test ok" : "FAILURES above");
        if (!ok) {
            System.exit(1);
        }
    }
}
