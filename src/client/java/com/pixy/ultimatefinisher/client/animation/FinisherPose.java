package com.pixy.ultimatefinisher.client.animation;

/** Rotations in radians for six parts: HEAD, BODY, LARM, RARM, LLEG, RLEG; each {x, y, z}. */
public final class FinisherPose {
    public static final int HEAD = 0, BODY = 1, LARM = 2, RARM = 3, LLEG = 4, RLEG = 5;

    public final float[][] r = new float[6][3];
    public float weight = 1f;

    static float[][] kf(float... v) {
        float[][] k = new float[6][3];
        for (int i = 0; i < 18; i++) k[i / 3][i % 3] = v[i];
        return k;
    }

    // NOTE: right arm zRot > 0 = outward. If arms look mirrored in-game, flip the sign of the z values on both arms.
    static final float[][] NEUTRAL = kf(0,0,0, 0,0,0, 0,0,0, 0,0,0, 0,0,0, 0,0,0);
    static final float[][] POWER   = kf(-.35f,0,0,  -.12f,0,0,  -.4f,0,-1.35f,  -.4f,0,1.35f,  0,0,-.2f,  0,0,.2f);
    static final float[][] ARRIVAL = kf(.25f,0,0,   .35f,0,0,   -1.2f,0,-.2f,   1.1f,0,.2f,    -.5f,0,-.05f, .45f,0,.05f);
    static final float[][] STRIKE  = kf(.15f,-.4f,0, .4f,-.6f,0, .6f,0,-.4f,    -2.5f,-.3f,.1f, -.7f,0,-.05f, .6f,0,.05f);
    static final float[][] IMPACT  = kf(.3f,-.5f,0,  .5f,-.75f,0, .8f,0,-.6f,   -1.65f,-.2f,.1f, -.75f,0,-.05f, .65f,0,.05f);
    static final float[][] FINAL   = kf(-.2f,0,0,    0,0,0,      -.1f,0,-.5f,   -.1f,0,.5f,    0,0,-.08f,    0,0,.08f);
    static final float[][] DEFEAT  = kf(-.8f,0,0,    -.7f,0,0,   -.6f,0,-1.5f,  -.6f,0,1.5f,   .5f,0,-.15f,   .3f,0,.15f);

    static final float[][][] FROM = {NEUTRAL, POWER, ARRIVAL, STRIKE, IMPACT};
    static final float[][][] TO   = {POWER, ARRIVAL, STRIKE, IMPACT, FINAL};

    static float ease(float t) { return t * t * (3 - 2 * t); }

    void blend(float[][] a, float[][] b, float t) {
        float e = ease(t);
        for (int i = 0; i < 6; i++) for (int j = 0; j < 3; j++) r[i][j] = a[i][j] + (b[i][j] - a[i][j]) * e;
    }
}
