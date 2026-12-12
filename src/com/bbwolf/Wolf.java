package com.bbwolf;

import javax.microedition.lcdui.Alert;
import javax.microedition.lcdui.Display;
import javax.microedition.midlet.MIDlet;

/** MIDlet entry point. */
public class Wolf extends MIDlet {

    private GameCanvas canvas;

    public Wolf() {
    }

    protected void startApp() {
        try {
            Log.mark("startApp");
            if (canvas == null) {
                canvas = new GameCanvas();
                canvas.setMidlet(this);
                canvas.start();
            }
            Display.getDisplay(this).setCurrent(canvas);
            Log.mark("display set");
        } catch (Throwable e) {
            Log.error(e);
            Alert alert = new Alert("Wolf3D failed to start");
            alert.setString(e.toString());
            alert.setTimeout(Alert.FOREVER);
            Display.getDisplay(this).setCurrent(alert);
        }
    }

    protected void pauseApp() {
    }

    protected void destroyApp(boolean unconditional) {
        if (canvas != null) {
            canvas.stop();
        }
    }

    public void quit() {
        destroyApp(true);
        notifyDestroyed();
    }
}
