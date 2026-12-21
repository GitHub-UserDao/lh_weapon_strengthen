package dev.lhkongyu.lhweaponstrengthen.abnormal;

import java.util.UUID;

public class AbnormalData {
    private final AbnormalType type;

    public AbnormalData(AbnormalType type) {
        this.type = type;
    }

    private static final int FATIGUE_DECAY_TICKS = 6 * 20;
    private static final float[] BUILDUP_EFFICIENCY = {1.0F, 0.75F, 0.5F, 0.35F, 0.2F, 0.1F};

    private int fatigueStacks;
    private long nextFatigueDecayTick;

    public float buildup;

    public int maxBuildup;

    public boolean active;

    public UUID lastAttacker;

    public long lastAttackTime;
    public long activeUntilTick;
    public long nextDamageTick;
    public double lastAttackDamage;

    // 仅控制客户端显示，不能修改伤害事件使用的状态标记。
    private static long clientOrder;
    long lastGainOrder;
    public long lastTriggerMillis = Long.MIN_VALUE;
    long lastEndMillis = Long.MIN_VALUE;
    boolean iconActive;
    long nextSoundTick;
    private long fadeStartMillis;
    private float fadeFrom;

    public boolean triggeredWithin(long now, long duration) {
        return lastTriggerMillis != Long.MIN_VALUE && now >= lastTriggerMillis && now - lastTriggerMillis < duration;
    }

    // 即使触发异常时已耗尽累积值，客户端仍能从快照中读取触发标记。
    public void syncClient(int max, float amount, long until, boolean triggered, long now) {
        boolean wasActive = iconActive;
        // 全量快照包含所有异常，累积值衰减或重复同步时不要切换当前显示的异常。
        // 用序号区分客户端在同一毫秒内收到的多次命中。
        if (triggered || amount > 0 && amount > buildup || until > activeUntilTick) {
            lastGainOrder = ++clientOrder;
        }
        if (triggered) {
            lastTriggerMillis = now;
            lastEndMillis = Long.MIN_VALUE;
        }
        iconActive = until > 0 || ((triggered || wasActive) && amount > 0);
        if ((triggered || wasActive) && !iconActive) lastEndMillis = now;

        if (amount != buildup || max != maxBuildup || triggered) {
            fadeFrom = triggered ? 1.0F : remainingFraction(now);
            fadeStartMillis = now;
        }
        maxBuildup = max;
        buildup = amount;
        activeUntilTick = until;
    }

    float buildupFraction() {
        if (maxBuildup <= 0 || !Float.isFinite(buildup)) return 0.0F;
        return Math.max(0.0F, Math.min(1.0F, buildup / maxBuildup));
    }

    float barProgress(long gameTick, float partialTick) {
        if (activeUntilTick <= 0) return buildupFraction();
        float remaining = activeUntilTick - gameTick - partialTick;
        return Math.max(0.0F, Math.min(1.0F, remaining / type.durationTicks));
    }

    // 在服务端两次更新之间，平滑显示冰霜和中毒剩余时间的变化。
    float remainingFraction(long now) {
        float t = Math.max(0.0F, Math.min(1.0F, (now - fadeStartMillis) / 200.0F));
        return fadeFrom + (buildupFraction() - fadeFrom) * t;
    }

    public float applyFatigue(float buildup, long now) {
        decayFatigue(now);
        return buildup * BUILDUP_EFFICIENCY[fatigueStacks];
    }

    public void onBuildupTriggered(long now) {
        decayFatigue(now);
        fatigueStacks = Math.min(fatigueStacks + 1, BUILDUP_EFFICIENCY.length - 1);
        nextFatigueDecayTick = now + FATIGUE_DECAY_TICKS;
    }

    private void decayFatigue(long now) {
        if (fatigueStacks == 0 || now < nextFatigueDecayTick) return;
        long elapsedIntervals = 1 + (now - nextFatigueDecayTick) / FATIGUE_DECAY_TICKS;
        int lostStacks = (int) Math.min(fatigueStacks, elapsedIntervals);
        fatigueStacks -= lostStacks;
        nextFatigueDecayTick += (long) lostStacks * FATIGUE_DECAY_TICKS;
    }

    public void startTimedDamage(long now) {
        active = true;
        buildup = 0;
        activeUntilTick = now + type.durationTicks;
        nextDamageTick = now + type.intervalTicks;
    }

    public boolean refreshTimedDamage(long now) {
        if (!active || activeUntilTick < now) return false;
        activeUntilTick = now + type.durationTicks;
        return true;
    }

    public boolean takeDamageTick(long now) {
        if (!active || now > activeUntilTick || now < nextDamageTick) return false;
        nextDamageTick = now + type.intervalTicks;
        return true;
    }
}
