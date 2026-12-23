package dev.lhkongyu.lhweaponstrengthen.api;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.client.screen.ModPickerScreen;
import dev.lhkongyu.lhweaponstrengthen.packet.PlayerChannel;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.commands.Commands;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.*;
import java.util.function.Consumer;

/** 模组选择器。只同步显示名及 ID，打开和写入配置都必须由服务端鉴权。 */
@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID)
public final class ConfigModules {
    private record Entry(String label, Consumer<ServerPlayer> open) {}
    private record Picker(Map<String,String> labels) {
        Picker(FriendlyByteBuf buffer) { this(buffer.readMap(b -> b.readUtf(64), b -> b.readUtf(256))); }
        void encode(FriendlyByteBuf buffer) { buffer.writeMap(labels, (b,k)->b.writeUtf(k,64), (b,v)->b.writeUtf(v,256)); }
    }
    private record Choice(String id) {}
    private static final Map<String,Entry> MODULES = new java.util.concurrent.ConcurrentSkipListMap<>();
    private ConfigModules() {}

    /** label 可传语言键或固定名称，由客户端按当前语言解析。 */
    public static void register(String modId, String label, Consumer<ServerPlayer> opener) {
        if (!modId.matches("[a-z][a-z0-9_]{1,63}") || label.isBlank() || label.length()>256)
            throw new IllegalArgumentException("Invalid configuration entry: "+modId);
        if (MODULES.putIfAbsent(modId,new Entry(label, Objects.requireNonNull(opener))) != null)
            throw new IllegalArgumentException("Duplicate configuration module: "+modId);
    }

    public static int open(ServerPlayer player) {
        if (!player.hasPermissions(2)) return 0;
        var labels = new TreeMap<String,String>();
        MODULES.forEach((key,entry) -> labels.put(key,entry.label()));
        PlayerChannel.sendToClient(new Picker(labels),player);
        return 1;
    }

    public static void select(String id) { PlayerChannel.sendToServer(new Choice(id)); }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("lh_weapon_strengthen")
                .then(Commands.literal("config").requires(s -> s.hasPermission(2))
                        .executes(c -> open(c.getSource().getPlayerOrException()))));
    }

    public static void network(SimpleChannel channel) {
        channel.messageBuilder(Picker.class,21,NetworkDirection.PLAY_TO_CLIENT)
                .decoder(Picker::new).encoder(Picker::encode)
                .consumerMainThread((msg,ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ModPickerScreen.open(msg.labels()));
                    ctx.get().setPacketHandled(true);
                }).add();
        channel.messageBuilder(Choice.class,22,NetworkDirection.PLAY_TO_SERVER)
                .decoder(buf -> new Choice(buf.readUtf(64))).encoder((msg,buf) -> buf.writeUtf(msg.id(),64))
                .consumerMainThread((msg,ctx) -> {
                    ServerPlayer player = ctx.get().getSender();
                    var entry = MODULES.get(msg.id());
                    if (player != null && player.hasPermissions(2) && entry != null) entry.open().accept(player);
                    ctx.get().setPacketHandled(true);
                }).add();
    }
}
