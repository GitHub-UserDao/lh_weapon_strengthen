package dev.lhkongyu.lhweaponstrengthen.registry;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.entity.hammer.HammerSlamEntity;
import dev.lhkongyu.lhweaponstrengthen.entity.magic.HolyStrikeEntity;
import dev.lhkongyu.lhweaponstrengthen.entity.magic.LightningBoltEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class EntityRegistry {

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, LHWeaponStrengthen.MODID);

    public static final RegistryObject<EntityType<LightningBoltEntity>> LIGHTNING_BOLT =
            ENTITIES.register("lightning_bolt", () -> EntityType.Builder.<LightningBoltEntity>of(LightningBoltEntity::new, MobCategory.MISC)
                    .sized(1.0f, 18.0f)
                    .clientTrackingRange(128)
                    .build(new ResourceLocation(LHWeaponStrengthen.MODID, "lightning_bolt").toString()));

    public static final RegistryObject<EntityType<HolyStrikeEntity>> HOLY_STRIKE =
            ENTITIES.register("holy_strike", () -> EntityType.Builder.<HolyStrikeEntity>of(HolyStrikeEntity::new, MobCategory.MISC)
                    .sized(2.5F, HolyStrikeEntity.BEAM_HEIGHT)
                    .noSave()
                    .noSummon()
                    .clientTrackingRange(6)
                    .setShouldReceiveVelocityUpdates(false)
                    .build(new ResourceLocation(LHWeaponStrengthen.MODID, "holy_strike").toString()));

    public static final RegistryObject<EntityType<HammerSlamEntity>> HAMMER_SLAM =
            ENTITIES.register("hammer_slam", () -> EntityType.Builder.<HammerSlamEntity>of(HammerSlamEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .noSave()
                    .noSummon()
                    .clientTrackingRange(6)
                    .updateInterval(20)
                    .setShouldReceiveVelocityUpdates(false)
                    .build(new ResourceLocation(LHWeaponStrengthen.MODID, "hammer_slam").toString()));

    public static void register(IEventBus eventBus) {
        ENTITIES.register(eventBus);
    }
}
