package com.tvhead.client;

/** Состояние экрана одного игрока (плавные значения для анимации). */
final class TvState {
    /** 0 = экран выключен, 1 = включён. */
    float on = 1f;
    /** 0 = нет помех, 1 = полные помехи. */
    float glitch = 0f;

    long lastFrameMs = System.currentTimeMillis();
    long lastActiveMs = lastFrameMs;

    boolean init = false;
    double lx, ly, lz;
    float lyaw, lpitch;

    static float approach(float cur, float target, float step) {
        if (cur < target) return Math.min(cur + step, target);
        return Math.max(cur - step, target);
    }
}
