package dev.lhkongyu.lhweaponstrengthen.event.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.client.render.DustCoatingAnimation;
import dev.lhkongyu.lhweaponstrengthen.data.ClientData;
import dev.lhkongyu.lhweaponstrengthen.config.strengthen.StrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.items.skill.WeaponSkillItem;
import dev.lhkongyu.lhweaponstrengthen.packet.PlayerChannel;
import dev.lhkongyu.lhweaponstrengthen.packet.WeaponSkillRequest;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientEvents {
    private static final KeyMapping WEAPON_SKILL_KEY =
            new KeyMapping(WeaponSkillItem.KEY_ID, KeyConflictContext.IN_GAME,
                    InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_RIGHT, "key.categories." + LHWeaponStrengthen.MODID);

    @SubscribeEvent
    public static void registerKeyMappingsEvent(RegisterKeyMappingsEvent event) {
        event.register(WEAPON_SKILL_KEY);
    }

    @Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID, value = Dist.CLIENT)
    private static class InputEvents {
        private static WeaponSkillRequest pendingSkill;
        @SubscribeEvent
        public static void onDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
            pendingSkill = null;
            ClientData.setWeaponTypes(null);
            StrengthenConfig.setClientSnapshot(null);
            ClientData.resetEquipment(null);
        }
        @SubscribeEvent
        public static void onWeaponSkillKey(InputEvent.Key event) {
            if (event.getAction() == GLFW.GLFW_PRESS) {
                queueWeaponSkill(InputConstants.getKey(event.getKey(), event.getScanCode()));
            }
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public static void onWeaponSkillMouse(InputEvent.MouseButton.Pre event) {
            if (event.getAction() == GLFW.GLFW_PRESS
                    && queueWeaponSkill(InputConstants.Type.MOUSE.getOrCreate(event.getButton()))) {
                event.setCanceled(true);
            }
        }

        private static boolean queueWeaponSkill(InputConstants.Key key) {
            Minecraft minecraft = Minecraft.getInstance();
            if (!WEAPON_SKILL_KEY.isActiveAndMatches(key) || !canRequestWeaponSkill(minecraft)) return false;
            if (pendingSkill != null || DustCoatingAnimation.blocksSkill(minecraft.player)) return true;
            pendingSkill = WeaponSkillRequest.forPlayer(minecraft.player);
            return pendingSkill != null;
        }

        private static boolean canRequestWeaponSkill(Minecraft minecraft) {
            Player player = minecraft.player;
            return minecraft.screen == null && minecraft.getOverlay() == null && minecraft.mouseHandler.isMouseGrabbed()
                    && player != null && player.isAlive() && !player.isSpectator() && !player.isUsingItem();
        }

        @SubscribeEvent
        public static void sendWeaponSkillRequest(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || pendingSkill == null) return;
            WeaponSkillRequest request = pendingSkill;
            pendingSkill = null;
            Minecraft minecraft = Minecraft.getInstance();
            if (canRequestWeaponSkill(minecraft) && request.equals(WeaponSkillRequest.forPlayer(minecraft.player))) {
                DustCoatingAnimation.interruptFlourish(minecraft.player);
                PlayerChannel.sendToServer(request);
            }
        }
    }
}
