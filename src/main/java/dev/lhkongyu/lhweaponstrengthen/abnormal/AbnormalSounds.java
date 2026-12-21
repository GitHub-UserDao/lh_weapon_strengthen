package dev.lhkongyu.lhweaponstrengthen.abnormal;

import dev.lhkongyu.lhweaponstrengthen.abnormal.capability.IAbnormalCapability;
import dev.lhkongyu.lhweaponstrengthen.registry.SoundRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nullable;

/** 使用现有异常快照驱动音效，不改变伤害和同步频率。 */
@OnlyIn(Dist.CLIENT)
public final class AbnormalSounds {
    private AbnormalSounds() {}

    public static void onSync(LivingEntity target, IAbnormalCapability cap, @Nullable AbnormalType triggered) {
        if (target.isSilent()) return;
        if (triggered == AbnormalType.BLEED || triggered == AbnormalType.FROST) {
            var sound = triggered == AbnormalType.BLEED ? SoundRegistry.ABNORMAL_BLEED : SoundRegistry.ABNORMAL_FROST;
            target.level().playLocalSound(target.getX(), target.getY(), target.getZ(),
                    sound.get(), target.getSoundSource(), 0.75F, 1F, false);
        }
        if (!target.isAlive()) return;
        if (triggered != null && triggered.hasTimedDamage()) {
            var data = cap.get(triggered);
            var manager = Minecraft.getInstance().getSoundManager();
            switch (triggered) {
                case BURN -> manager.play(new TimedSound(target, data, SoundRegistry.ABNORMAL_BURN_SUSTAIN.get(), 0.68F, triggered));
                case BLACK_FLAME -> manager.play(new TimedSound(target, data, SoundRegistry.ABNORMAL_BLACK_FLAME_SUSTAIN.get(), 0.70F, triggered));
                case SAKURA_SLASH -> manager.play(new TimedSound(target, data, SoundRegistry.ABNORMAL_SAKURA_SLASH_SUSTAIN.get(), 0.72F, triggered));
            }
        }

        // 中毒持续 25 秒，每 4 秒播放一次，剩余不足 2 秒时不再起播。
        long now = target.level().getGameTime();
        AbnormalData poison = cap.get(AbnormalType.POISON);
        if (poison.iconActive && poison.buildupFraction() >= 2F / 25F
                && (triggered == AbnormalType.POISON || now >= poison.nextSoundTick)) {
            poison.nextSoundTick = now + 80;
            Minecraft.getInstance().getSoundManager().play(new EntityBoundSoundInstance(
                    SoundRegistry.ABNORMAL_POISON_SUSTAIN.get(), target.getSoundSource(),
                    0.38F, 1F, target, target.getRandom().nextLong()));
        }
    }

    /** 仅黑焰续时循环。樱花最后一刀出手后允许风声自然消散。 */
    private static final class TimedSound extends EntityBoundSoundInstance {
        private final LivingEntity target;
        private final AbnormalData data;
        private final long finalSlashTick;

        TimedSound(LivingEntity target, AbnormalData data, SoundEvent sound, float volume, AbnormalType type) {
            super(sound, target.getSoundSource(), volume, 1F, target, target.getRandom().nextLong());
            this.target = target;
            this.data = data;
            this.looping = type == AbnormalType.BLACK_FLAME;
            this.finalSlashTick = type == AbnormalType.SAKURA_SLASH
                    ? data.activeUntilTick - type.intervalTicks : Long.MAX_VALUE;
        }

        @Override
        public void tick() {
            super.tick();
            long now = target.level().getGameTime();
            if (!target.isAlive() || target.isSilent() || (now >= data.activeUntilTick && now < finalSlashTick)) {
                stop();
            }
        }
    }
}
