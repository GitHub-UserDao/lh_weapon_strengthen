package dev.lhkongyu.lhweaponstrengthen.event;

import dev.lhkongyu.lhweaponstrengthen.api.*;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.abnormal.capability.AbnormalProvider;
import dev.lhkongyu.lhweaponstrengthen.compat.IronsSpellbooksCompat;
import dev.lhkongyu.lhweaponstrengthen.config.strengthen.StrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.config.strengthen.WeaponTypeConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * register event 注册事件
 */
@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID,bus = Mod.EventBusSubscriber.Bus.FORGE)
public class RegisterEvent {

    @SubscribeEvent
    public static void setUpEntityCapabilitiesEvent(AttachCapabilitiesEvent<Entity> event){
        if (event.getObject() instanceof LivingEntity) {
            event.addCapability(new ResourceLocation(LHWeaponStrengthen.MODID, "abnormal"), new AbnormalProvider());
        }
    }

    /**
     * 同步数据包事件
     * @param event
     */
    @SubscribeEvent
    public static void onDataPackSync(final OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) {
            CoreSync.synchronization(event.getPlayer());
        } else {
            event.getPlayerList().getPlayers().forEach(CoreSync::synchronization);
        }
    }

    @Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.MOD)
    private static class ModRegisterEvent {

        @SubscribeEvent
        public static void onCommonSetup(FMLCommonSetupEvent event) {

            StrengthenConfig.load();
            WeaponTypeConfig.load();

            IronsSpellbooksCompat.register();
        }
    }

}
