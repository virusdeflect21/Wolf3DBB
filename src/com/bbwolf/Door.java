package com.bbwolf;

public class Door {

    public static final int DR_CLOSED = 0;
    public static final int DR_OPEN = 1;
    public static final int DR_OPENING = 2;
    public static final int DR_CLOSING = 3;

    public static final int LOCK_NORMAL = 0;
    public static final int LOCK1 = 1;
    public static final int LOCK2 = 2;
    public static final int LOCK3 = 3;
    public static final int LOCK4 = 4;
    public static final int LOCK_ELEVATOR = 5;

    public int tilex;
    public int tiley;
    public boolean vertical;
    public int lock;
    public int action = DR_CLOSED;
    public int position;      // 0 = closed, 0xffff = fully open
    public int ticcount;

    public Door(int x, int y, boolean vert, int lockType) {
        tilex = x;
        tiley = y;
        vertical = vert;
        lock = lockType;
    }

    /** Called when the player presses "use" against this door. */
    public void use(Game g) {
        if (lock >= LOCK1 && lock <= LOCK4) {
            if ((g.keys & (1 << (lock - LOCK1))) == 0) {
                return;
            }
        }
        if (action == DR_CLOSED || action == DR_CLOSING) {
            action = DR_OPENING;
        } else if (action == DR_OPEN || action == DR_OPENING) {
            action = DR_CLOSING;
        }
    }

    public void update(Game g) {
        switch (action) {
            case DR_OPEN:
                ticcount += g.tics;
                if (ticcount >= 300) {
                    action = DR_CLOSING;
                }
                break;
            case DR_OPENING:
                position += g.tics << 10;
                if (position >= 0xffff) {
                    position = 0xffff;
                    ticcount = 0;
                    action = DR_OPEN;
                }
                break;
            case DR_CLOSING:
                if (g.actorBlocking(tilex, tiley) || (g.playerTileX() == tilex && g.playerTileY() == tiley)) {
                    action = DR_OPENING;
                    return;
                }
                position -= g.tics << 10;
                if (position <= 0) {
                    position = 0;
                    action = DR_CLOSED;
                }
                break;
        }
    }

    public boolean isSolid() {
        // Like the original (actorat cleared when opening starts):
        // passable as soon as the panel starts sliding, solid again
        // only when it has slid fully shut.
        return position <= 0;
    }
}
