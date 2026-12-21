package dev.lhkongyu.lhweaponstrengthen.abnormal.capability;

import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalData;
import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalType;
import net.minecraft.world.entity.LivingEntity;

public interface IAbnormalCapability {

    AbnormalData get(AbnormalType type);

    boolean addBuildUp(LivingEntity source,LivingEntity target, AbnormalType type, float value,int maxBuildup);

    boolean applyBlackFlame(LivingEntity source, LivingEntity target);

    void tick(LivingEntity entity);
}
