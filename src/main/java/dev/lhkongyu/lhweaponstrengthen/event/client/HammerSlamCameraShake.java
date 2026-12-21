package dev.lhkongyu.lhweaponstrengthen.event.client;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.entity.hammer.HammerSlamEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID, value = Dist.CLIENT)
public final class HammerSlamCameraShake {
    private static final int DURATION_TICKS = 8;
    private static final float RADIUS = 12.0F;
    private static final List<HammerSlamEntity> WAVES = new ArrayList<>();

    private HammerSlamCameraShake() {}

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof HammerSlamEntity wave) WAVES.add(wave);
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) WAVES.removeIf(wave -> wave.level() == event.getLevel());
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (WAVES.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        WAVES.removeIf(wave -> wave.isRemoved() || wave.level() != minecraft.level || wave.tickCount >= DURATION_TICKS);

        float motionScale = minecraft.options.damageTiltStrength().get().floatValue();
        if (WAVES.isEmpty() || motionScale <= 0) return;

        float pitch = 0.0F;
        float roll = 0.0F;
        for (HammerSlamEntity wave : WAVES) {
            double distanceSquared = wave.distanceToSqr(event.getCamera().getPosition());
            if (distanceSquared >= RADIUS * RADIUS) continue;

            float age = wave.tickCount + (float) event.getPartialTick();
            float fade = Math.max(0.0F, 1.0F - age / DURATION_TICKS);
            float strength = fade * fade * (1.0F - (float) Math.sqrt(distanceSquared) / RADIUS);
            pitch += Mth.cos(age * 3.0F) * 3.6F * strength;
            roll += Mth.sin(age * 2.8F) * 2.0F * strength;
        }
        event.setPitch(event.getPitch() + Mth.clamp(pitch, -3.6F, 3.6F) * motionScale);
        event.setRoll(event.getRoll() + Mth.clamp(roll, -2.0F, 2.0F) * motionScale);
    }
}
