package dev.lhkongyu.lhweaponstrengthen.abnormal;

public enum AbnormalType {

    BLEED,
    FROST,
    POISON,
    BURN(100, 5),
    BLACK_FLAME(40, 2),
    SAKURA_SLASH(40, 2);

    final int durationTicks;
    final int intervalTicks;

    AbnormalType() {
        this(0, 0);
    }

    AbnormalType(int durationTicks, int intervalTicks) {
        this.durationTicks = durationTicks;
        this.intervalTicks = intervalTicks;
    }

    public boolean hasTimedDamage() {
        return durationTicks > 0;
    }

    public float damagePerPulse(float targetMaxHealth, double attackerPower) {
        return switch (this) {
            case BURN -> AbnormalTool.burnDamagePerPulse(attackerPower);
            case BLACK_FLAME -> AbnormalTool.blackFlameDamagePerPulse(targetMaxHealth);
            case SAKURA_SLASH -> AbnormalTool.sakuraSlashDamagePerPulse(attackerPower);
            default -> throw new IllegalStateException("No timed damage for " + this);
        };
    }
}
