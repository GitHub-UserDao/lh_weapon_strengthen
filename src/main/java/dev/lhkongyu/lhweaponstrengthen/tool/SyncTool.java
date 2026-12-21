package dev.lhkongyu.lhweaponstrengthen.tool;

import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalType;
import dev.lhkongyu.lhweaponstrengthen.abnormal.capability.AbnormalProvider;
import dev.lhkongyu.lhweaponstrengthen.abnormal.sync.AbnormalNetwork;
import dev.lhkongyu.lhweaponstrengthen.abnormal.sync.SyncAbnormalPacket;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.network.PacketDistributor;

import javax.annotation.Nullable;

public class SyncTool {

    public static void abnormalSync(LivingEntity entity) {
        abnormalSync(entity, null);
    }

    public static void abnormalSync(LivingEntity entity, @Nullable AbnormalType triggeredType) {
        entity.getCapability(AbnormalProvider.CAPABILITY).ifPresent(cap -> {

            AbnormalNetwork.CHANNEL.send(
                    PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity),
                    new SyncAbnormalPacket(entity.getId(), cap, triggeredType)
            );
        });
    }

}
