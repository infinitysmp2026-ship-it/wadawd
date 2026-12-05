package com.pixy.ultimatefinisher.animation;

/** Shared (server + client) timing so both sides agree on phases. All values in ticks. */
public final class FinisherTimeline {
    public enum Phase { POWER_UP, ARRIVAL, STRIKE, IMPACT, FINAL, DONE }

    public final int total, teleportTick, arrivalEnd, impactTick, impactEnd;

    public FinisherTimeline(int totalTicks) {
        this.total = Math.max(20, totalTicks);
        this.teleportTick = Math.max(2, Math.round(total * 0.14f));
        this.arrivalEnd = Math.round(total * 0.30f);
        this.impactTick = Math.round(total * 0.55f);
        this.impactEnd = impactTick + 3;
    }

    public Phase phaseAt(float t) {
        if (t < teleportTick) return Phase.POWER_UP;
        if (t < arrivalEnd) return Phase.ARRIVAL;
        if (t < impactTick) return Phase.STRIKE;
        if (t < impactEnd) return Phase.IMPACT;
        if (t <= total) return Phase.FINAL;
        return Phase.DONE;
    }

    public float phaseStart(Phase p) {
        return switch (p) {
            case POWER_UP -> 0; case ARRIVAL -> teleportTick; case STRIKE -> arrivalEnd;
            case IMPACT -> impactTick; case FINAL -> impactEnd; case DONE -> total;
        };
    }

    public float phaseEnd(Phase p) {
        return switch (p) {
            case POWER_UP -> teleportTick; case ARRIVAL -> arrivalEnd; case STRIKE -> impactTick;
            case IMPACT -> impactEnd; case FINAL, DONE -> total;
        };
    }

    /** 0..1 progress inside the phase containing t. */
    public float progress(float t) {
        Phase p = phaseAt(t);
        float s = phaseStart(p), e = phaseEnd(p);
        return e <= s ? 1f : Math.min(1f, Math.max(0f, (t - s) / (e - s)));
    }
}
