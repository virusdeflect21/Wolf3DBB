package com.bbwolf;

/** An enemy. Movement and AI are a condensed port of WL_STATE.C / WL_ACT2.C. */
public class Actor {

    public static final int GUARD = 0;
    public static final int OFFICER = 1;
    public static final int MUTANT = 2;
    public static final int SS = 3;
    public static final int DOG = 4;
    public static final int BOSS = 5;

    public static final int ST_STAND = 0;
    public static final int ST_PATH = 1;
    public static final int ST_CHASE = 2;
    public static final int ST_SHOOT = 3;
    public static final int ST_PAIN = 4;
    public static final int ST_DIE = 5;
    public static final int ST_DEAD = 6;

    public int type;
    public int x;
    public int y;
    public int dir;           // 0 east, 1 north, 2 west, 3 south
    public int health;
    public int state = ST_STAND;
    public int stateTime;
    public int animFrame;
    public int animCount;
    public int walkGroup;
    public int shootStep;
    public boolean active;
    public boolean seePlayer;
    public boolean dropped;
    public int dropItem = StaticObj.NONE;
    public int dieFrame;
    public int chaseTime;

    public Actor(int type, int tilex, int tiley, int dir, int health) {
        this.type = type;
        this.x = (tilex << 16) + 0x8000;
        this.y = (tiley << 16) + 0x8000;
        this.dir = dir;
        this.health = health;
        this.stateTime = 0;
    }

    public boolean isDead() {
        return state == ST_DEAD;
    }

    public boolean isShootable() {
        return state != ST_DEAD;
    }

    public int chaseSpeed() {
        switch (type) {
            case OFFICER:
                return 2048;
            case DOG:
                return 3000;
            case MUTANT:
                return 2048;
            case BOSS:
                return 1536;
            default:
                return 1536;
        }
    }

    public int hitPointsFor(int difficulty) {
        switch (type) {
            case GUARD:
                return 25;
            case OFFICER:
                return 50;
            case SS:
                return 100;
            case DOG:
                return 1;
            case MUTANT:
                return difficulty == 0 ? 45 : difficulty == 3 ? 65 : 55;
            case BOSS:
                return difficulty == 0 ? 850 : difficulty == 1 ? 950 : difficulty == 2 ? 1050 : 1200;
        }
        return 25;
    }

    public int dropForType() {
        switch (type) {
            case OFFICER:
                return StaticObj.CLIP;
            case SS:
                return StaticObj.MACHINEGUN;
            case MUTANT:
                return StaticObj.CHAINGUN;
            case BOSS:
                return StaticObj.CHAINGUN;
            default:
                return StaticObj.NONE;
        }
    }

    // =========================================================================
    // sprites
    // =========================================================================

    public int standBase() {
        switch (type) {
            case GUARD:
                return Sprites.SPR_GRD_S_1;
            case OFFICER:
                return Sprites.SPR_OFC_S_1;
            case SS:
                return Sprites.SPR_SS_S_1;
            case MUTANT:
                return Sprites.SPR_MUT_S_1;
            case DOG:
                return Sprites.SPR_DOG_W1_1;
            case BOSS:
                return Sprites.SPR_BOSS_W1;
        }
        return Sprites.SPR_GRD_S_1;
    }

    public int walkBase(int group) {
        switch (type) {
            case GUARD:
                switch (group) {
                    case 0: return Sprites.SPR_GRD_W1_1;
                    case 1: return Sprites.SPR_GRD_W2_1;
                    case 2: return Sprites.SPR_GRD_W3_1;
                    default: return Sprites.SPR_GRD_W4_1;
                }
            case OFFICER:
                switch (group) {
                    case 0: return Sprites.SPR_OFC_W1_1;
                    case 1: return Sprites.SPR_OFC_W2_1;
                    case 2: return Sprites.SPR_OFC_W3_1;
                    default: return Sprites.SPR_OFC_W4_1;
                }
            case SS:
                switch (group) {
                    case 0: return Sprites.SPR_SS_W1_1;
                    case 1: return Sprites.SPR_SS_W2_1;
                    case 2: return Sprites.SPR_SS_W3_1;
                    default: return Sprites.SPR_SS_W4_1;
                }
            case MUTANT:
                switch (group) {
                    case 0: return Sprites.SPR_MUT_W1_1;
                    case 1: return Sprites.SPR_MUT_W2_1;
                    case 2: return Sprites.SPR_MUT_W3_1;
                    default: return Sprites.SPR_MUT_W4_1;
                }
            case DOG:
                switch (group) {
                    case 0: return Sprites.SPR_DOG_W1_1;
                    case 1: return Sprites.SPR_DOG_W2_1;
                    case 2: return Sprites.SPR_DOG_W3_1;
                    default: return Sprites.SPR_DOG_W4_1;
                }
            case BOSS:
                switch (group) {
                    case 0: return Sprites.SPR_BOSS_W1;
                    case 1: return Sprites.SPR_BOSS_W2;
                    case 2: return Sprites.SPR_BOSS_W3;
                    default: return Sprites.SPR_BOSS_W4;
                }
        }
        return Sprites.SPR_GRD_W1_1;
    }

    public int shootBase() {
        switch (type) {
            case GUARD:
                return Sprites.SPR_GRD_SHOOT1;
            case OFFICER:
                return Sprites.SPR_OFC_SHOOT1;
            case SS:
                return Sprites.SPR_SS_SHOOT1;
            case MUTANT:
                return Sprites.SPR_MUT_SHOOT1;
            case BOSS:
                return Sprites.SPR_BOSS_SHOOT1;
        }
        return Sprites.SPR_GRD_SHOOT1;
    }

    public int painBase() {
        switch (type) {
            case GUARD:
                return Sprites.SPR_GRD_PAIN_1;
            case OFFICER:
                return Sprites.SPR_OFC_PAIN_1;
            case SS:
                return Sprites.SPR_SS_PAIN_1;
            case MUTANT:
                return Sprites.SPR_MUT_PAIN_1;
            case BOSS:
                return Sprites.SPR_BOSS_DIE1;
        }
        return Sprites.SPR_GRD_PAIN_1;
    }

    public int dieBase() {
        switch (type) {
            case GUARD:
                return Sprites.SPR_GRD_DIE_1;
            case OFFICER:
                return Sprites.SPR_OFC_DIE_1;
            case SS:
                return Sprites.SPR_SS_DIE_1;
            case MUTANT:
                return Sprites.SPR_MUT_DIE_1;
            case DOG:
                return Sprites.SPR_DOG_DIE_1;
            case BOSS:
                return Sprites.SPR_BOSS_DIE1;
        }
        return Sprites.SPR_GRD_DIE_1;
    }

    public int dieFrames() {
        switch (type) {
            case DOG:
                return 3;
            case BOSS:
                return 3;
            default:
                return 4;
        }
    }

    public int deadSprite() {
        switch (type) {
            case GUARD:
                return Sprites.SPR_GRD_DEAD;
            case OFFICER:
                return Sprites.SPR_OFC_DEAD;
            case SS:
                return Sprites.SPR_SS_DEAD;
            case MUTANT:
                return Sprites.SPR_MUT_DEAD;
            case DOG:
                return Sprites.SPR_DOG_DEAD;
            case BOSS:
                return Sprites.SPR_BOSS_DEAD;
        }
        return Sprites.SPR_GRD_DEAD;
    }

    public int rotations() {
        return type == BOSS ? 4 : 8;
    }

    /** Frame within an 8-way (or 4-way) rotation block, matching CalcRotate(). */
    public int rotationFrame(int playerAngle, int screenX) {
        int viewAngleDeg = playerAngle / 10 + (160 - screenX) / 8;
        int facingDeg = dir * 90;
        int angle = viewAngleDeg - 180 - facingDeg + 22;
        while (angle < 0) {
            angle += 360;
        }
        while (angle >= 360) {
            angle -= 360;
        }
        int rot = angle / 45;              // 0..7
        return rotations() == 4 ? (rot >> 1) : rot;
    }

    public int sprite(int rot) {
        switch (state) {
            case ST_STAND:
                return standBase() + rot;
            case ST_PATH:
            case ST_CHASE:
                return walkBase(walkGroup) + rot;
            case ST_SHOOT:
                return shootBase() + (shootStep < 3 ? shootStep : 2);
            case ST_PAIN:
                return painBase() + (animFrame & 1);
            case ST_DIE:
                return dieBase() + dieFrame;
            case ST_DEAD:
                return deadSprite();
        }
        return standBase() + rot;
    }

    // =========================================================================
    // AI
    // =========================================================================

    public void update(Game g) {
        if (state == ST_DEAD) {
            return;
        }
        if (stateTime > 0) {
            stateTime -= g.tics;
        }

        switch (state) {
            case ST_DIE:
                if (stateTime <= 0) {
                    dieFrame++;
                    if (dieFrame >= dieFrames()) {
                        state = ST_DEAD;
                    } else {
                        stateTime = 6;
                    }
                }
                return;
            case ST_PAIN:
                if (stateTime <= 0) {
                    state = ST_CHASE;
                }
                return;
            case ST_SHOOT:
                if (stateTime <= 0) {
                    shootStep++;
                    if (shootStep >= 3) {
                        g.actorShoot(this);
                        state = ST_CHASE;
                        stateTime = 10;
                    } else {
                        stateTime = 12;
                    }
                }
                return;
        }

        // vision, rechecked every 4th tic per actor (staggered by
        // position): line-of-sight sampling was a major tic cost on
        // the phone, and a <=4-tic delay in spotting is imperceptible
        if (((g.timeCount + ((x >> 13) ^ (y >> 13))) & 3) == 0) {
            seePlayer = g.checkLine(x, y, g.playerX, g.playerY);
        }
        boolean see = seePlayer;
        if (see) {
            active = true;
            chaseTime = 350;
        }

        if (!active) {
            // idle / patrol animation
            animCount += g.tics;
            if (animCount > 20) {
                animCount = 0;
                walkGroup = (walkGroup + 1) & 3;
            }
            return;
        }

        if (!see) {
            chaseTime -= g.tics;
            if (chaseTime <= 0) {
                active = false;
                state = ST_STAND;
                return;
            }
        }

        int dx = g.playerX - x;
        int dy = g.playerY - y;
        long shootRange = type == DOG ? 0xC000 : 0x38000;
        boolean inShootRange = (long) dx * (long) dx + (long) dy * (long) dy
                < shootRange * shootRange;

        if (see && inShootRange && state != ST_SHOOT) {
            int chance = 8 * g.tics;
            if ((g.random() & 255) < chance) {
                state = ST_SHOOT;
                shootStep = 0;
                stateTime = 8;
                return;
            }
        }

        // choose direction towards the player
        int adx = dx < 0 ? -dx : dx;
        int ady = dy < 0 ? -dy : dy;
        int wantX = dx < 0 ? 2 : 0;
        int wantY = dy < 0 ? 1 : 3;

        if (adx > ady) {
            dir = wantX;
            if (!g.tryMoveActor(this, dir)) {
                dir = wantY;
                g.tryMoveActor(this, dir);
            }
        } else {
            dir = wantY;
            if (!g.tryMoveActor(this, dir)) {
                dir = wantX;
                g.tryMoveActor(this, dir);
            }
        }

        animCount += g.tics;
        if (animCount > 5) {
            animCount = 0;
            walkGroup = (walkGroup + 1) & 3;
        }
        state = ST_CHASE;
    }

    /** Returns true if the hit killed the actor. */
    public boolean damage(Game g, int points) {
        if (state == ST_DEAD || state == ST_DIE) {
            return false;
        }
        health -= points;
        if (health <= 0) {
            state = ST_DIE;
            dieFrame = 0;
            stateTime = 5;
            if (!dropped) {
                dropped = true;
                g.dropItem(this);
            }
            g.killCount++;
            return true;
        }
        // pain chance
        if ((g.random() & 255) < 64) {
            state = ST_PAIN;
            animFrame = g.random() & 1;
            stateTime = 8;
        }
        active = true;
        return false;
    }
}
