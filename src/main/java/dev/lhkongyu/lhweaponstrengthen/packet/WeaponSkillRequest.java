package dev.lhkongyu.lhweaponstrengthen.packet;

import dev.lhkongyu.lhweaponstrengthen.items.dust.HandAppliedDustItem;
import dev.lhkongyu.lhweaponstrengthen.items.skill.WeaponSkillItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.function.Supplier;

public record WeaponSkillRequest(Action action, int mainItem, int offItem) {
    public enum Action { COAT_MAIN, COAT_OFF, WEAPON }

    @Nullable
    public static WeaponSkillRequest forPlayer(Player player) {
        Action action;
        if (HandAppliedDustItem.canCoat(player, InteractionHand.MAIN_HAND)) action = Action.COAT_MAIN;
        else if (HandAppliedDustItem.canCoat(player, InteractionHand.OFF_HAND)) action = Action.COAT_OFF;
        else if (WeaponSkillItem.canActivate(player)) action = Action.WEAPON;
        else return null;
        return new WeaponSkillRequest(action, Item.getId(player.getMainHandItem().getItem()),
                Item.getId(player.getOffhandItem().getItem()));
    }

    public WeaponSkillRequest(FriendlyByteBuf buffer) {
        this(buffer.readEnum(Action.class), buffer.readVarInt(), buffer.readVarInt());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeEnum(action);
        buffer.writeVarInt(mainItem);
        buffer.writeVarInt(offItem);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        ServerPlayer player = context.getSender();
        // 换手后丢弃过期的涂抹请求，避免误触发武器技能。
        if (player != null && !HandAppliedDustItem.isCoating(player) && equals(forPlayer(player))) {
            switch (action) {
                case COAT_MAIN -> HandAppliedDustItem.startCoating(player, InteractionHand.MAIN_HAND);
                case COAT_OFF -> HandAppliedDustItem.startCoating(player, InteractionHand.OFF_HAND);
                case WEAPON -> WeaponSkillItem.activate(player);
            }
        }
        context.setPacketHandled(true);
    }
}
