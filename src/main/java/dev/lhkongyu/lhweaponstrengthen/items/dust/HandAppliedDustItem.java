package dev.lhkongyu.lhweaponstrengthen.items.dust;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.items.skill.WeaponSkillItem;
import dev.lhkongyu.lhweaponstrengthen.packet.DustCoatingAnimationMessage;
import dev.lhkongyu.lhweaponstrengthen.registry.SoundRegistry;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID)
public abstract class HandAppliedDustItem extends Item {
    public static final int RAISE_TICKS = 5;
    public static final int SWEEP_TICKS = 20;
    public static final int LOWER_TICKS = 10;
    public static final int COATING_TICKS = RAISE_TICKS + SWEEP_TICKS + LOWER_TICKS;
    private static final int SETTLE_LEAD_TICKS = 6;
    private static final Map<ServerPlayer, Coating> COATINGS = new HashMap<>();

    protected HandAppliedDustItem(Properties properties) {
        super(properties);
    }

    protected abstract boolean canApply(ItemStack target, long gameTime);

    protected abstract void apply(ItemStack target, long gameTime);

    protected abstract String animationColorKey();

    protected static Component skillKey() {
        return Component.keybind(WeaponSkillItem.KEY_ID);
    }

    public static boolean isCoating(ServerPlayer player) {
        return COATINGS.containsKey(player);
    }

    public static boolean canCoat(Player player, InteractionHand hand) {
        ItemStack powder = player.getItemInHand(hand);
        return powder.getItem() instanceof HandAppliedDustItem dust
                && dust.canCoat(player, powder, player.getItemInHand(otherHand(hand)));
    }

    private boolean canCoat(Player player, ItemStack powder, ItemStack target) {
        return player.isAlive() && !player.isSpectator() && !player.isUsingItem()
                && powder.is(this) && !player.getCooldowns().isOnCooldown(this)
                && canApply(target, player.level().getGameTime());
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack powder, Slot slot, ClickAction action, Player player) {
        ItemStack target = slot.getItem();
        if (powder.isEmpty() || target.isEmpty() || !slot.isActive() || !slot.allowModification(player)
                || !canCoat(player, powder, target)) return false;

        if (player instanceof ServerPlayer serverPlayer && isCoating(serverPlayer)) return true;

        if (!player.level().isClientSide || player.getAbilities().instabuild) {
            ItemStack result = target.copy();
            apply(result, player.level().getGameTime());
            if (!slot.mayPlace(result)) return false;

            InteractionHand weaponHand = target == player.getMainHandItem() ? InteractionHand.MAIN_HAND
                    : target == player.getOffhandItem() ? InteractionHand.OFF_HAND : null;
            slot.setByPlayer(result);
            if (weaponHand != null) {
                DustCoatingAnimationMessage.playFromInventory(player, otherHand(weaponHand), powder,
                        result.getItem(), animationColorKey());
            } else {
                player.level().playSound(player.getAbilities().instabuild ? player : null,
                        player.getX(), player.getY(), player.getZ(), SoundRegistry.ITEM_COATING.get(),
                        SoundSource.PLAYERS, 0.65F, 1F);
            }
            consumeDust(player, powder);
        }
        return true;
    }

    private void consumeDust(Player player, ItemStack powder) {
        if (!player.getAbilities().instabuild) powder.shrink(1);
        player.getInventory().setChanged();
        if (player instanceof ServerPlayer serverPlayer) serverPlayer.awardStat(Stats.ITEM_USED.get(this));
    }

    public static void startCoating(ServerPlayer player, InteractionHand hand) {
        if (isCoating(player) || !canCoat(player, hand)) return;
        ItemStack powder = player.getItemInHand(hand);
        ItemStack target = player.getItemInHand(otherHand(hand));
        var dust = (HandAppliedDustItem) powder.getItem();
        long endTick = player.level().getGameTime() + COATING_TICKS;
        COATINGS.put(player, new Coating(dust, player.level(), hand, powder, target, endTick, false));
        DustCoatingAnimationMessage.play(player, hand, powder, target.getItem(), dust.animationColorKey());
    }

    @SubscribeEvent
    public static void finishCoating(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        Coating coating = COATINGS.get(player);
        if (coating == null) return;
        long gameTime = player.level().getGameTime();
        if (coating.settled()) {
            if (player.level() != coating.level() || gameTime >= coating.endTick()) COATINGS.remove(player);
            return;
        }
        if (!coating.stillValid(player)) {
            COATINGS.remove(player);
            DustCoatingAnimationMessage.cancel(player, coating.powderHand());
            return;
        }

        if (gameTime < coating.endTick() - SETTLE_LEAD_TICKS) return;
        // 收招结束前保持使用状态，防止提前开始下一次涂抹。
        COATINGS.put(player, coating.markSettled());
        coating.item().apply(coating.target(), gameTime);
        coating.item().consumeDust(player, coating.powder());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) COATINGS.remove(player);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer player) COATINGS.remove(player);
    }

    private static InteractionHand otherHand(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    private record Coating(HandAppliedDustItem item, Level level, InteractionHand powderHand,
                           ItemStack powder, ItemStack target, long endTick, boolean settled) {
        boolean stillValid(ServerPlayer player) {
            return player.level() == level && player.getItemInHand(powderHand) == powder
                    && player.getItemInHand(otherHand(powderHand)) == target && item.canCoat(player, powder, target);
        }

        Coating markSettled() {
            return new Coating(item, level, powderHand, powder, target, endTick, true);
        }
    }
}
