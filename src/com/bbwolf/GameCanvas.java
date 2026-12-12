package com.bbwolf;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Graphics;
import javax.microedition.rms.RecordStore;

/**
 * MIDP canvas: owns the game loop, key handling and the menus.
 * Runs fullscreen at 320x240 (BlackBerry Curve 9300).
 */
public class GameCanvas extends Canvas implements Runnable {

    public static final int KEY_UP = 1;
    public static final int KEY_DOWN = 2;
    public static final int KEY_LEFT = 3;
    public static final int KEY_RIGHT = 4;
    public static final int KEY_FIRE = 5;
    public static final int KEY_BACK = 6;
    public static final int KEY_USE = 7;

    private static final String RMS_NAME = "wolf3d";

    private final Assets assets;
    private final Renderer renderer;
    private final Menu menu;

    private Game game;
    private final Input input = new Input();

    private boolean running;
    private Thread thread;

    private boolean menuActive = true;
    private boolean inGame;

    private boolean kUp, kDown, kLeft, kRight, kFire, kUse, kRun;
    private boolean kStrafeLeft, kStrafeRight;
    private int pendingWeapon = -1;
    private int pendingCycle;
    private int levelStartDelay;

    private final int[] highscores = {10000, 8000, 6000, 4000, 2000};

    public GameCanvas() throws Exception {
        setFullScreenMode(true);
        Log.mark("GameCanvas: loading data");
        assets = DeviceDataSource.load();
        Log.mark("data loaded: " + assets.ext);
        renderer = new Renderer(assets);
        menu = new Menu(renderer, assets);
        menu.openTitle();
        Log.mark("GameCanvas ready " + getWidth() + "x" + getHeight());
    }

    public void start() {
        if (thread == null) {
            running = true;
            thread = new Thread(this);
            thread.start();
        }
    }

    public void stop() {
        running = false;
    }

    // =========================================================================
    // loop
    // =========================================================================

    public void run() {
        long last = System.currentTimeMillis();
        long acc = 0;
        while (running) {
            long now = System.currentTimeMillis();
            long delta = now - last;
            last = now;
            if (delta > 250) {
                delta = 250;
            }
            acc += delta;
            int tics = (int) (acc * 70 / 1000);
            if (tics > 5) {
                tics = 5;
            }
            acc -= (long) tics * 1000 / 70;
            if (tics > 0) {
                try {
                    update(tics);
                } catch (Throwable t) {
                    Log.error("update", t);
                }
            }
            repaint();
            // Pace the loop to the paint thread: on the single-core
            // phone, sleeping here instead of polling frees the CPU
            // for rendering (the unresponsive feel was largely the
            // two threads fighting, plus queued repaint requests).
            try {
                serviceRepaints();
            } catch (Throwable t) {
                // fall back to timed sleep below
            }
            try {
                Thread.sleep(2);
            } catch (InterruptedException e) {
                // ignore
            }
        }
    }

    private void update(int tics) {
        if (menuActive || game == null) {
            return;
        }
        if (levelStartDelay > 0) {
            levelStartDelay -= tics;
            return;
        }
        if (game.state == Game.STATE_PLAYING) {
            input.forward = kUp;
            input.back = kDown;
            input.turnLeft = kLeft;
            input.turnRight = kRight;
            input.strafeLeft = kStrafeLeft;
            input.strafeRight = kStrafeRight;
            input.fire = kFire;
            input.use = kUse;
            kUse = false; // one-shot: a held Space must toggle a door once
            input.run = kRun;
            input.switchWeapon = pendingWeapon;
            pendingWeapon = -1;
            if (pendingCycle != 0) {
                game.cycleWeapon(pendingCycle);
                pendingCycle = 0;
            }
            // trackpad pulses: apply as discrete steps so a
            // press+release pair per scroll detent still turns/moves
            if (pendingTurnStep != 0) {
                game.turnStep(pendingTurnStep);
                pendingTurnStep = 0;
            }
            if (pendingMoveStep != 0) {
                game.stepMove(pendingMoveStep > 0 ? 1 : -1, kRun ? 10000 : 5000);
                pendingMoveStep = 0;
            }
            game.update(input, tics);
        } else if (game.state == Game.STATE_DEAD) {
            game.update(input, tics);
        }
    }

    // =========================================================================
    // painting
    // =========================================================================

    protected void paint(Graphics g) {
        try {
            paintInternal(g);
        } catch (Throwable t) {
            Log.error("paint", t);
            drawError(g);
        }
    }

    private void drawError(Graphics g) {
        g.setColor(0, 0, 0);
        g.fillRect(0, 0, getWidth(), getHeight());
        g.setColor(255, 255, 255);
        String err = Log.lastError();
        if (err == null) {
            err = "unknown error";
        }
        int y = 8;
        while (err.length() > 0 && y < getHeight()) {
            int nl = err.indexOf('\n');
            String line = nl < 0 ? err : err.substring(0, nl);
            err = nl < 0 ? "" : err.substring(nl + 1);
            while (line.length() > 40) {
                g.drawString(line.substring(0, 40), 2, y, Graphics.TOP | Graphics.LEFT);
                line = line.substring(40);
                y += 12;
            }
            g.drawString(line, 2, y, Graphics.TOP | Graphics.LEFT);
            y += 12;
        }
    }

    private boolean paintedOnce;

    private void paintInternal(Graphics g) {
        if (!paintedOnce) {
            paintedOnce = true;
            Log.mark("first paint, menuActive=" + menuActive + ", size=" + getWidth() + "x" + getHeight());
        }
        int sw = getWidth();
        int sh = getHeight();
        if (sw != Renderer.W || sh != Renderer.H) {
            // letterbox area outside the game frame needs clearing;
            // on the Curve the canvas is exactly 320x240 and drawRGB
            // below covers everything, so skip the full-screen fill
            g.setColor(0, 0, 0);
            g.fillRect(0, 0, sw, sh);
        }

        if (menuActive) {
            menu.draw();
        } else {
            renderer.renderGame(game);
            if (levelStartDelay > 0) {
                renderer.drawPic(Gfx.GETPSYCHED, (Renderer.W - assets.picWidth(Gfx.GETPSYCHED)) / 2,
                        (Renderer.H - assets.picHeight(Gfx.GETPSYCHED)) / 2);
                renderer.toRgb();
            } else if (game.state == Game.STATE_LEVELDONE) {
                drawIntermission();
            } else if (game.state == Game.STATE_DEAD) {
                drawDeath();
            } else if (game.state == Game.STATE_GAMEOVER) {
                drawGameOver();
            } else if (game.state == Game.STATE_VICTORY) {
                drawVictory();
            }
        }

        int ox = (sw - Renderer.W) / 2;
        int oy = (sh - Renderer.H) / 2;
        g.setClip(ox, oy, Renderer.W, Renderer.H);
        g.drawRGB(renderer.rgb, 0, Renderer.W, ox, oy, Renderer.W, Renderer.H, false);
        // temporary on-screen key diagnostic (System.out never reaches
        // the BBOS event log): shows the last key code/action for a
        // few seconds after each press/release
        if (lastKeyText.length() > 0
                && System.currentTimeMillis() - lastKeyTime < 4000) {
            g.setColor(255, 255, 0);
            g.drawString(lastKeyText, ox + 2, oy + 2, Graphics.TOP | Graphics.LEFT);
        }
    }

    private void drawIntermission() {
        renderer.clear(0);
        Font f = assets.font1;
        renderer.drawText(f, 40, 40, "FLOOR " + (game.level + 1) + " COMPLETED", 0x0F);
        renderer.drawText(f, 40, 70, "KILLS    " + game.killCount + "/" + game.killTotal
                + "  " + game.percent(game.killCount, game.killTotal) + "%", 0x13);
        renderer.drawText(f, 40, 90, "TREASURE " + game.treasureCount + "/" + game.treasureTotal
                + "  " + game.percent(game.treasureCount, game.treasureTotal) + "%", 0x13);
        renderer.drawText(f, 40, 110, "SECRET   " + game.secretCount + "/" + game.secretTotal
                + "  " + game.percent(game.secretCount, game.secretTotal) + "%", 0x13);
        renderer.drawText(f, 40, 130, "TIME     " + timeString(), 0x13);
        renderer.drawText(f, 40, 160, "BONUS    " + bonusScore(), 0x13);
        renderer.drawText(assets.font2, 40, 190, "PRESS ENTER TO CONTINUE", 0x0F);
        renderer.toRgb();
    }

    private void drawDeath() {
        renderer.clear(0);
        renderer.drawPic(Gfx.FACE8A, 148, 60);
        renderer.drawText(assets.font1, 80, 120, "YOU DIED", 0x17);
        renderer.drawText(assets.font2, 60, 160, "PRESS ENTER TO TRY AGAIN", 0x0F);
        renderer.toRgb();
    }

    private void drawGameOver() {
        renderer.clear(0);
        renderer.drawText(assets.font1, 90, 100, "GAME OVER", 0x17);
        renderer.drawText(assets.font2, 60, 140, "PRESS ENTER FOR THE MENU", 0x0F);
        renderer.toRgb();
    }

    private void drawVictory() {
        renderer.clear(0);
        renderer.drawPic(Gfx.CREDITS, 0, 20);
        renderer.drawText(assets.font1, 100, 232, "CONGRATULATIONS!", 0x0F);
        renderer.toRgb();
    }

    private String timeString() {
        int sec = game.timeCount * 10 / 700;
        int m = sec / 60;
        int s = sec % 60;
        return (m < 10 ? "0" : "") + m + ":" + (s < 10 ? "0" : "") + s;
    }

    private int bonusScore() {
        return game.percent(game.killCount, game.killTotal) * 100;
    }

    // =========================================================================
    // input
    // =========================================================================

    private int keyLogCount;
    private int fireKeyCode;
    private boolean useHeld;
    private int pendingTurnStep;
    private int pendingMoveStep;
    private String lastKeyText = "";
    private long lastKeyTime;

    /**
     * getGameAction() that cannot kill the key handler: BlackBerry
     * throws IllegalArgumentException for some of its own key codes
     * (trackpad/trackball/volume), and trackpad navigation arrives
     * with the game-action value itself as the key code. Either way
     * the mapping must never abort keyPressed/keyReleased halfway -
     * that is how fire got stuck on and trackpad turning died.
     */
    private int safeGameAction(int keyCode) {
        // Trackpad/trackwheel navigation arrives with the action
        // value itself as the key code (RIM Canvas doc) - trust small
        // codes 1..12 as actions first; they can never be char keys.
        if (keyCode == Canvas.UP || keyCode == Canvas.DOWN
                || keyCode == Canvas.LEFT || keyCode == Canvas.RIGHT
                || keyCode == Canvas.FIRE) {
            return keyCode;
        }
        try {
            int a = getGameAction(keyCode);
            if (a != 0) {
                return a;
            }
        } catch (Throwable t) {
            // device rejected the code - ignore it below
        }
        if (keyCode == -8) {
            // BlackBerry trackball/trackpad click
            return Canvas.FIRE;
        }
        return 0;
    }

    protected void keyPressed(int keyCode) {
        int action = safeGameAction(keyCode);
        lastKeyText = "k" + keyCode + " a" + action + " c" + charKey(keyCode);
        lastKeyTime = System.currentTimeMillis();
        if (keyLogCount < 300) {
            keyLogCount++;
            Log.mark("key code=" + keyCode + " act=" + action
                    + " char=" + charKey(keyCode));
        }

        if (menuActive) {
            int k = menuKey(keyCode, action);
            if (k != 0) {
                handleMenuKey(k);
            }
            return;
        }
        if (game == null) {
            menuActive = true;
            return;
        }
        if (game.state != Game.STATE_PLAYING) {
            int k = menuKey(keyCode, action);
            if (k == Menu.KEY_FIRE || k == Menu.KEY_UP || k == Menu.KEY_DOWN) {
                if (game.state == Game.STATE_LEVELDONE) {
                    game.nextLevel();
                    levelStartDelay = 120;
                } else if (game.state == Game.STATE_DEAD) {
                    game.restartLevel();
                    levelStartDelay = 60;
                    if (game.state == Game.STATE_GAMEOVER) {
                        menu.openMain(false);
                        menuActive = true;
                    }
                } else {
                    menu.openMain(false);
                    menuActive = true;
                }
            }
            return;
        }

        // Character keys first. BlackBerry maps several QWERTY letters
        // onto game actions (its one-hand layouts map both 'a' and 'd'
        // to LEFT, for example), so asking getGameAction() first makes
        // A and D turn the same way. Only keys with no character of
        // their own (trackpad, trackball click) fall through to game
        // actions below.
        int c = charKey(keyCode);
        switch (c) {
            case 'W': kUp = true; return;
            case 'S': kDown = true; return;
            case 'A': kLeft = true; return;
            case 'D': kRight = true; return;
            case 'Q': kStrafeLeft = true; return;
            case 'E': kStrafeRight = true; return;
            case 'R': kRun = true; return;
            case ' ':
                if (!useHeld) {
                    kUse = true;
                    useHeld = true;
                }
                return;
            case 'F': pendingCycle = 1; return; // next weapon (no Alt needed)
            case 'V': pendingCycle = -1; return; // previous weapon
            case 'M':
                openPauseMenu();
                return;
            case '1':
            case '2':
            case '3':
            case '4':
                pendingWeapon = c - '1';
                return;
            default:
                break;
        }
        // weapon cycling on keys that need no Alt modifier:
        // Tab = next, BlackBerry volume up/down (-150/-151) = next/prev
        if (keyCode == 9 || keyCode == -150) {
            pendingCycle = 1;
            return;
        }
        if (keyCode == -151) {
            pendingCycle = -1;
            return;
        }
        if (keyCode == 27 || keyCode == -7) {
            // escape / BlackBerry Escape key. NOTE: keyCode 8 is NOT
            // backspace here - on BlackBerry it is Canvas.FIRE
            // (trackpad click), handled as fire below.
            openPauseMenu();
            return;
        }
        if (keyCode == 10 || keyCode == 13 || keyCode == -8) {
            // Enter, or BlackBerry trackpad/trackball click = fire
            kFire = true;
            fireKeyCode = keyCode;
            return;
        }

        if (action == Canvas.UP) {
            kUp = true;
            pendingMoveStep++;
        } else if (action == Canvas.DOWN) {
            kDown = true;
            pendingMoveStep--;
        } else if (action == Canvas.LEFT) {
            kLeft = true;
            pendingTurnStep += 90;
        } else if (action == Canvas.RIGHT) {
            kRight = true;
            pendingTurnStep -= 90;
        } else if (action == Canvas.FIRE) {
            kFire = true;
            fireKeyCode = keyCode;
        }
    }

    /** Uppercase letter/digit/space for a character key code, else 0. */
    private static int charKey(int keyCode) {
        if (keyCode <= 0) {
            return 0;
        }
        char c = Character.toUpperCase((char) keyCode);
        if ((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == ' ') {
            return c;
        }
        return 0;
    }

    protected void keyRepeated(int keyCode) {
        // Held keys are already latched by the initial keyPressed, so
        // in game repeats must be ignored: re-running keyPressed on
        // every repeat re-triggered one-shot actions (doors toggled
        // open/closed while Space was held, weapon cycling spun).
        // In menus, repeats drive cursor movement - keep those.
        if (menuActive) {
            keyPressed(keyCode);
        }
    }

    protected void keyReleased(int keyCode) {
        lastKeyText = "r" + keyCode + " a" + safeGameAction(keyCode);
        lastKeyTime = System.currentTimeMillis();
        // fire release first, by the exact code that started it (and
        // by BlackBerry trackpad click): a mismatched/throwing lookup
        // here is what left the gun firing forever after one tap
        if (keyCode == fireKeyCode || keyCode == -8
                || keyCode == 10 || keyCode == 13) {
            kFire = false;
            fireKeyCode = 0;
            return;
        }
        // character keys first, mirroring keyPressed (see note there)
        switch (charKey(keyCode)) {
            case 'W': kUp = false; return;
            case 'S': kDown = false; return;
            case 'A': kLeft = false; return;
            case 'D': kRight = false; return;
            case 'Q': kStrafeLeft = false; return;
            case 'E': kStrafeRight = false; return;
            case 'R': kRun = false; return;
            case ' ': kUse = false; useHeld = false; return;
            default:
                break;
        }
        int action = safeGameAction(keyCode);
        if (action == Canvas.UP) {
            kUp = false;
        } else if (action == Canvas.DOWN) {
            kDown = false;
        } else if (action == Canvas.LEFT) {
            kLeft = false;
        } else if (action == Canvas.RIGHT) {
            kRight = false;
        } else if (action == Canvas.FIRE) {
            kFire = false;
        }
    }

    private int menuKey(int keyCode, int action) {
        // character keys first (BlackBerry game-action mapping would
        // turn both 'a' and 'd' into LEFT - see keyPressed)
        switch (charKey(keyCode)) {
            case 'W':
            case '2':
                return KEY_UP;
            case 'S':
            case '8':
                return KEY_DOWN;
            case 'A':
            case '4':
                return KEY_LEFT;
            case 'D':
            case '6':
                return KEY_RIGHT;
            case 'E':
            case '5':
            case ' ':
                return KEY_FIRE;
            case 'M':
                return KEY_BACK;
            default:
                break;
        }
        if (keyCode == 10 || keyCode == 13 || keyCode == -8 || keyCode == 8) {
            // Enter, trackpad/trackball click (-8), or FIRE action
            // value (8) delivered as a raw key code
            return KEY_FIRE;
        }
        if (keyCode == 27 || keyCode == -7) {
            return KEY_BACK;
        }
        // trackpad / trackball and other non-character keys
        if (action == Canvas.UP) {
            return KEY_UP;
        }
        if (action == Canvas.DOWN) {
            return KEY_DOWN;
        }
        if (action == Canvas.LEFT) {
            return KEY_LEFT;
        }
        if (action == Canvas.RIGHT) {
            return KEY_RIGHT;
        }
        if (action == Canvas.FIRE) {
            return KEY_FIRE;
        }
        return 0;
    }

    private void handleMenuKey(int key) {
        int act = menu.key(key);
        switch (act) {
            case Menu.ACT_START:
                startGame(menu.difficulty(), menu.episode());
                break;
            case Menu.ACT_RESUME:
                menuActive = false;
                break;
            case Menu.ACT_QUIT:
                quit();
                break;
            case Menu.ACT_SAVE:
                saveGame();
                menuActive = false;
                break;
            case Menu.ACT_LOAD:
                loadGame();
                menuActive = false;
                break;
            default:
                break;
        }
    }

    private void openPauseMenu() {
        kFire = false;
        kUse = false;
        fireKeyCode = 0;
        menu.openMain(true);
        menuActive = true;
    }

    private void startGame(int difficulty, int episode) {
        game = new Game(assets);
        game.startNewGame(difficulty, episode, 0);
        inGame = true;
        menuActive = false;
        levelStartDelay = 120;
        kUp = kDown = kLeft = kRight = kFire = kUse = kRun = false;
        kStrafeLeft = kStrafeRight = false;
        pendingCycle = 0;
        pendingWeapon = -1;
    }

    private void quit() {
        try {
            midlet.quit();
        } catch (Throwable t) {
            // ignore
        }
    }

    private Wolf midlet;

    public void setMidlet(Wolf m) {
        midlet = m;
    }

    // =========================================================================
    // save / load (RMS quick save)
    // =========================================================================

    private void saveGame() {
        if (game == null) {
            return;
        }
        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(RMS_NAME, true);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            DataOutputStream dos = new DataOutputStream(bos);
            dos.writeInt(1);
            dos.writeInt(game.episode);
            dos.writeInt(game.level);
            dos.writeInt(game.difficulty);
            dos.writeInt(game.health);
            dos.writeInt(game.ammo);
            dos.writeInt(game.score);
            dos.writeInt(game.lives);
            dos.writeInt(game.keys);
            dos.writeInt(game.weapon);
            dos.writeInt(game.bestWeapon);
            dos.writeInt(game.playerX);
            dos.writeInt(game.playerY);
            dos.writeInt(game.playerAngle);
            dos.flush();
            byte[] data = bos.toByteArray();
            if (rs.getNumRecords() > 0) {
                rs.setRecord(1, data, 0, data.length);
            } else {
                rs.addRecord(data, 0, data.length);
            }
        } catch (Exception e) {
            // storage unavailable
        } finally {
            closeQuietly(rs);
        }
    }

    private void loadGame() {
        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(RMS_NAME, false);
            if (rs.getNumRecords() == 0) {
                return;
            }
            byte[] data = rs.getRecord(1);
            DataInputStream dis = new DataInputStream(new ByteArrayInputStream(data));
            dis.readInt();
            int episode = dis.readInt();
            int level = dis.readInt();
            int diff = dis.readInt();
            game = new Game(assets);
            game.difficulty = diff;
            game.episode = episode;
            game.level = level;
            game.loadLevel();
            game.health = dis.readInt();
            game.ammo = dis.readInt();
            game.score = dis.readInt();
            game.lives = dis.readInt();
            game.keys = dis.readInt();
            game.weapon = dis.readInt();
            game.bestWeapon = dis.readInt();
            game.playerX = dis.readInt();
            game.playerY = dis.readInt();
            game.playerAngle = dis.readInt();
            inGame = true;
            levelStartDelay = 60;
        } catch (Exception e) {
            // corrupt or missing save
        } finally {
            closeQuietly(rs);
        }
    }

    private void closeQuietly(RecordStore rs) {
        if (rs != null) {
            try {
                rs.closeRecordStore();
            } catch (Exception e) {
                // ignore
            }
        }
    }
}
