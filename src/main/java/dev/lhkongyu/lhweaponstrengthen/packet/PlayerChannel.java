package dev.lhkongyu.lhweaponstrengthen.packet;

import dev.lhkongyu.lhweaponstrengthen.api.*;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.config.editor.ConfigEditorPackets;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class PlayerChannel {

    private static final String PROTOCOL_VERSION = "2";

    public static final SimpleChannel channel = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(LHWeaponStrengthen.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    public static void register(){
        channel.messageBuilder(WeaponTypesMessage.class, 12, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(WeaponTypesMessage::new)
                .encoder(WeaponTypesMessage::encode)
                .consumerMainThread(WeaponTypesMessage::handle)
                .add();

        ConfigEditorPackets.register(channel);
        ConfigModules.network(channel);

        channel.messageBuilder(ProjectileTrailMessage.class, 17, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(ProjectileTrailMessage::new)
                .encoder(ProjectileTrailMessage::encode)
                .consumerMainThread(ProjectileTrailMessage::handle)
                .add();

        channel.messageBuilder(WeaponSkillRequest.class, 18, NetworkDirection.PLAY_TO_SERVER)
                .decoder(WeaponSkillRequest::new)
                .encoder(WeaponSkillRequest::encode)
                .consumerMainThread(WeaponSkillRequest::handle)
                .add();

        channel.messageBuilder(DustCoatingAnimationMessage.class, 19, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(DustCoatingAnimationMessage::new)
                .encoder(DustCoatingAnimationMessage::encode)
                .consumerMainThread(DustCoatingAnimationMessage::handle)
                .add();

}

    public static <MSG> void sendToServer(MSG msg) {
        channel.sendToServer(msg);
    }

    public static <MSG> void sendToClient(MSG msg, ServerPlayer serverPlayer) {
        channel.send(PacketDistributor.PLAYER.with(() -> serverPlayer),msg);
    }
}
