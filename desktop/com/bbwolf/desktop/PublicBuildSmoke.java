package com.bbwolf.desktop;
import com.bbwolf.*;
import java.io.File;
public final class PublicBuildSmoke {
    public static void main(String[] args) throws Exception {
        Assets data = new Assets(new FileDataSource(new File(args[0])), "wl1");
        Renderer r = new Renderer(data);
        for (int i=0;i<10;i++) {
            Game g = new Game(data);
            g.startNewGame(1,0,i);
            r.renderGame(g);
            int first=r.screen[0];
            boolean varied=false;
            for (int j=1;j<r.screen.length;j++) if(r.screen[j]!=first) { varied=true; break; }
            if(!varied) throw new AssertionError("blank map "+i);
        }
        try { Palette.decode(new byte[767]); throw new AssertionError("short palette accepted"); }
        catch(java.io.IOException expected) {}
        byte[] bad = new byte[768]; bad[767]=64;
        try { Palette.decode(bad); throw new AssertionError("out-of-range channel accepted"); }
        catch(java.io.IOException expected) {}
        System.out.println("PASS external WL1 files and palette: all 10 maps load and render, malformed palettes rejected");
    }
}
