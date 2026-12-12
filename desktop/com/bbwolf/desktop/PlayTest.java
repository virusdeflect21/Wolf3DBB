package com.bbwolf.desktop;

import com.bbwolf.Actor;
import com.bbwolf.Assets;
import com.bbwolf.Game;
import com.bbwolf.Input;
import com.bbwolf.Renderer;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Runs the game logic headlessly and dumps rendered frames for inspection. */
public class PlayTest {

    public static void main(String[] args) throws Exception {
        File dir = new File(args[0]);
        File out = new File(args.length > 1 ? args[1] : "out/play");
        out.mkdirs();

        Assets a = new Assets(new FileDataSource(dir), "wl1");
        Game g = new Game(a);
        g.startNewGame(1, 0, 0);
        Renderer r = new Renderer(a);
        Input in = new Input();

        System.out.println("spawn at " + (g.playerX >> 16) + "," + (g.playerY >> 16)
                + " angle " + g.playerAngle + " actors " + g.actorCount
                + " statics " + g.staticCount + " doors " + g.doorCount
                + " killTotal " + g.killTotal + " treasure " + g.treasureTotal);

        int[] checkpoints = {0, 30, 90, 180, 360, 720};
        int frame = 0;
        for (int cp = 0; cp < checkpoints.length; cp++) {
            while (frame < checkpoints[cp]) {
                in.forward = (frame / 90) % 2 == 0;
                in.turnRight = (frame % 120) > 60;
                in.fire = frame > 100 && (frame % 7) == 0;
                in.use = (frame % 45) == 0;
                g.update(in, 2);
                frame++;
            }
            r.renderGame(g);
            String name = "frame" + frame + ".png";
            writePng(r, new File(out, name));
            int nonzero = 0;
            int spriteish = 0;
            for (int i = 0; i < r.screen.length; i++) {
                if (r.screen[i] != 0) {
                    nonzero++;
                }
                if (i < Renderer.W * Renderer.VIEWH && r.screen[i] != 0) {
                    spriteish++;
                }
            }
            System.out.println(name + " player=" + (g.playerX >> 16) + "," + (g.playerY >> 16)
                    + " health=" + g.health + " ammo=" + g.ammo + " kills=" + g.killCount
                    + " state=" + g.state + " nonzero=" + nonzero + " view=" + spriteish);
        }

        // long stability run
        for (int i = 0; i < 2000; i++) {
            in.forward = (i % 50) < 25;
            in.turnLeft = (i % 80) < 20;
            in.turnRight = (i % 80) >= 40 && (i % 80) < 60;
            in.fire = (i % 3) == 0;
            in.use = (i % 90) == 0;
            g.update(in, 2);
            if (g.state == Game.STATE_DEAD) {
                g.restartLevel();
            }
            if (g.state == Game.STATE_LEVELDONE) {
                g.nextLevel();
            }
        }
        System.out.println("stability run ok: level=" + g.level + " health=" + g.health
                + " kills=" + g.killCount + " state=" + g.state);

        // combat check: clear the map, put a guard two tiles east, shoot it
        for (int i = 0; i < g.tilemap.length; i++) {
            g.tilemap[i] = 0;
            g.blockStatic[i] = false;
        }
        g.actorCount = 0;
        g.playerAngle = 0;
        g.ammo = 50;
        g.weapon = 2;
        Actor dummy = new Actor(Actor.GUARD, (g.playerX >> 16) + 2, g.playerY >> 16,
                Actor.ST_STAND, 25);
        dummy.health = 25;
        g.actors[g.actorCount++] = dummy;
        Input fireIn = new Input();
        fireIn.fire = true;
        int startKills = g.killCount;
        for (int i = 0; i < 40; i++) {
            g.update(fireIn, 2);
            fireIn.fire = (i % 2) == 0;
            if (i < 12) {
                System.out.println("  it" + i + " wf=" + g.weaponFrame + " ac=" + g.attackCount
                        + " af=" + g.attackFrame + " hp=" + dummy.health + " ammo=" + g.ammo);
            }
        }
        System.out.println("combat: guard health=" + dummy.health + " state=" + dummy.state
                + " kills+" + (g.killCount - startKills) + " playerHealth=" + g.health);

        // enemy damage check: fresh guard next to the player
        g.health = 100;
        g.actorCount = 0;
        Actor close = new Actor(Actor.SS, g.playerX >> 16, (g.playerY >> 16) + 1,
                Actor.ST_STAND, 100);
        close.active = true;
        g.actors[g.actorCount++] = close;
        Input idle = new Input();
        for (int i = 0; i < 200; i++) {
            g.update(idle, 2);
        }
        System.out.println("enemy attack: playerHealth=" + g.health);

        // isolated sprite draw check
        java.lang.reflect.Method draw = Renderer.class.getDeclaredMethod("drawShape",
                new Class[]{int.class, int.class, int.class, int.class, boolean.class});
        draw.setAccessible(true);
        int[] shapes = {com.bbwolf.Sprites.SPR_GRD_S_1, com.bbwolf.Sprites.SPR_STAT_0,
                com.bbwolf.Sprites.SPR_KNIFEREADY, com.bbwolf.Sprites.SPR_GRD_DEAD};
        for (int i = 0; i < shapes.length; i++) {
            r.clear(0);
            draw.invoke(r, new Object[]{new Integer(shapes[i]), new Integer(160),
                    new Integer(120), new Integer(0), Boolean.FALSE});
            int minX = 999, maxX = -1, minY = 999, maxY = -1, count = 0;
            for (int y = 0; y < Renderer.VIEWH; y++) {
                for (int x = 0; x < Renderer.W; x++) {
                    if (r.screen[y * Renderer.W + x] != 0) {
                        count++;
                        if (x < minX) minX = x;
                        if (x > maxX) maxX = x;
                        if (y < minY) minY = y;
                        if (y > maxY) maxY = y;
                    }
                }
            }
            System.out.println("sprite " + shapes[i] + " px=" + count + " bbox="
                    + minX + "," + minY + " - " + maxX + "," + maxY);
        }
    }

    static void writePng(Renderer r, File f) throws Exception {
        BufferedImage img = new BufferedImage(Renderer.W, Renderer.H, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < Renderer.H; y++) {
            for (int x = 0; x < Renderer.W; x++) {
                img.setRGB(x, y, r.rgb[y * Renderer.W + x]);
            }
        }
        ImageIO.write(img, "png", f);
    }
}
