package com.bbwolf;

/** A decoration or a pickup placed on the map. */
public class StaticObj {

    public static final int NONE = 0;
    public static final int FOOD = 1;
    public static final int ALPO = 2;
    public static final int FIRSTAID = 3;
    public static final int CLIP = 4;
    public static final int CLIP2 = 5;
    public static final int MACHINEGUN = 6;
    public static final int CHAINGUN = 7;
    public static final int CROSS = 8;
    public static final int CHALICE = 9;
    public static final int BIBLE = 10;
    public static final int CROWN = 11;
    public static final int FULLHEAL = 12;
    public static final int GIBS = 13;
    public static final int KEY1 = 14;
    public static final int KEY2 = 15;

    public int x;          // 16.16 global
    public int y;
    public int shapenum;
    public int itemType;
    public boolean block;
    public boolean removed;

    public StaticObj(int tilex, int tiley, int shape, int type, boolean blocking) {
        x = (tilex << 16) + 0x8000;
        y = (tiley << 16) + 0x8000;
        shapenum = shape;
        itemType = type;
        block = blocking;
    }

    public int points() {
        switch (itemType) {
            case CROSS:
                return 100;
            case CHALICE:
                return 500;
            case BIBLE:
                return 1000;
            case CROWN:
                return 5000;
            default:
                return 0;
        }
    }
}
