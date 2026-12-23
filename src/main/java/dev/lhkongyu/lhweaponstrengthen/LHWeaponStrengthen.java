package dev.lhkongyu.lhweaponstrengthen;

import dev.lhkongyu.lhweaponstrengthen.api.*;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.logging.LogUtils;
import dev.lhkongyu.lhweaponstrengthen.abnormal.sync.AbnormalNetwork;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhweaponstrengthen.client.screen.weaponPodium.WeaponPodiumScreen;
import dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.config.editor.ForgeTomlConfigEditor;
import net.minecraftforge.fml.loading.FMLPaths;
import dev.lhkongyu.lhweaponstrengthen.generator.RegistryDataGenerator;
import dev.lhkongyu.lhweaponstrengthen.registry.*;
import dev.lhkongyu.lhweaponstrengthen.packet.PlayerChannel;
import dev.lhkongyu.lhweaponstrengthen.client.shaders.LHInternalShaders;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

@Mod(LHWeaponStrengthen.MODID)
@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class LHWeaponStrengthen
{
    public static final String MODID = "lhweaponstrengthen";
    public static final Logger LOGGER = LogUtils.getLogger();

    public LHWeaponStrengthen()
    {
        ForgeTomlConfigEditor.migrateLootSettings(FMLPaths.CONFIGDIR.get());
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, LHWeaponStrengthenConfig.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, LHWeaponStrengthenConfig.CLIENT_SPEC);
        PlayerChannel.register();
        ConfigModules.register(MODID, "itemGroup.lhweaponstrengthen.items", dev.lhkongyu.lhweaponstrengthen.config.editor.ConfigEditorService::open);
        AbnormalNetwork.register();
        LHWeaponStrengthenAttributes.register();

        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.addListener(LHWeaponStrengthenAttributes::registerPlayerAttribute);
        ItemsRegistry.register(bus);
        BlockRegistry.register(bus);
        MenuRegistry.register(bus);
        EnchantmentRegistry.register(bus);
        TabsRegistry.register(bus);
        EntityRegistry.register(bus);
        ParticleRegistry.register(bus);
        SoundRegistry.register(bus);
        LootRegistry.registerModifiers(bus);

        bus.addListener(this::registerShaders);
        bus.addListener(this::clientSetup);
    }

    private void registerShaders(final RegisterShadersEvent e) {
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), new ResourceLocation(MODID, "rendertype_magic"), DefaultVertexFormat.NEW_ENTITY), LHInternalShaders::setRenderTypeMagic);
            e.registerShader(new ShaderInstance(e.getResourceProvider(), new ResourceLocation(MODID, "rendertype_item_outline"), DefaultVertexFormat.NEW_ENTITY), LHInternalShaders::setRenderTypeItemOutline);
            e.registerShader(new ShaderInstance(e.getResourceProvider(), new ResourceLocation(MODID, "gui_dust_border"),
                    DefaultVertexFormat.POSITION_COLOR_TEX), LHInternalShaders::setGuiDustBorder);
            e.registerShader(new ShaderInstance(e.getResourceProvider(), new ResourceLocation(MODID, "rendertype_powder"),
                    DefaultVertexFormat.NEW_ENTITY), LHInternalShaders::setPowder);
            e.registerShader(new ShaderInstance(e.getResourceProvider(), new ResourceLocation(MODID, "powder_rim_mask"),
                    DefaultVertexFormat.POSITION_TEX), LHInternalShaders::setPowderMask);
            e.registerShader(new ShaderInstance(e.getResourceProvider(), new ResourceLocation(MODID, "powder_rim_distance"),
                    DefaultVertexFormat.POSITION), LHInternalShaders::setPowderDistance);
            e.registerShader(new ShaderInstance(e.getResourceProvider(), new ResourceLocation(MODID, "powder_rim"),
                    DefaultVertexFormat.POSITION), LHInternalShaders::setPowderRim);
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = event.getGenerator().getPackOutput();
        CompletableFuture<HolderLookup.Provider> provider = event.getLookupProvider();
        ExistingFileHelper helper = event.getExistingFileHelper();

        RegistryDataGenerator.addProviders(event.includeServer(), generator, output, provider, helper);
    }

    @SuppressWarnings("removal")
    private void clientSetup(final FMLClientSetupEvent e) {
        MenuScreens.register(MenuRegistry.WEAPON_PODIUM_MENU.get(), WeaponPodiumScreen::new);
    }
}
