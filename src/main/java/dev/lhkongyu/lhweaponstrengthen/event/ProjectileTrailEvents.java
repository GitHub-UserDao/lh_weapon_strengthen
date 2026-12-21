package dev.lhkongyu.lhweaponstrengthen.event;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.items.dust.DustInfusion;
import dev.lhkongyu.lhweaponstrengthen.packet.PlayerChannel;
import dev.lhkongyu.lhweaponstrengthen.packet.ProjectileTrailMessage;
import dev.lhkongyu.lhweaponstrengthen.renderType.ItemOutlineColor;
import dev.lhkongyu.lhweaponstrengthen.tool.GemTool;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID)
public final class ProjectileTrailEvents {
    private static final String GEM_KEY = "lhweaponstrengthen:projectile_gem";

    private ProjectileTrailEvents() {}

    public static String visualGem(Entity directEntity) {
        return directEntity instanceof Projectile projectile ? projectile.getPersistentData().getString(GEM_KEY) : "";
    }

    public static void attachGem(Entity entity, ItemStack weapon) {
        if (!(entity instanceof Projectile projectile) || entity.level().isClientSide) return;
        // 最后一发可能在投射物生成前耗尽武器耐久，此时仍可读取原武器的标签。
        long gameTime = entity.level().getGameTime();
        DustInfusion.snapshotProjectile(projectile, DustInfusion.getActive(weapon, gameTime));
        String gem = GemTool.getVisualInfusion(weapon, gameTime);
        if (ItemOutlineColor.getColor(gem) != 0) {
            entity.getPersistentData().putString(GEM_KEY, gem);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getEntity() instanceof ServerPlayer watcher) || !(event.getTarget() instanceof Projectile projectile)) return;
        String gem = projectile.getPersistentData().getString(GEM_KEY);
        if (ItemOutlineColor.getColor(gem) != 0) {
            PlayerChannel.sendToClient(new ProjectileTrailMessage(projectile.getId(), projectile.getUUID(), gem), watcher);
        }
    }
}
