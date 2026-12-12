package com.bbwolf.desktop;

import com.bbwolf.Assets;
import com.bbwolf.Menu;
import com.bbwolf.Renderer;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Exercises every menu screen and writes them to PNG. */
public class MenuTest {

    public static void main(String[] args) throws Exception {
        File dir = new File(args[0]);
        File out = new File(args.length > 1 ? args[1] : "out/menu");
        out.mkdirs();
        Assets a = new Assets(new FileDataSource(dir), "wl1");
        Renderer r = new Renderer(a);
        Menu m = new Menu(r, a);

        m.openTitle();
        shot(r, m, out, "title");
        m.key(Menu.KEY_FIRE);
        shot(r, m, out, "main");
        m.key(Menu.KEY_FIRE);          // NEW GAME -> difficulty
        shot(r, m, out, "difficulty");
        m.key(Menu.KEY_DOWN);
        shot(r, m, out, "difficulty2");
        m.key(Menu.KEY_BACK);
        m.key(Menu.KEY_DOWN);          // OPTIONS
        m.key(Menu.KEY_FIRE);
        shot(r, m, out, "options");
        m.key(Menu.KEY_BACK);
        m.key(Menu.KEY_DOWN);          // VIEW SCORES
        m.key(Menu.KEY_FIRE);
        shot(r, m, out, "scores");
        m.key(Menu.KEY_FIRE);
        m.key(Menu.KEY_DOWN);
        m.key(Menu.KEY_DOWN);          // READ THIS
        m.key(Menu.KEY_FIRE);
        shot(r, m, out, "help1");
        m.key(Menu.KEY_FIRE);
        shot(r, m, out, "help2");
        m.openMain(true);
        shot(r, m, out, "pause");
    }

    static void shot(Renderer r, Menu m, File out, String name) throws Exception {
        m.draw();
        BufferedImage img = new BufferedImage(Renderer.W, Renderer.H, BufferedImage.TYPE_INT_RGB);
        int nonzero = 0;
        for (int y = 0; y < Renderer.H; y++) {
            for (int x = 0; x < Renderer.W; x++) {
                int c = r.rgb[y * Renderer.W + x];
                img.setRGB(x, y, c);
                if ((c & 0xFFFFFF) != 0) {
                    nonzero++;
                }
            }
        }
        ImageIO.write(img, "png", new File(out, name + ".png"));
        System.out.println(name + ": nonzero=" + nonzero);
    }
}
