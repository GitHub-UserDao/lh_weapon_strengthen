package dev.lhkongyu.lhweaponstrengthen.api;

import java.util.function.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.event.entity.living.LivingDamageEvent;

public final class CombatHooks {
    public interface Multiplier { double apply(Player p, LivingEntity target, DamageSource source); }
    private static Multiplier multiplier = (p,t,s) -> 1;
    private static BiConsumer<Player, LivingDamageEvent> attack = (p,e) -> {};
    private static Consumer<LivingDamageEvent> defense = e -> {};
    public static void register(Multiplier m, BiConsumer<Player,LivingDamageEvent> a, Consumer<LivingDamageEvent> d) {
        multiplier=m; attack=a; defense=d;
    }
    public static double multiplier(Player p,LivingEntity t,DamageSource s){ return multiplier.apply(p,t,s); }
    public static void afterAttack(Player p, LivingDamageEvent e){ attack.accept(p,e); }
    public static void afterDefense(LivingDamageEvent e){ defense.accept(e); }
}
