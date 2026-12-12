package com.bbwolf.desktop;

import com.bbwolf.Assets;
import com.bbwolf.Door;
import com.bbwolf.Game;
import com.bbwolf.Input;
import com.bbwolf.Renderer;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Renders the spawn door closed / half-open / open and reports the
 *  screen-centre pixel at each stage (must change once it opens). */
public class DoorRenderTest {
    public static void main(String[] args) throws Exception {
        Assets a = new Assets(new FileDataSource(new File(args[0])), "wl1");
        File out = new File(args.length > 1 ? args[1] : "out/door");
        out.mkdirs();
        Game g = new Game(a);
        g.startNewGame(1, 0, 0);
        Renderer r = new Renderer(a);
        g.playerX = (31 << 16) + 0x8000;
        g.playerY = (57 << 16) + 0x8000;
        g.playerAngle = 0;
        int dn = -1;
        for (int i = 0; i < g.doorCount; i++) {
            if (g.doors[i].tilex == 32 && g.doors[i].tiley == 57) {
                dn = i;
            }
        }
        Door d = g.doors[dn];
        shoot(r, g, out, "door0_closed", d);

        Input in = new Input();
        in.use = true;
        g.update(in, 1);
        in.use = false;
        for (int i = 0; i < 16; i++) {
            g.update(in, 1);
        }
        shoot(r, g, out, "door1_quarter", d);

        for (int i = 0; i < 40; i++) {
            g.update(in, 1);
        }
        shoot(r, g, out, "door2_open", d);
        System.out.println("final action=" + d.action + " position=" + d.position
                + " solid=" + d.isSolid());
    }

    static void shoot(Renderer r, Game g, File out, String name, Door d) throws Exception {
        r.renderGame(g);
        int centerIdx = r.screen[100 * Renderer.W + 160] & 255;
        int leftIdx = r.screen[100 * Renderer.W + 110] & 255;
        int rightIdx = r.screen[100 * Renderer.W + 210] & 255;
        System.out.println(name + ": action=" + d.action + " pos=" + d.position
                + " centerIdx=" + centerIdx + " leftIdx=" + leftIdx
                + " rightIdx=" + rightIdx);
        BufferedImage img = new BufferedImage(Renderer.W, Renderer.H,
                BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < Renderer.H; y++) {
            for (int x = 0; x < Renderer.W; x++) {
                img.setRGB(x, y, r.rgb[y * Renderer.W + x]);
            }
        }
        ImageIO.write(img, "png", new File(out, name + ".png"));
    }
}
