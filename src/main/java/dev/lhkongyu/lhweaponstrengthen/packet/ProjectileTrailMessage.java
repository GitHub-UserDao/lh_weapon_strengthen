package dev.lhkongyu.lhweaponstrengthen.packet;

import dev.lhkongyu.lhweaponstrengthen.client.render.ProjectileTrailClient;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record ProjectileTrailMessage(int entityId, UUID entityUuid, String gem) {
    public ProjectileTrailMessage(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), buffer.readUUID(), buffer.readUtf(24));
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeUUID(entityUuid);
        buffer.writeUtf(gem, 24);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ProjectileTrailClient.track(entityId, entityUuid, gem));
        context.get().setPacketHandled(true);
    }
}
