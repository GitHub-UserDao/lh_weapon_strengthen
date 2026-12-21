package dev.lhkongyu.lhweaponstrengthen.entity.hammer;

import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalTool;
import dev.lhkongyu.lhweaponstrengthen.abnormal.AbnormalType;
import dev.lhkongyu.lhweaponstrengthen.attributes.AttributeInstanceAccess;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhweaponstrengthen.entity.hammer.HammerSlamPattern.Profile;
import dev.lhkongyu.lhweaponstrengthen.generator.SpellDamageTypes;
import dev.lhkongyu.lhweaponstrengthen.items.sword.HeavyHammerItem;
import dev.lhkongyu.lhweaponstrengthen.registry.EntityRegistry;
import dev.lhkongyu.lhweaponstrengthen.registry.ParticleRegistry;
import dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

public final class HammerSlamEntity extends Entity implements IEntityAdditionalSpawnData {
    private static final int FIRE_PULSE_TICKS = 10;
    private static final double IMPACT_ATTACK_MULTIPLIER = 1.25;
    private static final double FIRE_BASE_DAMAGE = 2.0;
    private static final double FIRE_ATTACK_MULTIPLIER = 0.1;
    private static final float FIRE_FROST_BUILDUP = 12.0F;
    private static final int MAX_TILES = 128;

    private final HashSet<UUID> waveHits = new HashSet<>();
    private Profile profile = Profile.IRON;
    private List<Tile> tiles = List.of();
    private AABB waveBounds;
    private int lastWaveTick;
    private int expiryTick;
    private UUID casterId;
    private float impactDamage;
    private float impactFrostBuildup;

    public HammerSlamEntity(EntityType<? extends HammerSlamEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static boolean spawn(ServerLevel level, ServerPlayer caster, Profile profile) {
        Vec3 origin = caster.position();
        var tiles = HammerSlamTerrain.trace(level, origin, HammerSlamPattern.cells(origin, caster.getYRot(), profile),
                profile, level.getRandom());
        if (tiles.isEmpty()) return false;

        var wave = new HammerSlamEntity(EntityRegistry.HAMMER_SLAM.get(), level);
        wave.setPos(origin.x, origin.y, origin.z);
        wave.casterId = caster.getUUID();
        wave.impactDamage = (float) (caster.getAttributeValue(Attributes.ATTACK_DAMAGE) * IMPACT_ATTACK_MULTIPLIER);
        if (profile == Profile.ANCIENT) {
            float frost = (float) caster.getAttributeValue(LHWeaponStrengthenAttributes.ABNORMAL_FROST_BUILDUP);
            wave.impactFrostBuildup = AbnormalTool.abnormalBuildupRaise(frost, caster);
        }
        wave.setPattern(profile, tiles);
        return level.addFreshEntity(wave);
    }

    private void setPattern(Profile profile, List<Tile> tiles) {
        this.profile = profile;
        this.tiles = List.copyOf(tiles);
        lastWaveTick = 0;
        expiryTick = 0;
        waveBounds = getBoundingBox();
        for (Tile tile : tiles) {
            lastWaveTick = Math.max(lastWaveTick, tile.delay);
            int duration = tile.soulFire ? HammerSlamPattern.FIRE_TICKS : HammerSlamPattern.DEBRIS_TICKS;
            expiryTick = Math.max(expiryTick, tile.delay + duration);
            AABB ground = new AABB(tile.ground);
            waveBounds = waveBounds.minmax(ground.expandTowards(0, tile.coverOffset() + tile.peakLift + 1.2, 0));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount >= expiryTick) {
            discard();
            return;
        }
        if (level().isClientSide()) {
            addSurfaceParticles();
        } else if (level() instanceof ServerLevel server) {
            if (casterId == null || !(server.getEntity(casterId) instanceof ServerPlayer caster) || !caster.isAlive()) {
                discard();
                return;
            }
            hitTargets(server, caster);
        }
    }

    private void hitTargets(ServerLevel level, ServerPlayer caster) {
        boolean impact = tickCount <= lastWaveTick && tiles.stream().anyMatch(tile -> tile.delay == tickCount);
        boolean pulse = profile.soulFire() && tickCount > FIRE_PULSE_TICKS && tickCount % FIRE_PULSE_TICKS == 0;
        if (!impact && !pulse) return;

        DamageSource source = profile.soulFire() ? LHWeaponStrengthenTool.getDamageSource(caster, SpellDamageTypes.MAGIC)
                : level.damageSources().playerAttack(caster);
        float fireDamage = pulse ? (float) (FIRE_BASE_DAMAGE + caster.getAttributeValue(Attributes.ATTACK_DAMAGE)
                * FIRE_ATTACK_MULTIPLIER) : 0.0F;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, getBoundingBoxForCulling(),
                target -> target.isAlive() && LHWeaponStrengthenTool.isBelongTeammate(target, caster))) {
            if (impact && impactDamage > 0.0F && !waveHits.contains(target.getUUID())
                    && overlapsTiles(target, false)) {
                waveHits.add(target.getUUID());
                if (target.hurt(source, impactDamage)) addFrostBuildup(target, caster, impactFrostBuildup);
                continue;
            }
            if (pulse && overlapsTiles(target, true)
                    && AbnormalTool.hurtWithoutImpact(target, source, fireDamage) && target.isAlive()) {
                addFrostBuildup(target, caster, fireFrostBuildup(caster));
            }
        }
    }

    private static float fireFrostBuildup(ServerPlayer caster) {
        double buildup = FIRE_FROST_BUILDUP;
        var attribute = caster.getAttribute(LHWeaponStrengthenAttributes.ABNORMAL_FROST_BUILDUP);
        if (attribute instanceof AttributeInstanceAccess access) {
            // 重锤自带的异常累积只在直接命中时生效，残留火焰的每次伤害不重复累积。
            var innate = attribute.getModifier(HeavyHammerItem.ANCIENT_FROST_MODIFIER_ID);
            if (innate != null) buildup -= innate.getAmount();
            buildup = access.lh_miracle_road$computeIncreasedValueForInitial(buildup);
        }
        return 2.0F * AbnormalTool.abnormalBuildupRaise((float) buildup, caster);
    }

    private static void addFrostBuildup(LivingEntity target, ServerPlayer caster, float buildup) {
        if (!target.isAlive() || buildup <= 0 || !Float.isFinite(buildup)) return;
        int maximum = AbnormalTool.getMaxBuildup(target.getMaxHealth(), target.getArmorValue());
        AbnormalTool.setAbnormalBuildup(AbnormalType.FROST, buildup, maximum, target, caster);
    }

    private boolean overlapsTiles(LivingEntity target, boolean fire) {
        AABB bounds = target.getBoundingBox();
        for (Tile tile : tiles) {
            int age = tickCount - tile.delay;
            if (fire ? !tile.soulFire || age < HammerSlamPattern.DEBRIS_TICKS || age >= HammerSlamPattern.FIRE_TICKS
                    : age != 0) continue;
            if (HammerSlamTerrain.intersectsSurface(level(), tile, bounds, fire ? 0.65 : 1.15)) return true;
        }
        return false;
    }

    private void addSurfaceParticles() {
        for (Tile tile : tiles) {
            int age = tickCount - tile.delay;
            double x = tile.ground.getX() + 0.5;
            double z = tile.ground.getZ() + 0.5;
            if (age == 0) {
                level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, tile.state),
                        x, tile.surfaceY() + 0.06, z, 0.0, 0.15, 0.0);
            }
            if (tile.soulFire && age >= 0 && age < HammerSlamPattern.FIRE_TICKS
                    && Math.floorMod(age + tile.ground.getX() + tile.ground.getZ(), 13) == 0) {
                level().addParticle((SimpleParticleType) ParticleRegistry.COLD_FIRE_PARTICLE.get(),
                        x + (random.nextDouble() - 0.5) * 0.5,
                        tile.surfaceY() + tile.lift(age) + 0.2,
                        z + (random.nextDouble() - 0.5) * 0.5, 0, 0.04, 0);
            }
        }
    }

    public List<Tile> tiles() { return tiles; }

    @Override
    public AABB getBoundingBoxForCulling() {
        return waveBounds == null ? getBoundingBox() : waveBounds;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSquared) {
        double renderDistance = 48.0 * getViewScale();
        return distanceSquared < renderDistance * renderDistance;
    }

    @Override public boolean isAttackable() { return false; }
    @Override protected void defineSynchedData() {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buffer) {
        buffer.writeEnum(profile);
        buffer.writeVarInt(tickCount);
        buffer.writeVarInt(tiles.size());
        for (Tile tile : tiles) {
            buffer.writeBlockPos(tile.ground);
            buffer.writeVarInt(Block.getId(tile.state));
            buffer.writeFloat(tile.height);
            buffer.writeVarInt(tile.delay);
            buffer.writeFloat(tile.peakLift);
            buffer.writeBoolean(tile.soulFire);
        }
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buffer) {
        Profile profile = buffer.readEnum(Profile.class);
        tickCount = buffer.readVarInt();
        int size = buffer.readVarInt();
        if (size < 0 || size > MAX_TILES) throw new DecoderException("Invalid hammer wave tile count: " + size);
        var tiles = new ArrayList<Tile>(size);
        for (int i = 0; i < size; i++) {
            tiles.add(new Tile(buffer.readBlockPos(), Block.stateById(buffer.readVarInt()),
                    buffer.readFloat(), buffer.readVarInt(), buffer.readFloat(), buffer.readBoolean()));
        }
        setPattern(profile, tiles);
    }

    public record Tile(BlockPos ground, BlockState state, float height, int delay, float peakLift, boolean soulFire) {
        public double surfaceY() { return ground.getY() + (double) height; }
        public float lift(float age) { return HammerSlamPattern.lift(age, peakLift); }
        public float coverOffset() { return Math.max(0.0F, height - 1.0F); }
    }
}
