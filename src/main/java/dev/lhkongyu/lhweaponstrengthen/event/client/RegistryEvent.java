package dev.lhkongyu.lhweaponstrengthen.event.client;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalBarRenderer;
import dev.lhkongyu.lhweaponstrengthen.abnormal.PlayerAbnormalHud;
import dev.lhkongyu.lhweaponstrengthen.client.particle.bleed.BleedGroundParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.bleed.BleedParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.bleed.BloodFlameParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.common.BlastWaveParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.common.ElementParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.common.GradientParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.common.PhotonParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.common.SlashParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.dark.DarkBlockFireParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.dark.DarkFireParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.dark.DarkFrostParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.dark.DarkHolyParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.dark.DarkParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.dark.DarkSoulParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.fire.BladeBlockFireParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.fire.BladeFireParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.fire.BlockFireParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.fire.ColdFireParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.fire.FireBottomParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.fire.FireParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.holy.HolyParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.ice.FrostParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.ice.SnowFlakeParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.lightning.LightningBranchParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.lightning.LightningParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.lightning.LightningArcParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.lightning.RandomLightningArcParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.poison.PoisonParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.poison.PoisonSpewParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.soul.RotatingSoulParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.soul.SoulParticle;
import dev.lhkongyu.lhweaponstrengthen.client.particle.soul.FastSoulParticle;
import dev.lhkongyu.lhweaponstrengthen.entity.renderer.HammerSlamRenderer;
import dev.lhkongyu.lhweaponstrengthen.entity.renderer.HolyStrikeRenderer;
import dev.lhkongyu.lhweaponstrengthen.entity.renderer.LightningBoltRenderer;
import dev.lhkongyu.lhweaponstrengthen.registry.EntityRegistry;
import dev.lhkongyu.lhweaponstrengthen.registry.ParticleRegistry;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class RegistryEvent {

    /**
     * 粒子注册
     * @param event
     */
    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ParticleRegistry.SOUL_PARTICLE.get(), SoulParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.FAST_SOUL.get(), FastSoulParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.ROTATING_SOUL_PARTICLE.get(), RotatingSoulParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.FIRE_PARTICLE.get(), FireParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.COLD_FIRE_PARTICLE.get(), ColdFireParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.FIRE_BOTTOM_PARTICLE.get(), FireBottomParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.BLOCK_FIRE.get(), BlockFireParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.BLOOD_FLAME.get(), BloodFlameParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.FROST.get(), FrostParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.HOLY.get(), HolyParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.LIGHTNING_BRANCH.get(), LightningBranchParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.POISON_SPEW.get(), PoisonSpewParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.DARK_FROST.get(), DarkFrostParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.DARK_HOLY.get(), DarkHolyParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.DARK_SOUL.get(), DarkSoulParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.DARK_FIRE.get(), DarkFireParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.DARK_BLOCK_FIRE.get(), DarkBlockFireParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.BLADE_FIRE.get(), BladeFireParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.BLADE_BLOCK_FIRE.get(), BladeBlockFireParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.BLEED.get(), BleedParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.BLEED_GROUND.get(), BleedGroundParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.PHOTON.get(), PhotonParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.LIGHTNING.get(), LightningParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.LIGHTNING_ARC.get(), LightningArcParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.RANDOM_LIGHTNING_ARC.get(), RandomLightningArcParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.POISON.get(), PoisonParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.DARK.get(), DarkParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.SNOW_FLAKE.get(), SnowFlakeParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.BLAST_WAVE.get(), BlastWaveParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.ELEMENT.get(), ElementParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.CRITICAL_HIT.get(), sprites -> new GradientParticle.Provider(sprites, 8));
        event.registerSpriteSet(ParticleRegistry.SLASH.get(), sprites -> new SlashParticle.Provider(sprites, 4));
        event.registerSpriteSet(ParticleRegistry.DIAGONAL_SLASH.get(), sprites -> new SlashParticle.Provider(sprites, 8));
        event.registerSpriteSet(ParticleRegistry.SAKURA_SLASH.get(), sprites -> new SlashParticle.Provider(sprites, 4, true));
        event.registerSpecial(ParticleRegistry.SAKURA_PETALS.get(), (option, level, x, y, z, dx, dy, dz) -> {
            SlashParticle.spawnPetals(level, x, y, z);
            return null;
        });
    }

    /**
     * 实体注册
     * @param event
     */
    @SubscribeEvent
    public static void rendererRegister(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EntityRegistry.LIGHTNING_BOLT.get(), LightningBoltRenderer::new);
        event.registerEntityRenderer(EntityRegistry.HOLY_STRIKE.get(), HolyStrikeRenderer::new);
        event.registerEntityRenderer(EntityRegistry.HAMMER_SLAM.get(), HammerSlamRenderer::new);
    }

    @SubscribeEvent
    public static void registerGuiOverlays(RegisterGuiOverlaysEvent event) {
        // 在这里注册到右下角（HUD 之上）
        event.registerAboveAll("abnormal_player", new PlayerAbnormalHud());
        event.registerAboveAll("abnormal_target", new AbnormalBarRenderer());
    }
}
