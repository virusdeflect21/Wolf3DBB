package com.bbwolf.desktop;

import com.bbwolf.Assets;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Dumps every VGAGRAPH picture as a numbered PNG. */
public class DumpPics {

    public static void main(String[] args) throws Exception {
        Assets a = new Assets(new FileDataSource(new File(args[0])), "wl1");
        File out = new File(args.length > 1 ? args[1] : "out/pics");
        out.mkdirs();
        for (int i = 0; i < a.pictable.length; i++) {
            int chunk = i + 3;
            byte[] pic = a.picData(chunk);
            if (pic == null) {
                continue;
            }
            int w = a.picWidth(chunk);
            int h = a.picHeight(chunk);
            if (w <= 0 || h <= 0 || w * h > pic.length) {
                System.out.println("bad chunk " + chunk + " " + w + "x" + h);
                continue;
            }
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    img.setRGB(x, y, a.palette[pic[y * w + x] & 255]);
                }
            }
            ImageIO.write(img, "png", new File(out, "pic" + chunk + ".png"));
        }
        System.out.println("done");
    }
}
