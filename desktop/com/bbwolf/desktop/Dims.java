package com.bbwolf.desktop;

import com.bbwolf.Assets;
import com.bbwolf.MapData;
import java.io.File;

public class Dims {
    public static void main(String[] args) throws Exception {
        Assets a = new Assets(new FileDataSource(new File(args[0])), "wl1");
        for (int i = 0; i < a.pictable.length; i++) {
            System.out.println((i + 3) + " " + a.pictable[i][0] + "x" + a.pictable[i][1]);
        }
    }
}
