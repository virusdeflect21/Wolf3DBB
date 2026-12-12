package com.bbwolf;

import java.io.IOException;

/**
 * Loads and owns the original Wolfenstein 3D data files:
 * VSWAP (walls, sprites, digitized sounds), VGAHEAD/VGADICT/VGAGRAPH
 * (pictures and fonts), MAPHEAD/GAMEMAPS (levels) and AUDIOHED/AUDIOT.
 *
 * The file formats are the ones documented by the original ID_CA.C /
 * ID_PM.C sources shipped in this repository.
 */
public class Assets {

    public static final int WALL_SIZE = 64;

    private final DataSource source;
    public final String ext;
    public final boolean full;

    // ---- VSWAP -------------------------------------------------------
    public int numPages;
    public int spriteStart;   // first sprite chunk (= number of wall pages)
    public int soundStart;    // first sound chunk
    public byte[][] pages;    // raw pages, index < soundStart

    // ---- VGAGRAPH ----------------------------------------------------
    public int numChunks;
    public int[] grStarts;    // byte offsets into grFile, -1 = sparse
    public byte[] grDict;     // 255 huffman nodes
    public byte[] grFile;
    private byte[][] grCache;
    public int[][] pictable;  // width/height for chunk STARTPICS + i

    public Font font1;
    public Font font2;

    public int[] palette;

    // ---- MAPS --------------------------------------------------------
    public byte[] mapHead;
    public byte[] mapFile;
    public int rlewTag;
    public int numMaps;

    public Assets(DataSource ds, String extension) throws IOException {
        source = ds;
        ext = extension;
        full = "wl6".equals(extension);
        Gfx.init(full);
        palette = Palette.decode(ds.read("palette.vga"));
        loadVSwap();
        loadVgaGraph();
        loadMaps();
    }

    private byte[] read(String name) throws IOException {
        byte[] b = source.read(name + "." + ext);
        if (b == null) {
            throw new IOException("Missing game data: " + name + "." + ext);
        }
        return b;
    }

    // =========================================================================
    // VSWAP
    // =========================================================================

    private void loadVSwap() throws IOException {
        byte[] v = read("vswap");
        numPages = Util.le16(v, 0);
        spriteStart = Util.le16(v, 2);
        soundStart = Util.le16(v, 4);

        int offsetTable = 6;
        int lengthTable = 6 + numPages * 4;

        pages = new byte[soundStart][];
        for (int i = 0; i < soundStart; i++) {
            int off = Util.le32(v, offsetTable + i * 4);
            int len = Util.le16(v, lengthTable + i * 2);
            if (off > 0 && len > 0 && off + len <= v.length) {
                pages[i] = Util.slice(v, off, len);
            }
        }
    }

    public byte[] wallPage(int wallPic) {
        if (wallPic < 0 || wallPic >= pages.length) {
            return null;
        }
        return pages[wallPic];
    }

    /** Raw sprite page (t_compshape) for a SPR_* index. */
    public byte[] spritePage(int shapenum) {
        int p = spriteStart + shapenum;
        if (p < 0 || p >= pages.length) {
            return null;
        }
        return pages[p];
    }

    public int spriteLeft(int shapenum) {
        byte[] p = spritePage(shapenum);
        return p == null ? 0 : Util.le16(p, 0);
    }

    public int spriteRight(int shapenum) {
        byte[] p = spritePage(shapenum);
        return p == null ? 0 : Util.le16(p, 2);
    }

    /** Offset of a column's post list inside the sprite page. */
    public int spriteColumnOffset(int shapenum, int column) {
        byte[] p = spritePage(shapenum);
        int left = Util.le16(p, 0);
        int idx = column - left;
        if (idx < 0) {
            return -1;
        }
        return Util.le16(p, 4 + idx * 2);
    }

    // =========================================================================
    // VGAGRAPH
    // =========================================================================

    private void loadVgaGraph() throws IOException {
        byte[] head = read("vgahead");
        grDict = read("vgadict");
        grFile = read("vgagraph");

        numChunks = head.length / 3 - 1;
        grStarts = new int[numChunks + 1];
        for (int i = 0; i <= numChunks; i++) {
            grStarts[i] = Util.le24(head, i * 3);
            if (grStarts[i] == 0xFFFFFF) {
                grStarts[i] = -1;
            }
        }
        grCache = new byte[numChunks][];

        byte[] pt = grChunk(0);
        pictable = new int[pt.length / 4][2];
        for (int i = 0; i < pictable.length; i++) {
            pictable[i][0] = Util.le16(pt, i * 4);
            pictable[i][1] = Util.le16(pt, i * 4 + 2);
        }

        font1 = new Font(grChunk(1));
        font2 = new Font(grChunk(2));
    }

    private boolean[] picConverted;

    /**
     * Returns a picture chunk converted to chunky (row-major) pixels.
     * VGAGRAPH pictures are stored planar (all of plane 0, then plane 1,
     * 2 and 3, as the VGA hardware expects - see VL_MemToScreen in the
     * original ID_VL.C), so they must be de-planarized once before use.
     * The converted data replaces the planar data in the cache.
     */
    public byte[] picData(int chunk) {
        if (chunk < 3 || chunk >= numChunks) {
            return null;
        }
        if (picConverted != null && picConverted[chunk]) {
            return grCache[chunk];
        }
        byte[] raw = grChunk(chunk);
        if (raw == null) {
            return null;
        }
        int idx = chunk - 3;
        if (idx < 0 || idx >= pictable.length) {
            return raw;
        }
        int w = pictable[idx][0];
        int h = pictable[idx][1];
        if (w <= 0 || h <= 0 || h > 10000 || raw.length < 4 * h) {
            return raw;
        }
        int planeW = raw.length / (4 * h);
        if (planeW <= 0 || planeW * 4 * h != raw.length) {
            return raw;
        }
        byte[] out = new byte[w * h];
        int planeSize = planeW * h;
        for (int y = 0; y < h; y++) {
            int rowOff = y * w;
            int planeRow = y * planeW;
            for (int x = 0; x < w; x++) {
                int src = (x & 3) * planeSize + planeRow + (x >> 2);
                if (src < raw.length) {
                    out[rowOff + x] = raw[src];
                }
            }
        }
        if (picConverted == null) {
            picConverted = new boolean[numChunks];
        }
        picConverted[chunk] = true;
        grCache[chunk] = out;
        return out;
    }

    /** Expands a VGAGRAPH chunk (huffman compressed), or null if sparse. */
    public byte[] grChunk(int chunk) {
        if (chunk < 0 || chunk >= numChunks) {
            return null;
        }
        if (grCache[chunk] != null) {
            return grCache[chunk];
        }
        int off = grStarts[chunk];
        if (off < 0) {
            return null;
        }
        int len = Util.le32(grFile, off);
        byte[] out = huffExpand(grFile, off + 4, len);
        grCache[chunk] = out;
        return out;
    }

    private byte[] huffExpand(byte[] src, int off, int length) {
        byte[] out = new byte[length];
        int si = off;
        int di = 0;
        int node = 254;
        int cur = 0;
        int mask = 0;
        while (di < length) {
            if (mask == 0) {
                cur = src[si++] & 255;
                mask = 1;
            }
            int bit = (cur & mask) != 0 ? 1 : 0;
            mask <<= 1;
            if (mask == 256) {
                mask = 0;
            }
            int val = Util.le16(grDict, node * 4 + bit * 2);
            if (val < 256) {
                out[di++] = (byte) val;
                node = 254;
            } else {
                node = val - 256;
            }
        }
        return out;
    }

    public int picWidth(int chunk) {
        int idx = chunk - 3;
        return (idx < 0 || idx >= pictable.length) ? 0 : pictable[idx][0];
    }

    public int picHeight(int chunk) {
        int idx = chunk - 3;
        return (idx < 0 || idx >= pictable.length) ? 0 : pictable[idx][1];
    }

    // =========================================================================
    // MAPS
    // =========================================================================

    private void loadMaps() throws IOException {
        mapHead = read("maphead");
        mapFile = read("gamemaps");
        rlewTag = Util.le16(mapHead, 0);
        numMaps = 0;
        for (int i = 0; i < 100; i++) {
            if (Util.le32(mapHead, 2 + i * 4) != -1) {
                numMaps++;
            }
        }
    }

    public MapData loadMap(int mapnum) {
        MapData m = new MapData();
        int off = Util.le32(mapHead, 2 + mapnum * 4);
        if (off == -1) {
            return null;
        }
        int[] planeStart = new int[3];
        int[] planeLen = new int[3];
        for (int p = 0; p < 3; p++) {
            planeStart[p] = Util.le32(mapFile, off + p * 4);
            planeLen[p] = Util.le16(mapFile, off + 12 + p * 2);
        }
        m.width = Util.le16(mapFile, off + 18);
        m.height = Util.le16(mapFile, off + 20);
        StringBuffer sb = new StringBuffer();
        for (int i = 0; i < 16; i++) {
            int c = mapFile[off + 22 + i] & 255;
            if (c == 0) {
                break;
            }
            sb.append((char) c);
        }
        m.name = sb.toString();

        int[] walls = expandMapPlane(planeStart[0], planeLen[0]);
        int[] things = expandMapPlane(planeStart[1], planeLen[1]);
        System.arraycopy(walls, 0, m.walls, 0, m.walls.length);
        System.arraycopy(things, 0, m.things, 0, m.things.length);
        return m;
    }

    private int[] expandMapPlane(int offset, int compressedLength) {
        int expanded = Util.le16(mapFile, offset);
        int[] carmack = carmackExpand(mapFile, offset + 2, expanded);
        return rlewExpand(carmack, 1, MapData.SIZE * MapData.SIZE, rlewTag);
    }

    private static final int NEARTAG = 0xA7;
    private static final int FARTAG = 0xA8;

    private int[] carmackExpand(byte[] src, int off, int lengthBytes) {
        int length = lengthBytes / 2;
        int[] out = new int[length];
        int in = off;
        int o = 0;
        while (length > 0) {
            int ch = Util.le16(src, in);
            in += 2;
            int chhigh = ch >> 8;
            if (chhigh == NEARTAG) {
                int count = ch & 0xFF;
                if (count == 0) {
                    ch |= src[in++] & 255;
                    out[o++] = ch;
                    length--;
                } else {
                    int offset = src[in++] & 255;
                    int copy = o - offset;
                    length -= count;
                    while (count-- > 0) {
                        out[o++] = out[copy++];
                    }
                }
            } else if (chhigh == FARTAG) {
                int count = ch & 0xFF;
                if (count == 0) {
                    ch |= src[in++] & 255;
                    out[o++] = ch;
                    length--;
                } else {
                    int offset = Util.le16(src, in);
                    in += 2;
                    int copy = offset;
                    length -= count;
                    while (count-- > 0) {
                        out[o++] = out[copy++];
                    }
                }
            } else {
                out[o++] = ch;
                length--;
            }
        }
        return out;
    }

    private int[] rlewExpand(int[] src, int offset, int length, int tag) {
        int[] out = new int[length];
        int i = offset;
        int o = 0;
        while (o < length) {
            int value = src[i++];
            if (value == tag) {
                int count = src[i++];
                value = src[i++];
                while (count-- > 0 && o < length) {
                    out[o++] = value;
                }
            } else {
                out[o++] = value;
            }
        }
        return out;
    }
}
