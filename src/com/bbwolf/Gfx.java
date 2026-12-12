package com.bbwolf;

/**
 * VGAGRAPH chunk numbers. The shareware (WL1) and registered (WL6) data
 * files number their pictures differently, so both tables live here.
 */
public final class Gfx {

    public static boolean full;

    public static int H_BJ, H_CASTLE, H_KEYBOARD, H_JOY, H_HEAL, H_TREASURE,
            H_GUN, H_KEY, H_BLAZE, H_WEAPONS, H_WOLFLOGO, H_VISA, H_MC,
            H_IDLOGO, H_TOPWINDOW, H_LEFTWINDOW, H_RIGHTWINDOW, H_BOTTOMINFO;

    public static int C_OPTIONS, C_CURSOR1, C_CURSOR2, C_NOTSELECTED,
            C_SELECTED, C_FXTITLE, C_DIGITITLE, C_MUSICTITLE, C_MOUSELBACK,
            C_BABYMODE, C_EASY, C_NORMAL, C_HARD, C_LOADSAVEDISK,
            C_DISKLOADING1, C_DISKLOADING2, C_CONTROL, C_CUSTOMIZE,
            C_LOADGAME, C_SAVEGAME, C_EPISODE1, C_EPISODE6, C_CODE;

    public static int L_GUY, L_COLON, L_NUM0, L_PERCENT, L_A, L_EXPOINT,
            L_GUY2, L_BJWINS;

    public static int STATUSBAR, TITLE, PG13, CREDITS, HIGHSCORES;

    public static int KNIFE, GUN, MACHINEGUN, GATLING, NOKEY, GOLDKEY,
            SILVERKEY, N_BLANK, N_0;

    public static int FACE1A, FACE8A, GOTGATLING, MUTANTBJ, PAUSED,
            GETPSYCHED;

    private Gfx() {
    }

    public static void init(boolean fullVersion) {
        full = fullVersion;
        if (fullVersion) {
            H_BJ = 3;
            H_CASTLE = 4;
            H_BLAZE = 5;
            H_TOPWINDOW = 6;
            H_LEFTWINDOW = 7;
            H_RIGHTWINDOW = 8;
            H_BOTTOMINFO = 9;
            C_OPTIONS = 10;
            C_CURSOR1 = 11;
            C_CURSOR2 = 12;
            C_NOTSELECTED = 13;
            C_SELECTED = 14;
            C_FXTITLE = 15;
            C_DIGITITLE = 16;
            C_MUSICTITLE = 17;
            C_MOUSELBACK = 18;
            C_BABYMODE = 19;
            C_EASY = 20;
            C_NORMAL = 21;
            C_HARD = 22;
            C_LOADSAVEDISK = 23;
            C_DISKLOADING1 = 24;
            C_DISKLOADING2 = 25;
            C_CONTROL = 26;
            C_CUSTOMIZE = 27;
            C_LOADGAME = 28;
            C_SAVEGAME = 29;
            C_EPISODE1 = 30;
            C_EPISODE6 = 35;
            C_CODE = 36;
            L_GUY = 43;
            L_COLON = 44;
            L_NUM0 = 45;
            L_PERCENT = 55;
            L_A = 56;
            L_EXPOINT = 82;
            L_GUY2 = 84;
            L_BJWINS = 85;
            STATUSBAR = 86;
            TITLE = 87;
            PG13 = 88;
            CREDITS = 89;
            HIGHSCORES = 90;
            KNIFE = 91;
            GUN = 92;
            MACHINEGUN = 93;
            GATLING = 94;
            NOKEY = 95;
            GOLDKEY = 96;
            SILVERKEY = 97;
            N_BLANK = 98;
            N_0 = 99;
            FACE1A = 109;
            FACE8A = 130;
            GOTGATLING = 131;
            MUTANTBJ = 132;
            PAUSED = 133;
            GETPSYCHED = 134;
        } else {
            H_BJ = 3;
            H_CASTLE = 4;
            H_KEYBOARD = 5;
            H_JOY = 6;
            H_HEAL = 7;
            H_TREASURE = 8;
            H_GUN = 9;
            H_KEY = 10;
            H_BLAZE = 11;
            H_WEAPONS = 12;
            H_WOLFLOGO = 13;
            H_VISA = 14;
            H_MC = 15;
            H_IDLOGO = 16;
            H_TOPWINDOW = 17;
            H_LEFTWINDOW = 18;
            H_RIGHTWINDOW = 19;
            H_BOTTOMINFO = 20;
            C_OPTIONS = 21;
            C_CURSOR1 = 22;
            C_CURSOR2 = 23;
            C_NOTSELECTED = 24;
            C_SELECTED = 25;
            C_FXTITLE = 26;
            C_DIGITITLE = 27;
            C_MUSICTITLE = 28;
            C_MOUSELBACK = 29;
            C_BABYMODE = 30;
            C_EASY = 31;
            C_NORMAL = 32;
            C_HARD = 33;
            C_LOADSAVEDISK = 34;
            C_DISKLOADING1 = 35;
            C_DISKLOADING2 = 36;
            C_CONTROL = 37;
            C_CUSTOMIZE = 38;
            C_LOADGAME = 39;
            C_SAVEGAME = 40;
            C_EPISODE1 = 41;
            C_EPISODE6 = 46;
            C_CODE = 47;
            L_GUY = 48;
            L_COLON = 49;
            L_NUM0 = 50;
            L_PERCENT = 60;
            L_A = 61;
            L_EXPOINT = 87;
            L_GUY2 = 88;
            L_BJWINS = 89;
            // The 1993 shareware VGAGRAPH has a different layout than the
            // 1995 source release header. These were identified from the
            // actual data (dimensions and content).
            STATUSBAR = 98;
            TITLE = 99;
            HIGHSCORES = 102;
            PG13 = 101;
            CREDITS = 101;
            KNIFE = 103;
            GUN = 104;
            MACHINEGUN = 105;
            GATLING = 106;
            NOKEY = 107;
            GOLDKEY = 108;
            SILVERKEY = 109;
            N_BLANK = 110;
            N_0 = 111;
            FACE1A = 121;
            FACE8A = 142;
            GOTGATLING = 143;
            MUTANTBJ = 144;
            PAUSED = 145;
            GETPSYCHED = 146;
        }
    }
}
