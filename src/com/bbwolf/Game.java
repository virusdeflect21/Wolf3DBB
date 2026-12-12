package com.bbwolf;

/**
 * Core game state and rules. A condensed port of WL_GAME.C, WL_AGENT.C,
 * WL_PLAY.C, WL_ACT1.C and WL_STATE.C.
 */
public class Game {

    public static final int STATE_PLAYING = 0;
    public static final int STATE_LEVELDONE = 1;
    public static final int STATE_DEAD = 2;
    public static final int STATE_VICTORY = 3;
    public static final int STATE_GAMEOVER = 4;

    public static final int MAXACTORS = 150;
    public static final int MAXSTATS = 400;
    public static final int MAXDOORS = 64;

    public static final int AREATILE = 107;
    public static final int AMBUSHTILE = 106;
    public static final int PUSHABLETILE = 98;
    public static final int EXITTILE = 99;

    public Assets assets;
    public MapData map;

    public final int[] tilemap = new int[MapData.SIZE * MapData.SIZE];
    public final boolean[] blockStatic = new boolean[MapData.SIZE * MapData.SIZE];
    public final Door[] doors = new Door[MAXDOORS];
    public int doorCount;
    public final Actor[] actors = new Actor[MAXACTORS];
    public int actorCount;
    public final StaticObj[] statics = new StaticObj[MAXSTATS];
    public int staticCount;

    // ---- player / gamestate ---------------------------------------------
    public int playerX;
    public int playerY;
    public int playerAngle;
    public int health = 100;
    public int ammo = 8;
    public int score;
    public int lives = 3;
    public int keys;
    public int weapon = 1;
    public int bestWeapon = 1;
    public int chosenWeapon = 1;
    public int weaponFrame;
    public int attackFrame;
    public int attackCount;
    public boolean attackFired;
    public int faceFrame;
    public int faceCount;
    public int level;
    public int episode;
    public int difficulty = 1;
    public int state = STATE_PLAYING;
    public int stateTime;

    public int killCount;
    public int killTotal;
    public int secretCount;
    public int secretTotal;
    public int treasureCount;
    public int treasureTotal;
    public int timeCount;

    public int tics = 1;

    // pushable wall
    public int pwallState;
    public int pwallX;
    public int pwallY;
    public int pwallDir;

    private int seed = 12345;

    public Game(Assets assets) {
        this.assets = assets;
    }

    public int random() {
        seed = seed * 1103515245 + 12345;
        return (seed >>> 16) & 0x7fff;
    }

    // =========================================================================
    // level loading
    // =========================================================================

    public void startNewGame(int difficulty, int episode, int level) {
        this.difficulty = difficulty;
        this.episode = episode;
        this.level = level;
        this.score = 0;
        this.lives = 3;
        this.keys = 0;
        this.health = 100;
        this.ammo = 8;
        this.weapon = bestWeapon = chosenWeapon = 1;
        loadLevel();
    }

    public void loadLevel() {
        map = assets.loadMap(episode * 10 + level);
        if (map == null) {
            state = STATE_VICTORY;
            return;
        }
        doorCount = 0;
        actorCount = 0;
        staticCount = 0;
        killCount = 0;
        killTotal = 0;
        secretCount = 0;
        secretTotal = 0;
        treasureCount = 0;
        treasureTotal = 0;
        pwallState = 0;
        state = STATE_PLAYING;
        stateTime = 0;

        int spawnX = -1;
        int spawnY = -1;
        int spawnAngle = 0;

        for (int y = 0; y < MapData.SIZE; y++) {
            for (int x = 0; x < MapData.SIZE; x++) {
                int idx = y * MapData.SIZE + x;
                tilemap[idx] = 0;
                blockStatic[idx] = false;
                int wall = map.walls[idx];
                if (wall < AREATILE) {
                    tilemap[idx] = wall;
                }
                int thing = map.things[idx];
                if (thing >= 19 && thing <= 22) {
                    spawnX = x;
                    spawnY = y;
                    // 19 north, 20 east, 21 south, 22 west (SpawnPlayer
                    // in the original: angle = (1-dir)*90 in 360ths)
                    switch (thing) {
                        case 19: spawnAngle = 900; break;
                        case 20: spawnAngle = 0; break;
                        case 21: spawnAngle = 2700; break;
                        default: spawnAngle = 1800; break;
                    }
                }
            }
        }

        // doors
        for (int y = 0; y < MapData.SIZE; y++) {
            for (int x = 0; x < MapData.SIZE; x++) {
                int wall = map.walls[y * MapData.SIZE + x];
                if (wall >= 90 && wall <= 101) {
                    spawnDoor(x, y, wall);
                }
            }
        }

        // statics and actors
        for (int y = 0; y < MapData.SIZE; y++) {
            for (int x = 0; x < MapData.SIZE; x++) {
                int thing = map.things[y * MapData.SIZE + x];
                if (thing != 0) {
                    spawnThing(x, y, thing);
                }
            }
        }

        if (spawnX >= 0) {
            playerX = (spawnX << 16) + 0x8000;
            playerY = (spawnY << 16) + 0x8000;
            playerAngle = spawnAngle;
        } else {
            playerX = 0x28000;
            playerY = 0x28000;
            playerAngle = 0;
        }

        // connect door side markers to the tilemap like SpawnDoor does
        for (int i = 0; i < doorCount; i++) {
            Door d = doors[i];
            int marker = 0x80 | i;
            tilemap[d.tiley * MapData.SIZE + d.tilex] = marker;
            if (d.vertical) {
                markDoorSide(d.tilex, d.tiley - 1);
                markDoorSide(d.tilex, d.tiley + 1);
            } else {
                markDoorSide(d.tilex - 1, d.tiley);
                markDoorSide(d.tilex + 1, d.tiley);
            }
        }
    }

    private void markDoorSide(int x, int y) {
        if (x < 0 || y < 0 || x >= MapData.SIZE || y >= MapData.SIZE) {
            return;
        }
        int idx = y * MapData.SIZE + x;
        if ((tilemap[idx] & 0x80) == 0 && tilemap[idx] != 0) {
            tilemap[idx] |= 0x40;
        }
    }

    private void spawnDoor(int x, int y, int tile) {
        if (doorCount >= MAXDOORS) {
            return;
        }
        boolean vertical;
        // 90/91 normal, 92/93 lock1, ... 98/99 lock4, 100/101 elevator
        int lock = (tile - 90) / 2;
        if ((tile & 1) == 0) {
            vertical = true;
        } else {
            vertical = false;
        }
        doors[doorCount] = new Door(x, y, vertical, lock);
        doorCount++;
    }

    private static final int[] STAT_ITEM = {
        StaticObj.NONE, StaticObj.NONE, StaticObj.NONE, StaticObj.NONE,
        StaticObj.NONE, StaticObj.NONE, StaticObj.ALPO, StaticObj.NONE,
        StaticObj.NONE, StaticObj.NONE, StaticObj.NONE, StaticObj.NONE,
        StaticObj.NONE, StaticObj.NONE, StaticObj.NONE, StaticObj.NONE,
        StaticObj.NONE, StaticObj.NONE, StaticObj.NONE, StaticObj.NONE,
        StaticObj.KEY1, StaticObj.KEY2, StaticObj.NONE, StaticObj.NONE,
        StaticObj.FOOD, StaticObj.FIRSTAID, StaticObj.CLIP, StaticObj.MACHINEGUN,
        StaticObj.CHAINGUN, StaticObj.CROSS, StaticObj.CHALICE, StaticObj.BIBLE,
        StaticObj.CROWN, StaticObj.FULLHEAL, StaticObj.GIBS, StaticObj.NONE,
        StaticObj.NONE, StaticObj.NONE, StaticObj.GIBS, StaticObj.NONE,
        StaticObj.NONE, StaticObj.NONE, StaticObj.NONE, StaticObj.NONE,
        StaticObj.NONE, StaticObj.NONE, StaticObj.NONE, StaticObj.NONE,
        StaticObj.CLIP2
    };

    private static final boolean[] STAT_BLOCK = {
        false, true, true, true, false, true, false, true,
        true, false, true, true, true, true, false, false,
        true, true, true, false, false, false, true, false,
        false, false, false, false, false, false, false, false,
        false, false, false, true, true, true, false, true,
        true, false, false, false, false, true, true, false,
        false
    };

    private void spawnStatic(int x, int y, int typeIndex) {
        if (typeIndex < 0 || typeIndex >= STAT_ITEM.length || staticCount >= MAXSTATS) {
            return;
        }
        int item = STAT_ITEM[typeIndex];
        boolean block = STAT_BLOCK[typeIndex];
        StaticObj s = new StaticObj(x, y, Sprites.SPR_STAT_0 + typeIndex, item, block);
        statics[staticCount++] = s;
        if (block) {
            blockStatic[y * MapData.SIZE + x] = true;
        }
        if (item == StaticObj.CROSS || item == StaticObj.CHALICE || item == StaticObj.BIBLE
                || item == StaticObj.CROWN || item == StaticObj.FULLHEAL) {
            treasureTotal++;
        }
    }

    private void spawnThing(int x, int y, int thing) {
        if (thing >= 23 && thing <= 74) {
            spawnStatic(x, y, thing - 23);
            return;
        }
        if (thing == 98) {
            secretTotal++;
            return;
        }
        if (thing == 124) {
            Actor a = new Actor(Actor.GUARD, x, y, 0, 0);
            a.state = Actor.ST_DEAD;
            if (actorCount < MAXACTORS) {
                actors[actorCount++] = a;
            }
            return;
        }

        int base = thing;
        if (base >= 180 && base <= 213) {
            if (difficulty < 3) {
                return;
            }
            base -= 72;
        } else if (base >= 144 && base <= 177) {
            if (difficulty < 2) {
                return;
            }
            base -= 36;
        } else if (base >= 252 && base <= 259) {
            if (difficulty < 3) {
                return;
            }
            base -= 36;
        } else if (base >= 234 && base <= 241) {
            if (difficulty < 2) {
                return;
            }
            base -= 18;
        }

        if (base >= 108 && base <= 111) {
            spawnEnemy(Actor.GUARD, x, y, base - 108, false);
        } else if (base >= 112 && base <= 115) {
            spawnEnemy(Actor.GUARD, x, y, base - 112, true);
        } else if (base >= 116 && base <= 119) {
            spawnEnemy(Actor.OFFICER, x, y, base - 116, false);
        } else if (base >= 120 && base <= 123) {
            spawnEnemy(Actor.OFFICER, x, y, base - 120, true);
        } else if (base >= 126 && base <= 129) {
            spawnEnemy(Actor.SS, x, y, base - 126, false);
        } else if (base >= 130 && base <= 133) {
            spawnEnemy(Actor.SS, x, y, base - 130, true);
        } else if (base >= 134 && base <= 137) {
            spawnEnemy(Actor.DOG, x, y, base - 134, false);
        } else if (base >= 138 && base <= 141) {
            spawnEnemy(Actor.DOG, x, y, base - 138, true);
        } else if (base >= 216 && base <= 219) {
            spawnEnemy(Actor.MUTANT, x, y, base - 216, false);
        } else if (base >= 220 && base <= 223) {
            spawnEnemy(Actor.MUTANT, x, y, base - 220, true);
        } else if (thing == 214 || thing == 197 || thing == 215 || thing == 179
                || thing == 196 || thing == 160 || thing == 178) {
            spawnEnemy(Actor.BOSS, x, y, 0, false);
        }
    }

    private void spawnEnemy(int type, int x, int y, int dir, boolean patrol) {
        if (actorCount >= MAXACTORS) {
            return;
        }
        Actor a = new Actor(type, x, y, dir, 0);
        a.health = a.hitPointsFor(difficulty);
        a.active = patrol;
        a.dir = dir;
        actors[actorCount++] = a;
        killTotal++;
    }

    // =========================================================================
    // helpers used by the renderer
    // =========================================================================

    public int doorFacePage(int doorNum, int side) {
        int base = assets.spriteStart - 8;
        Door d = doors[doorNum];
        if (d.lock >= Door.LOCK1 && d.lock <= Door.LOCK4) {
            return base + 6 + (side == 0 ? 1 : 0);
        }
        if (d.lock == Door.LOCK_ELEVATOR) {
            return base + 4 + (side == 0 ? 1 : 0);
        }
        return side == 0 ? base + 1 : base;
    }

    public int doorJambPage(int side) {
        int base = assets.spriteStart - 8;
        return side == 0 ? base + 3 : base + 2;
    }

    public int playerTileX() {
        return playerX >> 16;
    }

    public int playerTileY() {
        return playerY >> 16;
    }

    public boolean actorBlocking(int tx, int ty) {
        for (int i = 0; i < actorCount; i++) {
            Actor a = actors[i];
            if ((a.x >> 16) == tx && (a.y >> 16) == ty && a.state != Actor.ST_DEAD) {
                return true;
            }
        }
        return false;
    }

    public boolean tileSolid(int tx, int ty) {
        if (tx < 0 || ty < 0 || tx >= MapData.SIZE || ty >= MapData.SIZE) {
            return true;
        }
        int t = tilemap[ty * MapData.SIZE + tx];
        if (t == 0) {
            return false;
        }
        if ((t & 0x80) != 0) {
            Door d = doors[t & 63];
            return d.isSolid();
        }
        return true;
    }

    public boolean checkLine(int x1, int y1, int x2, int y2) {
        int dx = x2 - x1;
        int dy = y2 - y1;
        if (dx == 0 && dy == 0) {
            return true;
        }
        // Manhattan/2 approximates the true distance within ~30% and
        // avoids a double sqrt per actor per tic (very slow on BBOS);
        // sampling stays denser than 1/4 tile, finer than a wall tile.
        int adx = dx < 0 ? -dx : dx;
        int ady = dy < 0 ? -dy : dy;
        int steps = (((adx + ady) >> 1) >> 13) + 1;   // one sample every ~1/4 tile
        for (int i = 1; i < steps; i++) {
            int sx = x1 + (int) ((long) dx * i / steps);
            int sy = y1 + (int) ((long) dy * i / steps);
            if (tileSolid(sx >> 16, sy >> 16)) {
                return false;
            }
        }
        return true;
    }

    public boolean tryMoveActor(Actor a, int dir) {
        int dx = 0;
        int dy = 0;
        switch (dir) {
            case 0: dx = 1; break;
            case 1: dy = -1; break;
            case 2: dx = -1; break;
            default: dy = 1; break;
        }
        int move = a.chaseSpeed() * tics;
        int nx = a.x + dx * move;
        int ny = a.y + dy * move;
        int r = 0x2000;
        if (tileSolid((nx - r) >> 16, ny >> 16) || tileSolid((nx + r) >> 16, ny >> 16)
                || tileSolid(nx >> 16, (ny - r) >> 16) || tileSolid(nx >> 16, (ny + r) >> 16)) {
            // try to open a door in front
            int tx = (a.x + dx * 0x8000) >> 16;
            int ty = (a.y + dy * 0x8000) >> 16;
            if (tx >= 0 && ty >= 0 && tx < MapData.SIZE && ty < MapData.SIZE) {
                int t = tilemap[ty * MapData.SIZE + tx];
                if ((t & 0x80) != 0) {
                    Door d = doors[t & 63];
                    if (d.action == Door.DR_CLOSED && (d.lock == Door.LOCK_NORMAL || (keys & (1 << (d.lock - 1))) != 0)) {
                        d.action = Door.DR_OPENING;
                    }
                }
            }
            return false;
        }
        int pdx = playerX - nx;
        int pdy = playerY - ny;
        if ((long) pdx * pdx + (long) pdy * pdy < (long) 0x5000 * 0x5000) {
            return false;
        }
        a.x = nx;
        a.y = ny;
        return true;
    }

    public void actorShoot(Actor a) {
        if (!checkLine(a.x, a.y, playerX, playerY)) {
            return;
        }
        int dx = playerX - a.x;
        int dy = playerY - a.y;
        int adx = dx < 0 ? -dx : dx;
        int ady = dy < 0 ? -dy : dy;
        // alpha-max-beta-min distance approximation (no sqrt needed)
        int approx = (adx > ady ? adx + (ady >> 1) : ady + (adx >> 1));
        int distTiles = approx >> 16;
        int chance = 85 - distTiles * 9;
        if (chance < 10) {
            chance = 10;
        }
        if ((random() & 255) >= chance * 2) {
            return;
        }
        int dmg;
        switch (a.type) {
            case Actor.DOG:
                dmg = 4 + (random() & 7);
                break;
            case Actor.SS:
                dmg = 8 + (random() & 15);
                break;
            case Actor.MUTANT:
                dmg = 8 + (random() & 15);
                break;
            case Actor.BOSS:
                dmg = 10 + (random() & 15);
                break;
            default:
                dmg = 4 + (random() & 11);
                break;
        }
        takeDamage(dmg);
    }

    public void dropItem(Actor a) {
        int type = a.dropForType();
        if (type == StaticObj.NONE || staticCount >= MAXSTATS) {
            return;
        }
        int tx = a.x >> 16;
        int ty = a.y >> 16;
        int shape = Sprites.SPR_STAT_0 + 26;
        if (type == StaticObj.MACHINEGUN) {
            shape = Sprites.SPR_STAT_0 + 27;
        } else if (type == StaticObj.CHAINGUN) {
            shape = Sprites.SPR_STAT_0 + 28;
        }
        StaticObj s = new StaticObj(tx, ty, shape, type, false);
        statics[staticCount++] = s;
    }

    public void takeDamage(int points) {
        if (difficulty == 0) {
            points >>= 2;
        }
        if (points < 1) {
            points = 1;
        }
        health -= points;
        faceFrame = 2;
        faceCount = 0;
        if (health <= 0) {
            health = 0;
            state = STATE_DEAD;
            stateTime = 0;
        }
    }

    // =========================================================================
    // update
    // =========================================================================

    public void update(Input in, int tics) {
        this.tics = tics;
        if (state == STATE_LEVELDONE || state == STATE_VICTORY) {
            return;
        }
        if (state == STATE_DEAD) {
            stateTime += tics;
            return;
        }

        timeCount += tics;
        movePlayer(in);
        updateWeapon(in);
        updateDoors();
        updateActors();
        updatePushWall();
        checkPickups();
        checkExit();
        updateFace();
    }

    private void movePlayer(Input in) {
        int speed = 0;
        if (in.forward) {
            speed += in.run ? 10000 : 5000;
        }
        if (in.back) {
            speed -= in.run ? 10000 : 5000;
        }
        if (speed != 0) {
            int move = speed * tics;
            int dx = Util.fmul(move, Renderer.costable[playerAngle % Renderer.FINEANGLES]);
            int dy = -Util.fmul(move, Renderer.sintable[playerAngle % Renderer.FINEANGLES]);
            tryMovePlayer(dx, dy);
        }

        int strafe = 0;
        if (in.strafeLeft) {
            strafe -= 4000;
        }
        if (in.strafeRight) {
            strafe += 4000;
        }
        if (strafe != 0) {
            int a = (playerAngle + 900) % Renderer.FINEANGLES;
            int move = strafe * tics;
            int dx = Util.fmul(move, Renderer.costable[a]);
            int dy = -Util.fmul(move, Renderer.sintable[a]);
            tryMovePlayer(dx, dy);
        }

        int turn = 0;
        if (in.turnLeft) {
            turn += 15;
        }
        if (in.turnRight) {
            turn -= 15;
        }
        if (turn != 0) {
            playerAngle += turn * tics;
            while (playerAngle < 0) {
                playerAngle += Renderer.FINEANGLES;
            }
            while (playerAngle >= Renderer.FINEANGLES) {
                playerAngle -= Renderer.FINEANGLES;
            }
        }

        if (in.use) {
            usePressed();
            in.use = false;
        }
        if (in.switchWeapon >= 0) {
            requestWeapon(in.switchWeapon);
            in.switchWeapon = -1;
        }
    }

    public boolean tryMovePlayer(int dx, int dy) {
        if (canPlayerStand(playerX + dx, playerY + dy)) {
            playerX += dx;
            playerY += dy;
            return true;
        }
        if (dx != 0 && canPlayerStand(playerX + dx, playerY)) {
            playerX += dx;
            return true;
        }
        if (dy != 0 && canPlayerStand(playerX, playerY + dy)) {
            playerY += dy;
            return true;
        }
        return false;
    }

    private boolean canPlayerStand(int x, int y) {
        int r = 0x5000;
        if (tileSolid((x - r) >> 16, (y - r) >> 16) || tileSolid((x + r) >> 16, (y - r) >> 16)
                || tileSolid((x - r) >> 16, (y + r) >> 16) || tileSolid((x + r) >> 16, (y + r) >> 16)) {
            return false;
        }
        int tx = x >> 16;
        int ty = y >> 16;
        if (tx >= 0 && ty >= 0 && tx < MapData.SIZE && ty < MapData.SIZE
                && blockStatic[ty * MapData.SIZE + tx]) {
            return false;
        }
        for (int i = 0; i < actorCount; i++) {
            Actor a = actors[i];
            if (a.state == Actor.ST_DEAD) {
                continue;
            }
            int adx = a.x - x;
            if (adx > 0x8000 || adx < -0x8000) {
                continue;
            }
            int ady = a.y - y;
            if (ady > 0x8000 || ady < -0x8000) {
                continue;
            }
            if ((long) adx * adx + (long) ady * ady < (long) 0x4800 * 0x4800) {
                return false;
            }
        }
        return true;
    }

    /** Discrete turn step (trackpad pulses), in fine angle units. */
    public void turnStep(int fineDelta) {
        playerAngle += fineDelta;
        while (playerAngle < 0) {
            playerAngle += Renderer.FINEANGLES;
        }
        while (playerAngle >= Renderer.FINEANGLES) {
            playerAngle -= Renderer.FINEANGLES;
        }
    }

    /** Discrete forward/back step (trackpad pulses), one tic's worth. */
    public void stepMove(int sign, int speed) {
        int ang = playerAngle % Renderer.FINEANGLES;
        if (ang < 0) {
            ang += Renderer.FINEANGLES;
        }
        int move = speed * sign;
        int dx = Util.fmul(move, Renderer.costable[ang]);
        int dy = -Util.fmul(move, Renderer.sintable[ang]);
        tryMovePlayer(dx, dy);
    }

    private void usePressed() {
        int dir = playerAngle;
        int checkX = playerTileX();
        int checkY = playerTileY();
        boolean elevatorok = false;
        if (dir < 450 || dir > 3150) {
            checkX++;
            elevatorok = true;
        } else if (dir < 1350) {
            checkY--;
        } else if (dir < 2250) {
            checkX--;
            elevatorok = true;
        } else {
            checkY++;
        }
        if (tryUseTile(checkX, checkY, elevatorok)) {
            return;
        }
        // Forgiving fallback (trackpad aim is rarely exactly cardinal):
        // probe the tile a short step ahead of where the player faces.
        int ang = dir % Renderer.FINEANGLES;
        if (ang < 0) {
            ang += Renderer.FINEANGLES;
        }
        int probeX = (playerX + Util.fmul(0xA000, Renderer.costable[ang])) >> 16;
        int probeY = (playerY - Util.fmul(0xA000, Renderer.sintable[ang])) >> 16;
        tryUseTile(probeX, probeY, elevatorok);
    }

    private boolean tryUseTile(int checkX, int checkY, boolean elevatorok) {
        if (checkX < 0 || checkY < 0 || checkX >= MapData.SIZE || checkY >= MapData.SIZE) {
            return false;
        }
        int idx = checkY * MapData.SIZE + checkX;
        int t = tilemap[idx];
        if ((t & 0x80) != 0) {
            doors[t & 63].use(this);
            return true;
        }
        // elevator exit: Use facing an elevator tile (21) east or west
        // (Use() in the original WL_AGENT.C; tilemap++ flips the switch)
        if (t == 21 && elevatorok) {
            tilemap[idx] = 22;
            state = STATE_LEVELDONE;
            stateTime = 0;
            return true;
        }
        // pushable walls are marked in the info plane, not the wall plane
        if (map.things[idx] == PUSHABLETILE && pwallState == 0) {
            pushWall(checkX, checkY);
            return true;
        }
        return false;
    }

    private void pushWall(int x, int y) {
        int dir;
        int angle = playerAngle;
        if (angle < 450 || angle > 3150) {
            dir = 0; // east
        } else if (angle < 1350) {
            dir = 1; // north
        } else if (angle < 2250) {
            dir = 2; // west
        } else {
            dir = 3; // south
        }
        int nx = x + (dir == 0 ? 1 : dir == 2 ? -1 : 0);
        int ny = y + (dir == 1 ? -1 : dir == 3 ? 1 : 0);
        if (nx < 0 || ny < 0 || nx >= MapData.SIZE || ny >= MapData.SIZE) {
            return;
        }
        if (tilemap[ny * MapData.SIZE + nx] != 0) {
            return;
        }
        pwallX = x;
        pwallY = y;
        pwallDir = dir;
        pwallState = 1;
        secretCount++;
    }

    private void updatePushWall() {
        if (pwallState == 0) {
            return;
        }
        pwallState += tics;
        if (pwallState > 128) {
            int tile = tilemap[pwallY * MapData.SIZE + pwallX] & 63;
            tilemap[pwallY * MapData.SIZE + pwallX] = 0;
            int nx = pwallX + (pwallDir == 0 ? 1 : pwallDir == 2 ? -1 : 0);
            int ny = pwallY + (pwallDir == 1 ? -1 : pwallDir == 3 ? 1 : 0);
            tilemap[ny * MapData.SIZE + nx] = tile;
            pwallState = 0;
        }
    }

    private void updateDoors() {
        for (int i = 0; i < doorCount; i++) {
            doors[i].update(this);
        }
    }

    private void updateActors() {
        for (int i = 0; i < actorCount; i++) {
            actors[i].update(this);
        }
    }

    private void updateFace() {
        faceCount += tics;
        if (faceCount > 40 + (random() & 63)) {
            faceCount = 0;
            faceFrame = random() & 3;
            if (faceFrame == 3) {
                faceFrame = 1;
            }
        }
    }

    // =========================================================================
    // weapon
    // =========================================================================

    private static final int[] WEAPON_FRAMES = {5, 5, 5, 5};
    private static final int[] WEAPON_TICS = {7, 8, 6, 5};
    private static final int[] DAMAGE_FRAME = {1, 1, 1, 1};

    public void requestWeapon(int w) {
        if (w < 0 || w > 3) {
            return;
        }
        if (w > bestWeapon) {
            return;
        }
        chosenWeapon = w;
        if (attackCount == 0) {
            weapon = w;
            weaponFrame = 0;
        }
    }

    /** Cycles to the next/previous owned weapon (wraps, skips unowned). */
    public void cycleWeapon(int delta) {
        if (delta == 0) {
            return;
        }
        int w = weapon;
        for (int i = 0; i < 4; i++) {
            w += delta;
            if (w > 3) {
                w = 0;
            }
            if (w < 0) {
                w = 3;
            }
            if (w <= bestWeapon) {
                requestWeapon(w);
                return;
            }
        }
    }

    private void updateWeapon(Input in) {
        if (attackCount > 0) {
            attackCount -= tics;
            if (attackCount <= 0) {
                if (!attackFired && attackFrame >= DAMAGE_FRAME[weapon]) {
                    attackFired = true;
                    fireWeapon();
                }
                attackFrame++;
                if (attackFrame >= WEAPON_FRAMES[weapon]) {
                    attackFrame = 0;
                    attackCount = 0;
                    weaponFrame = 0;
                    if (weapon > 0 && ammo == 0) {
                        weapon = 0;
                    }
                } else {
                    weaponFrame = attackFrame;
                    attackCount = WEAPON_TICS[weapon];
                }
            }
            return;
        }
        if (in.fire) {
            if (weapon > 0 && ammo <= 0) {
                weapon = 0;
            }
            if (weapon > 0) {
                ammo--;
            }
            attackFrame = 1;
            weaponFrame = 1;
            attackCount = WEAPON_TICS[weapon];
            attackFired = false;
            if (weapon == 0) {
                fireWeapon();
                attackFired = true;
            }
        }
    }

    private void fireWeapon() {
        int range;
        int baseDamage;
        switch (weapon) {
            case 0:
                range = 0x18000;
                baseDamage = 4;
                break;
            case 1:
                range = 0x60000;
                baseDamage = 8;
                break;
            case 2:
                range = 0x70000;
                baseDamage = 8;
                break;
            default:
                range = 0x70000;
                baseDamage = 8;
                break;
        }

        int cos = Renderer.costable[playerAngle % Renderer.FINEANGLES];
        int sin = Renderer.sintable[playerAngle % Renderer.FINEANGLES];

        Actor target = null;
        long bestDistSq = Long.MAX_VALUE;
        long rangeSq = (long) range * (long) range;
        for (int i = 0; i < actorCount; i++) {
            Actor a = actors[i];
            if (!a.isShootable()) {
                continue;
            }
            int dx = a.x - playerX;
            int dy = a.y - playerY;
            long distSq = (long) dx * (long) dx + (long) dy * (long) dy;
            if (distSq > rangeSq) {
                continue;
            }
            int forward = Util.fmul(dx, cos) - Util.fmul(dy, sin);
            int lateral = Util.fmul(dx, sin) + Util.fmul(dy, cos);
            if (forward <= 0) {
                continue;
            }
            int lat = lateral < 0 ? -lateral : lateral;
            if ((long) lat * 4 > forward) {
                continue;
            }
            if (!checkLine(playerX, playerY, a.x, a.y)) {
                continue;
            }
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                target = a;
            }
        }
        if (target != null) {
            int dmg = baseDamage + (random() & 15);
            if (weapon == 0) {
                dmg = 4 + (random() & 11);
            }
            target.damage(this, dmg);
        }

        // alert nearby enemies
        for (int i = 0; i < actorCount; i++) {
            Actor a = actors[i];
            int dx = a.x - playerX;
            int dy = a.y - playerY;
            if ((long) dx * dx + (long) dy * dy < (long) 0x90000 * 0x90000) {
                a.active = true;
            }
        }
    }

    // =========================================================================
    // pickups / exit
    // =========================================================================

    private void checkPickups() {
        int tx = playerTileX();
        int ty = playerTileY();
        for (int i = 0; i < staticCount; i++) {
            StaticObj s = statics[i];
            if (s.removed || s.itemType == StaticObj.NONE) {
                continue;
            }
            if ((s.x >> 16) == tx && (s.y >> 16) == ty) {
                pickup(s);
            }
        }
    }

    private void pickup(StaticObj s) {
        switch (s.itemType) {
            case StaticObj.FOOD:
                health += 10;
                score += 100;
                break;
            case StaticObj.ALPO:
                health += 4;
                score += 100;
                break;
            case StaticObj.FIRSTAID:
                health += 25;
                score += 100;
                break;
            case StaticObj.CLIP:
            case StaticObj.CLIP2:
                ammo += 8;
                break;
            case StaticObj.MACHINEGUN:
                ammo += 6;
                if (bestWeapon < 2) {
                    bestWeapon = 2;
                    weapon = 2;
                    chosenWeapon = 2;
                }
                break;
            case StaticObj.CHAINGUN:
                ammo += 6;
                if (bestWeapon < 3) {
                    bestWeapon = 3;
                    weapon = 3;
                    chosenWeapon = 3;
                }
                break;
            case StaticObj.CROSS:
                score += 100;
                treasureCount++;
                break;
            case StaticObj.CHALICE:
                score += 500;
                treasureCount++;
                break;
            case StaticObj.BIBLE:
                score += 1000;
                treasureCount++;
                break;
            case StaticObj.CROWN:
                score += 5000;
                treasureCount++;
                break;
            case StaticObj.FULLHEAL:
                lives++;
                health = 100;
                treasureCount++;
                break;
            case StaticObj.KEY1:
                keys |= 1;
                break;
            case StaticObj.KEY2:
                keys |= 2;
                break;
            case StaticObj.GIBS:
                break;
        }
        if (health > 100) {
            health = 100;
        }
        if (ammo > 99) {
            ammo = 99;
        }
        s.removed = true;
    }

    private void checkExit() {
        // Level exit is by pressing Use at the elevator (see
        // usePressed), not by stepping onto a tile.
    }

    public int mapsPerEpisode() {
        return assets.full ? 10 : 10;
    }

    public int episodes() {
        return assets.full ? 6 : 1;
    }

    public void nextLevel() {
        if (level + 1 >= mapsPerEpisode()) {
            state = STATE_VICTORY;
            return;
        }
        level++;
        loadLevel();
        health = 100;
        ammo = 8;
        keys = 0;
    }

    public void restartLevel() {
        lives--;
        if (lives <= 0) {
            state = STATE_GAMEOVER;
            return;
        }
        health = 100;
        ammo = 8;
        keys = 0;
        weapon = 1;
        bestWeapon = 1;
        chosenWeapon = 1;
        loadLevel();
    }

    public boolean isPlaying() {
        return state == STATE_PLAYING;
    }

    public int percent(int count, int total) {
        if (total <= 0) {
            return 100;
        }
        return count * 100 / total;
    }
}
