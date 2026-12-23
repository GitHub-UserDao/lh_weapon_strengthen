package dev.lhkongyu.lhweaponstrengthen.api;

import java.util.function.*;
import net.minecraft.server.level.ServerPlayer;
import dev.lhkongyu.lhweaponstrengthen.generator.SpellDamageTypes;
import dev.lhkongyu.lhweaponstrengthen.config.LHWeaponStrengthenConfig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.event.entity.living.LivingDamageEvent;

public final class CombatHooks {
    @FunctionalInterface
    public interface SoulDamageScore {
        int calculate(int exp, int hp, int atk, int arm, int atou, int buff);
    }

    // 单独安装时只估算非玩家的灵魂伤害加成，不注册击杀奖励配置。
    private static volatile SoulDamageScore soulScore = (exp, hp, atk, arm, atou, buff) ->
            (int) ((exp / 8.0 + Math.max(hp, 2) * 10.0)
                    * (1 + atk * 0.15 + arm * 0.1 + atou * 0.15 + buff * 0.05));

    public static void registerSoulDamageScore(SoulDamageScore score) {
        soulScore = java.util.Objects.requireNonNull(score);
    }

    public static int soulDamageScore(int exp, int hp, int atk, int arm, int atou, int buff) {
        return soulScore.calculate(exp, hp, atk, arm, atou, buff);
    }

    public interface Multiplier { double apply(Player p, LivingEntity target, DamageSource source); }
    private static Multiplier multiplier = (p,t,s) -> 1;
    private static BiConsumer<Player, LivingDamageEvent> attack = (p, e) -> {};
    private static volatile ToLongFunction<Player> soulBalance;

    public static void registerSoulBalance(ToLongFunction<Player> provider) {
        soulBalance = java.util.Objects.requireNonNull(provider);
    }

    public static long combatSouls(Player player) {
        var provider = soulBalance;
        return provider == null ? 0L : provider.applyAsLong(player);
    }

    /** 单装时只读当前经验等级；联装时沿用奇迹之路的持有灵魂加成。 */
    public static double soulDamageBonus(Player player) {
        var config = LHWeaponStrengthenConfig.COMMON;
        return soulBalance == null
                ? Math.max(0, player.experienceLevel) * config.SOUL_PLAYER_BONUS_PER_LEVEL.get()
                : combatSouls(player) * config.SOUL_PLAYER_BONUS_PER_SOUL.get();
    }

    /** 抗性与减伤结算后才按灵魂伤害发经验，联装时由奇迹之路单独发放灵魂。 */
    public static void rewardSoulExperience(LivingDamageEvent event) {
        if (soulBalance != null || event.isCanceled() || !event.getSource().is(SpellDamageTypes.SOUL_MAGIC)) return;
        float damage = event.getAmount();
        if (damage >= 1 && Float.isFinite(damage) && event.getSource().getEntity() instanceof ServerPlayer player) {
            player.giveExperiencePoints((int) damage);
        }
    }

    private static Consumer<LivingDamageEvent> defense = e -> {};
    public static void register(Multiplier m, BiConsumer<Player,LivingDamageEvent> a, Consumer<LivingDamageEvent> d) {
        multiplier=m; attack=a; defense=d;
    }
    public static double multiplier(Player p,LivingEntity t,DamageSource s){ return multiplier.apply(p,t,s); }
    public static void afterAttack(Player p, LivingDamageEvent e){ attack.accept(p,e); }
    public static void afterDefense(LivingDamageEvent e){ defense.accept(e); }
}
