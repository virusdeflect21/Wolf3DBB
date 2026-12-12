package com.bbwolf;

/**
 * Software renderer: 320x240 palette-indexed framebuffer, Wolf3D style
 * raycasting with textured walls, doors, scaled sprites, status bar and
 * the first-person weapon.
 */
public class Renderer {

    public static final int W = 320;
    public static final int H = 240;
    public static final int VIEWH = 200;
    public static final int STATUSY = 200;
    public static final int HORIZON = VIEWH / 2;

    /** Projection plane length in pixels for a distance of one tile. */
    public static final int PROJ = 220;

    public static final int FINEANGLES = 3600;
    public static final int[] sintable = new int[FINEANGLES];
    public static final int[] costable = new int[FINEANGLES];

    static {
        for (int i = 0; i < FINEANGLES; i++) {
            double r = i * 2.0 * Math.PI / FINEANGLES;
            sintable[i] = (int) (Math.sin(r) * 65536.0);
            costable[i] = (int) (Math.cos(r) * 65536.0);
        }
    }

    public final Assets assets;
    public final byte[] screen = new byte[W * H];
    public final int[] rgb = new int[W * H];
    private final int[] depth = new int[W];
    // wall rows drawn by the last castColumn (for step-2 replication)
    private int lastDrawStart;
    private int lastDrawEnd;

    // visible sprite list
    private static final int MAXVIS = 96;
    private final int[] visShape = new int[MAXVIS];
    private final int[] visX = new int[MAXVIS];
    private final int[] visH = new int[MAXVIS];
    private final int[] visDist = new int[MAXVIS];
    private int numVis;

    public Renderer(Assets assets) {
        this.assets = assets;
    }

    // =========================================================================
    // basic drawing
    // =========================================================================

    public void clear(int color) {
        byte c = (byte) color;
        for (int i = 0; i < screen.length; i++) {
            screen[i] = c;
        }
    }

    public void bar(int x, int y, int w, int h, int color) {
        int x1 = x + w;
        int y1 = y + h;
        if (x < 0) {
            x = 0;
        }
        if (y < 0) {
            y = 0;
        }
        if (x1 > W) {
            x1 = W;
        }
        if (y1 > H) {
            y1 = H;
        }
        for (int yy = y; yy < y1; yy++) {
            int row = yy * W;
            for (int xx = x; xx < x1; xx++) {
                screen[row + xx] = (byte) color;
            }
        }
    }

    public void plot(int x, int y, int color) {
        if (x >= 0 && y >= 0 && x < W && y < H) {
            screen[y * W + x] = (byte) color;
        }
    }

    /** Draws a VGAGRAPH picture at (x,y). Pictures are planar in the data
     *  files; picData() returns them de-planarized to chunky pixels. */
    public void drawPic(int chunk, int x, int y) {
        byte[] data = assets.picData(chunk);
        if (data == null) {
            return;
        }
        int w = assets.picWidth(chunk);
        int h = assets.picHeight(chunk);
        if (w <= 0 || h <= 0 || data.length < w * h) {
            return;
        }
        if (x >= 0 && y >= 0 && x + w <= W && y + h <= H) {
            // fast path: whole picture visible, copy whole rows
            for (int row = 0; row < h; row++) {
                System.arraycopy(data, row * w, screen, (y + row) * W + x, w);
            }
            return;
        }
        for (int row = 0; row < h; row++) {
            int py = y + row;
            if (py < 0 || py >= H) {
                continue;
            }
            int srcOff = row * w;
            int dstOff = py * W;
            for (int col = 0; col < w; col++) {
                int px = x + col;
                if (px < 0 || px >= W) {
                    continue;
                }
                screen[dstOff + px] = data[srcOff + col];
            }
        }
    }

    public void drawText(Font f, int x, int y, String text, int color) {
        f.draw(screen, W, H, x, y, text, color);
    }

    private final int[] digitBuf = new int[10];

    public void drawNumber(int x, int y, int width, int value) {
        int v = value < 0 ? 0 : value;
        int len = 0;
        do {
            digitBuf[len++] = v % 10;
            v /= 10;
        } while (v > 0);
        int shown = len > width ? width : len;
        int pad = width - shown;
        // leading blanks are the blue N_BLANK picture, not black
        // (DrawNumber in the original WL_AGENT.C)
        for (int i = 0; i < pad; i++) {
            drawPic(Gfx.N_BLANK, x + i * 8, y);
        }
        x += pad * 8;
        // digitBuf[0] is the units digit; print most significant first,
        // keeping only the lowest 'width' digits when the value overflows.
        for (int i = 0; i < shown; i++) {
            int digit = digitBuf[shown - 1 - i];
            drawPic(Gfx.N_0 + digit, x + i * 8, y);
        }
    }

    public void toRgb() {
        int[] pal = assets.palette;
        byte[] scr = screen;
        int[] out = rgb;
        int n = scr.length;
        int i = 0;
        int limit = n - 3;
        for (; i < limit; i += 4) {
            out[i] = pal[scr[i] & 255];
            out[i + 1] = pal[scr[i + 1] & 255];
            out[i + 2] = pal[scr[i + 2] & 255];
            out[i + 3] = pal[scr[i + 3] & 255];
        }
        for (; i < n; i++) {
            out[i] = pal[scr[i] & 255];
        }
    }

    // =========================================================================
    // world
    // =========================================================================

    // VGA ceiling palette indices per episode*10+level (vgaCeiling in
    // the original WL_DRAW.C); the floor is always palette index 0x19.
    private static final int[] VGA_CEILING = {
        0x1d, 0x1d, 0x1d, 0x1d, 0x1d, 0x1d, 0x1d, 0x1d, 0x1d, 0xbf,
        0x4e, 0x4e, 0x4e, 0x1d, 0x8d, 0x4e, 0x1d, 0x2d, 0x1d, 0x8d,
        0x1d, 0x1d, 0x1d, 0x1d, 0x1d, 0x2d, 0xdd, 0x1d, 0x1d, 0x98,
        0x1d, 0x9d, 0x2d, 0xdd, 0xdd, 0x9d, 0x2d, 0x4d, 0x1d, 0xdd,
        0x7d, 0x1d, 0x2d, 0x2d, 0xdd, 0xd7, 0x1d, 0x1d, 0x1d, 0x2d,
        0x1d, 0x1d, 0x1d, 0x1d, 0x1d, 0xdd, 0xdd, 0x7d, 0xdd, 0xdd
    };
    public static final int VGA_FLOOR = 0x19;

    private final byte[] ceilRow = new byte[W];
    private final byte[] floorRow = new byte[W];
    private final byte[] zeroRow = new byte[W];
    private int lastCeil = -1;
    private boolean floorInit;

    private void fillCeilingFloor(Game g) {
        int idx = g.episode * 10 + g.level;
        if (idx < 0 || idx >= VGA_CEILING.length) {
            idx = 0;
        }
        int ceil = VGA_CEILING[idx];
        if (ceil != lastCeil) {
            byte c = (byte) ceil;
            for (int x = 0; x < W; x++) {
                ceilRow[x] = c;
            }
            lastCeil = ceil;
        }
        if (!floorInit) {
            byte f = (byte) VGA_FLOOR;
            for (int x = 0; x < W; x++) {
                floorRow[x] = f;
            }
            floorInit = true;
        }
        byte[] scr = screen;
        int half = VIEWH / 2;
        // native row copies instead of 64k individual writes per frame
        for (int y = 0; y < half; y++) {
            System.arraycopy(ceilRow, 0, scr, y * W, W);
        }
        for (int y = half; y < VIEWH; y++) {
            System.arraycopy(floorRow, 0, scr, y * W, W);
        }
        for (int y = VIEWH; y < H; y++) {
            System.arraycopy(zeroRow, 0, scr, y * W, W);
        }
    }

    public void renderGame(Game g) {
        fillCeilingFloor(g);
        renderWorld(g);
        drawStatusBar(g);
        if (g.weapon >= 0) {
            drawWeaponShape(g);
        }
        toRgb();
    }

    private void renderWorld(Game g) {
        int px = g.playerX;
        int py = g.playerY;
        int ang = g.playerAngle % FINEANGLES;
        if (ang < 0) {
            ang += FINEANGLES;
        }
        int dirX = costable[ang];
        int dirY = -sintable[ang];
        int planeLen = 48100; // tan(36.3 deg) in 16.16
        int planeX = Util.fmul(sintable[ang], planeLen);
        int planeY = Util.fmul(costable[ang], planeLen);

        // Cast every second column and replicate it into its neighbour:
        // halves the per-column DDA setup (the long divisions) at the
        // cost of a 2px texture step that is invisible at this size.
        // This is the single biggest frame-rate win on the phone VM.
        byte[] scr = screen;
        for (int x = 0; x < W; x += 2) {
            int camX = ((x * 2 - W) << 16) / W;
            int rdx = dirX + Util.fmul(planeX, camX);
            int rdy = dirY + Util.fmul(planeY, camX);
            castColumn(g, x, px, py, rdx, rdy);
            if (x + 1 < W) {
                depth[x + 1] = depth[x];
                int off = lastDrawStart * W + x + 1;
                for (int y = lastDrawStart; y < lastDrawEnd; y++) {
                    scr[off] = scr[off - 1];
                    off += W;
                }
            }
        }

        drawSprites(g, px, py, ang);
    }

    private void castColumn(Game g, int x, int px, int py, int rdx, int rdy) {
        int mapX = px >> 16;
        int mapY = py >> 16;
        int stepX;
        int stepY;
        long deltaX;
        long deltaY;
        long sideX;
        long sideY;

        if (rdx == 0) {
            deltaX = Long.MAX_VALUE / 4;
            stepX = 1;
            sideX = Long.MAX_VALUE / 4;
        } else if (rdx < 0) {
            stepX = -1;
            deltaX = (1L << 32) / -(long) rdx;
            sideX = ((long) (px - (mapX << 16)) << 16) / -(long) rdx;
        } else {
            stepX = 1;
            deltaX = (1L << 32) / rdx;
            sideX = ((long) (((mapX + 1) << 16) - px) << 16) / rdx;
        }
        if (rdy == 0) {
            deltaY = Long.MAX_VALUE / 4;
            stepY = 1;
            sideY = Long.MAX_VALUE / 4;
        } else if (rdy < 0) {
            stepY = -1;
            deltaY = (1L << 32) / -(long) rdy;
            sideY = ((long) (py - (mapY << 16)) << 16) / -(long) rdy;
        } else {
            stepY = 1;
            deltaY = (1L << 32) / rdy;
            sideY = ((long) (((mapY + 1) << 16) - py) << 16) / rdy;
        }

        int side = 0;
        int tile = 0;
        int doorNum = -1;

        for (int guard = 0; guard < 200; guard++) {
            if (sideX < sideY) {
                sideX += deltaX;
                mapX += stepX;
                side = 0;
            } else {
                sideY += deltaY;
                mapY += stepY;
                side = 1;
            }
            if (mapX < 0 || mapY < 0 || mapX >= MapData.SIZE || mapY >= MapData.SIZE) {
                depth[x] = Integer.MAX_VALUE;
                lastDrawStart = 0;
                lastDrawEnd = 0;
                return;
            }
            tile = g.tilemap[mapY * MapData.SIZE + mapX];
            if (tile == 0) {
                continue;
            }
            if ((tile & 0x80) != 0) {
                int dn = tile & 0x3F;
                long dist = side == 0 ? sideX - deltaX : sideY - deltaY;
                int intercept = side == 0
                        ? py + Util.fmul((int) dist, rdy)
                        : px + Util.fmul((int) dist, rdx);
                Door d = g.doors[dn];
                // doorposition is the leading edge *within the door
                // tile* (0..0xffff, as in the original): rays whose
                // within-tile coordinate is behind the leading edge
                // pass through the opening. Comparing the absolute
                // intercept instead (the old bug) never passed, so
                // the door texture just slid and wrapped forever.
                if ((intercept & 0xFFFF) < d.position) {
                    continue; // door has slid past this ray, look through
                }
                doorNum = dn;
            }
            break;
        }

        long dist = side == 0 ? sideX - deltaX : sideY - deltaY;
        if (dist < 1) {
            dist = 1;
        }
        int dist32 = (int) dist;
        depth[x] = dist32;

        int lineHeight = (int) (((long) PROJ << 16) / dist32);
        if (lineHeight < 1) {
            lineHeight = 1;
        }
        int drawStart = HORIZON - lineHeight / 2;
        int drawEnd = HORIZON + lineHeight / 2;

        int wallX;
        if (side == 0) {
            wallX = py + Util.fmul(dist32, rdy);
        } else {
            wallX = px + Util.fmul(dist32, rdx);
        }
        int texX = (wallX >> 10) & 63;

        int page;
        if (doorNum >= 0) {
            Door d = g.doors[doorNum];
            texX = ((wallX - d.position) >> 10) & 63;
            page = g.doorFacePage(doorNum, side);
        } else if ((tile & 0x40) != 0) {
            page = g.doorJambPage(side);
        } else {
            int t = tile & 63;
            if (t < 1) {
                t = 1;
            }
            page = (t - 1) * 2 + (side == 0 ? 1 : 0);
        }

        if (doorNum < 0) {
            if (side == 0) {
                if (rdx > 0) {
                    texX = 63 - texX;
                }
            } else {
                if (rdy < 0) {
                    texX = 63 - texX;
                }
            }
        }

        byte[] tex = assets.wallPage(page);
        if (tex == null) {
            lastDrawStart = 0;
            lastDrawEnd = 0;
            return;
        }

        int y0 = drawStart;
        int y1 = drawEnd;
        int texStep = (64 << 16) / lineHeight;
        int texPos = 0;
        if (y0 < 0) {
            texPos = (-y0) * texStep;
            y0 = 0;
        }
        if (y1 > VIEWH) {
            y1 = VIEWH;
        }
        // Wall pages are stored column-major in VSWAP (each 64-pixel
        // column is contiguous, as ScalePost in the original expects),
        // so the texel is tex[texX * 64 + ty], not tex[ty * 64 + texX].
        int texBase = texX << 6;
        lastDrawStart = y0;
        lastDrawEnd = y1;
        int off = y0 * W + x;
        for (int y = y0; y < y1; y++) {
            int ty = (texPos >> 16) & 63;
            texPos += texStep;
            screen[off] = tex[texBase + ty];
            off += W;
        }
    }

    // =========================================================================
    // sprites
    // =========================================================================

    private void addSprite(int shape, int sx, int sy, int px, int py, int ang) {
        if (numVis >= MAXVIS || shape < 0) {
            return;
        }
        int cos = costable[ang];
        int sin = sintable[ang];
        int gx = sx - px;
        int gy = sy - py;
        int nx = Util.fmul(gx, cos) - Util.fmul(gy, sin);
        int ny = Util.fmul(gx, sin) + Util.fmul(gy, cos);
        nx -= 0x2000;
        if (nx < 0x3000) {
            return;
        }
        int screenX = 160 + (int) (((long) ny * PROJ) / nx);
        int height = (int) (((long) PROJ << 16) / nx);
        if (height < 1 || height > 4000 || screenX < -height || screenX > W + height) {
            return;
        }
        visShape[numVis] = shape;
        visX[numVis] = screenX;
        visH[numVis] = height;
        visDist[numVis] = nx;
        numVis++;
    }

    private void drawSprites(Game g, int px, int py, int ang) {
        numVis = 0;
        for (int i = 0; i < g.staticCount; i++) {
            StaticObj s = g.statics[i];
            if (s.removed) {
                continue;
            }
            addSprite(s.shapenum, s.x, s.y, px, py, ang);
        }
        for (int i = 0; i < g.actorCount; i++) {
            Actor a = g.actors[i];
            int shape;
            if (a.state == Actor.ST_DEAD) {
                shape = a.deadSprite();
            } else {
                int screenX = centerXFor(a, px, py, ang);
                int rot = a.rotationFrame(g.playerAngle, screenX);
                shape = a.sprite(rot);
            }
            addSprite(shape, a.x, a.y, px, py, ang);
        }

        // far to near
        while (numVis > 0) {
            int far = 0;
            for (int i = 1; i < numVis; i++) {
                if (visDist[i] > visDist[far]) {
                    far = i;
                }
            }
            drawShape(visShape[far], visX[far], visH[far], visDist[far], true);

            visShape[far] = visShape[numVis - 1];
            visX[far] = visX[numVis - 1];
            visH[far] = visH[numVis - 1];
            visDist[far] = visDist[numVis - 1];
            numVis--;
        }
    }

    private int centerXFor(Actor a, int px, int py, int ang) {
        int cos = costable[ang];
        int sin = sintable[ang];
        int gx = a.x - px;
        int gy = a.y - py;
        int nx = Util.fmul(gx, cos) - Util.fmul(gy, sin);
        int ny = Util.fmul(gx, sin) + Util.fmul(gy, cos);
        if (nx < 0x1000) {
            return 160;
        }
        return 160 + (int) (((long) ny * PROJ) / nx);
    }

    private final int[] yMap = new int[65];
    // reusable segment lists for one sprite column (parsed once per
    // column instead of once per screen pixel)
    private final int[] segStart = new int[32];
    private final int[] segEnd = new int[32];
    private final int[] segSrc = new int[32];

    /**
     * Draws a t_compshape sprite scaled to the given pixel height.
     * When depthTest is set, columns behind walls are skipped.
     */
    private void drawShape(int shape, int screenX, int height, int dist, boolean depthTest) {
        byte[] p = assets.spritePage(shape);
        if (p == null) {
            return;
        }
        int left = Util.le16(p, 0);
        int right = Util.le16(p, 2);
        int half = height >> 1;
        int xLeft = screenX - half;
        int top = HORIZON - half;

        for (int y = 0; y <= 64; y++) {
            yMap[y] = top + ((y * height) >> 6);
        }

        for (int col = left; col <= right; col++) {
            int x0 = xLeft + ((col * height) >> 6);
            int x1 = xLeft + (((col + 1) * height) >> 6);
            if (x1 <= 0 || x0 >= W) {
                continue;
            }
            if (x0 < 0) {
                x0 = 0;
            }
            if (x1 > W) {
                x1 = W;
            }
            // parse this column's segments once, then stamp them for
            // every screen pixel the column maps to
            int nseg = 0;
            int cmd = Util.le16(p, 4 + (col - left) * 2);
            while (true) {
                int end = Util.le16(p, cmd) >> 1;
                cmd += 2;
                if (end == 0) {
                    break;
                }
                int srcTop = (short) Util.le16(p, cmd);
                cmd += 2;
                int start = Util.le16(p, cmd) >> 1;
                cmd += 2;
                if (nseg < segStart.length) {
                    segStart[nseg] = start;
                    segEnd[nseg] = end;
                    segSrc[nseg] = srcTop;
                    nseg++;
                }
            }
            if (nseg == 0) {
                continue;
            }
            for (int x = x0; x < x1; x++) {
                if (depthTest && depth[x] <= dist) {
                    continue;
                }
                for (int s = 0; s < nseg; s++) {
                    int srcTop = segSrc[s];
                    for (int sy = segStart[s]; sy < segEnd[s]; sy++) {
                        // clamp the vertical run once, not per pixel
                        int dy = yMap[sy];
                        int dy2 = yMap[sy + 1];
                        if (dy2 <= 0 || dy >= VIEWH) {
                            continue;
                        }
                        if (dy < 0) {
                            dy = 0;
                        }
                        if (dy2 > VIEWH) {
                            dy2 = VIEWH;
                        }
                        byte pix = p[srcTop + sy];
                        int off = dy * W + x;
                        while (dy < dy2) {
                            screen[off] = pix;
                            dy++;
                            off += W;
                        }
                    }
                }
            }
        }
    }

    // =========================================================================
    // weapon / hud
    // =========================================================================

    private static final int[] WEAPON_SCALE = {
        Sprites.SPR_KNIFEREADY, Sprites.SPR_PISTOLREADY,
        Sprites.SPR_MACHINEGUNREADY, Sprites.SPR_CHAINREADY
    };

    private void drawWeaponShape(Game g) {
        int shape = WEAPON_SCALE[g.weapon] + g.weaponFrame;
        drawShape(shape, 160, VIEWH, 0, false);
    }

    public void drawStatusBar(Game g) {
        drawPic(Gfx.STATUSBAR, 0, STATUSY);

        // face
        int facePic;
        if (g.health > 0) {
            int idx = (100 - g.health) / 16;
            if (idx > 7) {
                idx = 7;
            }
            if (idx >= 7) {
                facePic = Gfx.FACE8A;
            } else {
                facePic = Gfx.FACE1A + 3 * idx + g.faceFrame;
            }
        } else {
            facePic = Gfx.FACE8A;
        }
        drawPic(facePic, 136, STATUSY + 4);

        drawNumber(168, STATUSY + 16, 3, g.health);
        drawNumber(216, STATUSY + 16, 2, g.ammo);
        drawNumber(48, STATUSY + 16, 6, g.score);
        drawNumber(16, STATUSY + 16, 2, g.level + 1);
        drawNumber(112, STATUSY + 16, 1, g.lives);

        drawPic((g.keys & 1) != 0 ? Gfx.GOLDKEY : Gfx.NOKEY, 240, STATUSY + 4);
        drawPic((g.keys & 2) != 0 ? Gfx.SILVERKEY : Gfx.NOKEY, 240, STATUSY + 20);
        drawPic(Gfx.KNIFE + g.weapon, 256, STATUSY + 8);
    }
}
