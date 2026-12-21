package dev.lhkongyu.lhweaponstrengthen.abnormal.sync;

import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalData;
import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalTargetIcons;
import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalType;
import dev.lhkongyu.lhweaponstrengthen.abnormal.capability.AbnormalProvider;
import dev.lhkongyu.lhweaponstrengthen.abnormal.capability.IAbnormalCapability;
import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.function.Supplier;

public class SyncAbnormalPacket {
    private static final AbnormalType[] TYPES = AbnormalType.values();
    private final int entityId;
    private final BarState[] states;
    @Nullable
    private final AbnormalType triggeredType;

    public SyncAbnormalPacket(int entityId, IAbnormalCapability capability, @Nullable AbnormalType triggeredType) {
        this.entityId = entityId;
        this.states = new BarState[TYPES.length];
        for (AbnormalType type : TYPES) {
            AbnormalData data = capability.get(type);
            states[type.ordinal()] = new BarState(data.maxBuildup, data.buildup, data.activeUntilTick);
        }
        this.triggeredType = triggeredType;
    }

    private SyncAbnormalPacket(int entityId, BarState[] states, @Nullable AbnormalType triggeredType) {
        this.entityId = entityId;
        this.states = states;
        this.triggeredType = triggeredType;
    }

    public static void encode(SyncAbnormalPacket packet, FriendlyByteBuf buffer) {
        buffer.writeInt(packet.entityId);
        for (BarState state : packet.states) {
            buffer.writeVarInt(state.maxBuildup());
            buffer.writeFloat(state.buildup());
            buffer.writeVarLong(state.activeUntilTick());
        }
        buffer.writeBoolean(packet.triggeredType != null);
        if (packet.triggeredType != null) buffer.writeEnum(packet.triggeredType);
    }

    public static SyncAbnormalPacket decode(FriendlyByteBuf buffer) {
        int entityId = buffer.readInt();
        BarState[] states = new BarState[TYPES.length];
        for (int i = 0; i < states.length; i++) {
            states[i] = new BarState(buffer.readVarInt(), buffer.readFloat(), buffer.readVarLong());
        }
        return new SyncAbnormalPacket(entityId, states, buffer.readBoolean() ? buffer.readEnum(AbnormalType.class) : null);
    }

    public static void handle(SyncAbnormalPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || !(mc.level.getEntity(packet.entityId) instanceof LivingEntity living)) return;
            living.getCapability(AbnormalProvider.CAPABILITY).ifPresent(cap -> {
                packet.applyTo(cap, Util.getMillis());
                AbnormalSounds.onSync(living, cap, packet.triggeredType);
                if (living != mc.player) AbnormalTargetIcons.track(living);
            });
        });
        context.setPacketHandled(true);
    }

    private void applyTo(IAbnormalCapability capability, long now) {
        for (AbnormalType type : TYPES) {
            AbnormalData data = capability.get(type);
            BarState state = states[type.ordinal()];
            data.syncClient(state.maxBuildup(), state.buildup(), state.activeUntilTick(), type == triggeredType, now);
        }
    }

    private record BarState(int maxBuildup, float buildup, long activeUntilTick) {}
}
