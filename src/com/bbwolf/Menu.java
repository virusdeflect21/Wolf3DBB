package com.bbwolf;

/** Wolf3D style menus, drawn with the original VGAGRAPH art and font. */
public class Menu {

    public static final int KEY_UP = 1;
    public static final int KEY_DOWN = 2;
    public static final int KEY_LEFT = 3;
    public static final int KEY_RIGHT = 4;
    public static final int KEY_FIRE = 5;
    public static final int KEY_BACK = 6;

    public static final int ACT_NONE = 0;
    public static final int ACT_NEWGAME = 1;
    public static final int ACT_START = 2;
    public static final int ACT_RESUME = 3;
    public static final int ACT_QUIT = 4;
    public static final int ACT_SAVE = 5;
    public static final int ACT_LOAD = 6;
    public static final int ACT_HELP = 7;
    public static final int ACT_SCORES = 8;
    public static final int ACT_OPTIONS = 9;
    public static final int ACT_BACK = 10;

    // modes
    private static final int M_TITLE = 0;
    private static final int M_MAIN = 1;
    private static final int M_DIFFICULTY = 2;
    private static final int M_EPISODE = 3;
    private static final int M_OPTIONS = 4;
    private static final int M_HELP = 5;
    private static final int M_SCORES = 6;
    private static final int M_PAUSE = 7;
    private final Renderer r;
    private final Assets a;
    private final boolean fullVersion;

    public int mode = M_TITLE;
    public int cursor;
    public boolean inGame;
    public int helpPage;

    private static final int TEXTCOLOR = 0x17;
    private static final int HILITE = 0x0F;
    private static final int DEACTIVE = 0x2B;
    private static final int BKGD = 0x2D;
    private static final int BORD = 0x29;
    private static final int BORD2 = 0x23;

    private static final String[] MAIN_ITEMS = {
        "NEW GAME", "OPTIONS", "VIEW SCORES", "LOAD GAME",
        "SAVE GAME", "READ THIS!", "QUIT"
    };
    private static final String[] PAUSE_ITEMS = {
        "RESUME", "NEW GAME", "OPTIONS", "SAVE GAME",
        "LOAD GAME", "READ THIS!", "QUIT"
    };
    private static final String[] OPTIONS_ITEMS = {
        "SOUND  ON", "MUSIC  OFF", "BACK"
    };
    private static final String[] DIFF_ITEMS = {
        "CAN I PLAY, DADDY?", "DON'T HURT ME.", "BRING 'EM ON!", "I AM DEATH INCARNATE!"
    };
    private static final String[] EPISODE_ITEMS = {
        "EPISODE 1 - ESCAPE", "EPISODE 2 - OPERATION", "EPISODE 3 - DIE, FUHRER",
        "EPISODE 4 - A DARK SECRET", "EPISODE 5 - TRAIL OF THE MADMAN",
        "EPISODE 6 - CONFRONTATION"
    };

    public Menu(Renderer r, Assets a) {
        this.r = r;
        this.a = a;
        this.fullVersion = a.full;
    }

    private String[] items() {
        switch (mode) {
            case M_MAIN:
                return MAIN_ITEMS;
            case M_PAUSE:
                return PAUSE_ITEMS;
            case M_OPTIONS:
                return OPTIONS_ITEMS;
            case M_DIFFICULTY:
                return DIFF_ITEMS;
            case M_EPISODE:
                return EPISODE_ITEMS;
            default:
                return MAIN_ITEMS;
        }
    }

    private static final String[][] HELP_PAGES = {
        {"MOVEMENT", "", "TRACKPAD  MOVE + TURN + FIRE", "W S  FORWARD / BACK",
         "A D  TURN LEFT / RIGHT", "Q E  STRAFE", "R  RUN (HOLD)",
         "SPACE  OPEN DOOR / USE", "ENTER  FIRE"},
        {"WEAPONS", "", "F  NEXT WEAPON", "V  PREVIOUS WEAPON",
         "VOLUME + / -  SWITCH WEAPON", "1-4  DIRECT (NEEDS ALT)",
         "ENTER  FIRE"},
        {"TIPS", "", "SHOOT GUARDS BEFORE THEY SEE YOU", "FIND GOLD AND SILVER KEYS",
         "PUSH SECRET WALLS FOR BONUS", "PRESS M FOR THE MENU"}
    };

    public void openTitle() {
        mode = M_TITLE;
        cursor = 0;
    }

    public void openMain(boolean inGame) {
        this.inGame = inGame;
        mode = inGame ? M_PAUSE : M_MAIN;
        cursor = 0;
    }

    /** Handles a key press; returns one of the ACT_* values. */
    public int key(int code) {
        String[] list = items();
        if (mode == M_TITLE) {
            mode = M_MAIN;
            cursor = 0;
            return ACT_NONE;
        }
        if (mode == M_HELP) {
            helpPage++;
            if (helpPage >= HELP_PAGES.length) {
                helpPage = 0;
                mode = inGame ? M_PAUSE : M_MAIN;
            }
            return ACT_NONE;
        }
        if (mode == M_SCORES) {
            mode = inGame ? M_PAUSE : M_MAIN;
            return ACT_NONE;
        }

        if (code == KEY_UP) {
            cursor = (cursor + list.length - 1) % list.length;
            return ACT_NONE;
        }
        if (code == KEY_DOWN) {
            cursor = (cursor + 1) % list.length;
            return ACT_NONE;
        }
        if (code == KEY_LEFT || code == KEY_RIGHT) {
            if (mode == M_OPTIONS && cursor < 2) {
                return ACT_NONE;
            }
            return ACT_NONE;
        }
        if (code == KEY_BACK) {
            if (mode == M_MAIN || mode == M_PAUSE) {
                return inGame ? ACT_RESUME : ACT_QUIT;
            }
            if (mode == M_EPISODE) {
                mode = M_DIFFICULTY;
                cursor = cursorDifficulty;
                return ACT_NONE;
            }
            if (mode == M_DIFFICULTY || mode == M_OPTIONS) {
                mode = inGame ? M_PAUSE : M_MAIN;
                cursor = 0;
            }
            return ACT_NONE;
        }
        if (code != KEY_FIRE) {
            return ACT_NONE;
        }

        switch (mode) {
            case M_PAUSE:
                switch (cursor) {
                    case 0:
                        return ACT_RESUME;
                    case 1:
                        mode = M_DIFFICULTY;
                        cursor = 1;
                        return ACT_NONE;
                    case 2:
                        mode = M_OPTIONS;
                        cursor = 0;
                        return ACT_NONE;
                    case 3:
                        return ACT_SAVE;
                    case 4:
                        return ACT_LOAD;
                    case 5:
                        mode = M_HELP;
                        helpPage = 0;
                        return ACT_NONE;
                    default:
                        return ACT_QUIT;
                }
            case M_MAIN:
                switch (cursor) {
                    case 0:
                        mode = M_DIFFICULTY;
                        cursor = 1;
                        return ACT_NONE;
                    case 1:
                        mode = M_OPTIONS;
                        cursor = 0;
                        return ACT_NONE;
                    case 2:
                        mode = M_SCORES;
                        return ACT_NONE;
                    case 3:
                        return ACT_LOAD;
                    case 4:
                        return ACT_SAVE;
                    case 5:
                        mode = M_HELP;
                        helpPage = 0;
                        return ACT_NONE;
                    default:
                        return ACT_QUIT;
                }
            case M_DIFFICULTY:
                cursorDifficulty = cursor;
                if (fullVersion) {
                    mode = M_EPISODE;
                    cursor = 0;
                    return ACT_NONE;
                }
                return ACT_START;
            case M_EPISODE:
                return ACT_START;
            case M_OPTIONS:
                if (cursor == 2) {
                    mode = inGame ? M_PAUSE : M_MAIN;
                    cursor = 0;
                }
                return ACT_NONE;
        }
        return ACT_NONE;
    }

    public int difficulty() {
        return mode == M_EPISODE ? cursorDifficulty : cursor;
    }

    private int cursorDifficulty = 1;

    public int episode() {
        return mode == M_EPISODE ? cursor : 0;
    }

    // =========================================================================
    // drawing
    // =========================================================================

    public void draw() {
        switch (mode) {
            case M_TITLE:
                r.clear(0);
                r.drawPic(Gfx.TITLE, 0, 20);
                r.drawText(a.font1, 64, 225, "PRESS ANY KEY", 0x0F);
                break;
            case M_HELP:
                r.clear(0);
                String[] page = HELP_PAGES[helpPage % HELP_PAGES.length];
                for (int i = 0; i < page.length; i++) {
                    r.drawText(a.font1, 24, 30 + i * 16, page[i], i == 0 ? 0x0F : 0x13);
                }
                r.drawText(a.font2, 24, 210, "PRESS ANY KEY FOR NEXT PAGE", 0x0F);
                break;
            case M_SCORES:
                drawScores();
                break;
            case M_DIFFICULTY:
                drawBackdrop();
                drawWindow(60, 60, 200, 4 * 18 + 16);
                for (int i = 0; i < DIFF_ITEMS.length; i++) {
                    drawItem(72, 70 + i * 18, DIFF_ITEMS[i], i == cursor);
                }
                break;
            case M_EPISODE:
                drawBackdrop();
                drawWindow(24, 60, 272, 6 * 18 + 16);
                for (int i = 0; i < EPISODE_ITEMS.length; i++) {
                    drawItem(36, 70 + i * 18, EPISODE_ITEMS[i], i == cursor);
                }
                break;
            case M_OPTIONS:
                drawBackdrop();
                drawWindow(60, 60, 200, 3 * 18 + 16);
                for (int i = 0; i < OPTIONS_ITEMS.length; i++) {
                    drawItem(72, 70 + i * 18, OPTIONS_ITEMS[i], i == cursor);
                }
                break;
            default:
                drawBackdrop();
                String[] list = items();
                drawWindow(56, 56, 208, list.length * 13 + 14);
                for (int i = 0; i < list.length; i++) {
                    drawItem(70, 63 + i * 13, list[i], i == cursor);
                }
                break;
        }
        r.toRgb();
    }

    private void drawBackdrop() {
        r.clear(0);
        r.drawPic(Gfx.TITLE, 0, 20);
    }

    private void drawWindow(int x, int y, int w, int h) {
        r.bar(x, y, w, h, BKGD);
        r.bar(x - 2, y - 2, w + 4, 2, BORD);
        r.bar(x - 2, y + h, w + 4, 2, BORD);
        r.bar(x - 2, y, 2, h, BORD);
        r.bar(x + w, y, 2, h, BORD);
        r.bar(x, y, w, 1, BORD2);
        r.bar(x, y + h - 1, w, 1, BORD2);
    }

    private void drawItem(int x, int y, String text, boolean selected) {
        r.drawText(a.font1, x, y, text, selected ? HILITE : TEXTCOLOR);
        if (selected) {
            r.bar(x - 8, y + 4, 4, 4, HILITE);
        }
    }

    private void drawScores() {
        r.clear(0);
        int w = a.picWidth(Gfx.HIGHSCORES);
        int h = a.picHeight(Gfx.HIGHSCORES);
        r.drawPic(Gfx.HIGHSCORES, (Renderer.W - w) / 2, 20 + (200 - h) / 2);
        r.drawText(a.font1, 40, 30, "SCORE   KILLS  LEVEL", 0x0F);
        int[] scores = {10000, 8000, 6000, 4000, 2000};
        for (int i = 0; i < 5; i++) {
            int y = 50 + i * 16;
            r.drawText(a.font1, 40, y, Integer.toString(scores[i]), 0x13);
            r.drawText(a.font1, 160, y, Integer.toString(5 - i), 0x13);
            r.drawText(a.font1, 230, y, Integer.toString(i + 1), 0x13);
        }
        r.drawText(a.font2, 40, 160, "NO SCORES YET - PRESS ANY KEY", 0x0F);
    }
}
