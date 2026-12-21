package dev.lhkongyu.lhweaponstrengthen.entity.magic;

import dev.lhkongyu.lhweaponstrengthen.client.particle.common.BlastParticleOption;
import dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.generator.SpellDamageTypes;
import dev.lhkongyu.lhweaponstrengthen.items.gem.AttributeGem;
import dev.lhkongyu.lhweaponstrengthen.registry.EntityRegistry;
import dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool;
import dev.lhkongyu.lhweaponstrengthen.tool.particle.ParticleTool;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;

public final class HolyStrikeEntity extends Magic {
    public static final int IMPACT_TICK = 2;
    public static final float BEAM_HEIGHT = 18.0F;
    private static final int DURATION_TICKS = 6;
    private static final float HALF_WIDTH = 1.0F;

    private LivingEntity primaryTarget;

    public HolyStrikeEntity(EntityType<? extends HolyStrikeEntity> type, Level level) {
        super(type, level);
        setDuration(DURATION_TICKS);
        noPhysics = true;
    }

    public HolyStrikeEntity(ServerLevel level, LivingEntity caster, LivingEntity target, float holyAttributeDamage) {
        this(EntityRegistry.HOLY_STRIKE.get(), level);
        this.setOwner(caster);
        this.primaryTarget = target;
        this.setPos(target.position());
        float damageMultiplier = LHWeaponStrengthenConfig.COMMON.HOLY_STRIKE_DAMAGE_MULTIPLIER.get().floatValue();
        this.setDamage(holyAttributeDamage * damageMultiplier);
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount >= getDuration()) {
            discard();
            return;
        }
        if (tickCount == IMPACT_TICK && level() instanceof ServerLevel serverLevel) {
            impact(serverLevel);
        }
    }

    private void impact(ServerLevel level) {
        double x = getX();
        double y = getY();
        double z = getZ();
        var wave = new BlastParticleOption(ParticleTool.RGBChangeVector3f(251, 242, 54), HALF_WIDTH, 1.0F, 1);
        level.sendParticles(wave, x, y + 0.02, z, 1, 0.0, 0.0, 0.0, 0.0);

        if (getDamage() <= 0.0F || !(getOwner() instanceof LivingEntity caster)) return;
        AABB area = new AABB(x - HALF_WIDTH, y - 0.5, z - HALF_WIDTH, x + HALF_WIDTH, y + 2.0, z + HALF_WIDTH);
        DamageSource source = LHWeaponStrengthenTool.getDamageSource(caster, SpellDamageTypes.HOLY_MAGIC);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> canHitEntity(entity) && (entity == primaryTarget || entity instanceof Enemy
                        || entity instanceof Mob mob && mob.getTarget() == caster))) {
            float amount = AttributeGem.attributeAdditionalDamage(getDamage(), source, target, caster);
            LHWeaponStrengthenTool.hurtPreservingCooldown(target, source, amount);
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
