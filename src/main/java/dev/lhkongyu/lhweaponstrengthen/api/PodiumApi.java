package dev.lhkongyu.lhweaponstrengthen.api;

import java.util.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.network.chat.Component;
import net.minecraftforge.registries.ForgeRegistries;
import dev.lhkongyu.lhweaponstrengthen.client.screen.weaponPodium.WeaponPodiumError;

public final class PodiumApi {
    public interface Currency {
        long balance(Player player);
        default int price(int units) { return units; }
        default boolean canPay(Player player, int units) { return balance(player) >= price(units); }
        default Component display(int price) { return Component.literal(Integer.toString(price)); }
        void pay(ServerPlayer player, int units);
        Component insufficient();
    }
    private static final Currency LEVELS = new Currency() {
        public long balance(Player player) { return player.experienceLevel; }
        public int price(int units) { return units <= 0 ? 0 : (int)Math.ceil(units / 1000.0); }
        public Component display(int price) { return Component.translatable("lhweaponstrengthen.weapon_podium.level_cost", price); }
        public void pay(ServerPlayer player, int units) { player.giveExperienceLevels(-price(units)); }
        public Component insufficient() { return Component.translatable("lhweaponstrengthen.weapon_podium.insufficient_levels"); }
    };
    private static volatile Currency currency = LEVELS;
    public static Currency currency() { return currency; }
    public static synchronized void registerCurrency(Currency provider) {
        if (currency != LEVELS) throw new IllegalStateException("Currency already registered");
        currency = Objects.requireNonNull(provider);
    }

    /** 注册材料时不需要改菜单。校验两端运行，实际产物只在服务端取出时生成。 */
    public interface Process {
        WeaponPodiumError validate(ItemStack base, ItemStack hammer);
        int cost(ItemStack base);
        ItemStack roll(ItemStack copy, Player player);
        Component hint();
        default boolean canClean(ItemStack stack) { return false; }
        default void clean(ItemStack stack) {}
    }
    private static final Map<ResourceLocation,Process> PROCESSES = new java.util.concurrent.ConcurrentHashMap<>();
    public static void register(ResourceLocation id, Process process) {
        Objects.requireNonNull(process);
        if (PROCESSES.putIfAbsent(id,process)!=null) throw new IllegalStateException("Duplicate process: " + id);
    }
    public static Process process(ItemStack item) {
        if (item.isEmpty()) return null;
        var id = ForgeRegistries.ITEMS.getKey(item.getItem());
        return id == null ? null : PROCESSES.get(id);
    }
    public static boolean accepts(ItemStack item) { return process(item) != null; }
    public static boolean canClean(ItemStack item) { return PROCESSES.values().stream().anyMatch(p -> p.canClean(item)); }
    public static void clean(ItemStack item) { PROCESSES.values().forEach(p -> p.clean(item)); }

    public interface LootBonus { ItemStack apply(ItemStack stack, RandomSource random, float luck); }
    private static final List<LootBonus> BONUSES = new java.util.concurrent.CopyOnWriteArrayList<>();
    public static void registerLoot(LootBonus bonus) { BONUSES.add(bonus); }
    public static ItemStack modifyLoot(ItemStack stack, RandomSource random, float luck) {
        for (var bonus : BONUSES) stack = bonus.apply(stack, random, luck);
        return stack;
    }
}
