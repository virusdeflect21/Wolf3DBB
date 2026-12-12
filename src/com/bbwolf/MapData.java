package com.bbwolf;

public class MapData {

    public static final int SIZE = 64;

    public int width;
    public int height;
    public String name = "";
    public final int[] walls = new int[SIZE * SIZE];
    public final int[] things = new int[SIZE * SIZE];

    public int wallAt(int x, int y) {
        if (x < 0 || y < 0 || x >= SIZE || y >= SIZE) {
            return 0;
        }
        return walls[y * SIZE + x];
    }

    public int thingAt(int x, int y) {
        if (x < 0 || y < 0 || x >= SIZE || y >= SIZE) {
            return 0;
        }
        return things[y * SIZE + x];
    }
}
