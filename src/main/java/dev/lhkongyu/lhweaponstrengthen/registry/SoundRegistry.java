package dev.lhkongyu.lhweaponstrengthen.registry;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class SoundRegistry {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, LHWeaponStrengthen.MODID);

    public static final RegistryObject<SoundEvent> SOUL_CRUSH = SOUNDS.register("item.soul_crush",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(LHWeaponStrengthen.MODID, "item.soul_crush")));
    public static final RegistryObject<SoundEvent> SOUL_CRUSH_FAIL = SOUNDS.register("item.soul_crush_fail",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(LHWeaponStrengthen.MODID, "item.soul_crush_fail")));

    public static final RegistryObject<SoundEvent> PLAYER_UPGRADE = sound("player.upgrade");
    public static final RegistryObject<SoundEvent> ITEM_COATING = sound("item.coating");
    public static final RegistryObject<SoundEvent> ABNORMAL_POISON_SUSTAIN = sound("abnormal.poison_sustain");
    public static final RegistryObject<SoundEvent> ABNORMAL_BURN_SUSTAIN = sound("abnormal.burn_sustain");
    public static final RegistryObject<SoundEvent> ABNORMAL_BLACK_FLAME_SUSTAIN = sound("abnormal.black_flame_sustain");
    public static final RegistryObject<SoundEvent> ABNORMAL_SAKURA_SLASH_SUSTAIN = sound("abnormal.sakura_slash_sustain");
    public static final RegistryObject<SoundEvent> ABNORMAL_BLEED = sound("abnormal.bleed");
    public static final RegistryObject<SoundEvent> ABNORMAL_FROST = sound("abnormal.frost");

    private static RegistryObject<SoundEvent> sound(String id) {
        return SOUNDS.register(id, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(LHWeaponStrengthen.MODID, id)));
    }

    private SoundRegistry() {}

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
