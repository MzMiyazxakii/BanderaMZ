package com.mzmiyazxakii.banderamz;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.function.Supplier;

public final class KnockoutNetwork {
    private static final String PROTOCOL = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(BanderaMZ.MOD_ID, "knockout"),
        () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
    );
    private static boolean registered;

    private KnockoutNetwork() {}

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.registerMessage(0, SuicideKeyPacket.class, SuicideKeyPacket::encode,
            SuicideKeyPacket::decode, SuicideKeyPacket::handle);
        CHANNEL.registerMessage(1, KnockoutStatePacket.class, KnockoutStatePacket::encode,
            KnockoutStatePacket::decode, KnockoutStatePacket::handle);
    }

    public static void sendSuicideKey(boolean held) {
        CHANNEL.sendToServer(new SuicideKeyPacket(held));
    }

    public static void sendState(ServerPlayer player, boolean knocked, int seconds) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new KnockoutStatePacket(knocked, seconds));
    }

    public static class SuicideKeyPacket {
        private final boolean held;
        public SuicideKeyPacket(boolean held) { this.held = held; }
        static void encode(SuicideKeyPacket p, FriendlyByteBuf b) { b.writeBoolean(p.held); }
        static SuicideKeyPacket decode(FriendlyByteBuf b) { return new SuicideKeyPacket(b.readBoolean()); }
        static void handle(SuicideKeyPacket p, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> {
                ServerPlayer player = c.getSender();
                if (player != null) KnockoutManager.setSuicideKey(player, p.held);
            });
            c.setPacketHandled(true);
        }
    }

    public static class KnockoutStatePacket {
        private final boolean knocked;
        private final int seconds;
        public KnockoutStatePacket(boolean knocked, int seconds) {
            this.knocked = knocked;
            this.seconds = seconds;
        }
        static void encode(KnockoutStatePacket p, FriendlyByteBuf b) {
            b.writeBoolean(p.knocked);
            b.writeVarInt(p.seconds);
        }
        static KnockoutStatePacket decode(FriendlyByteBuf b) {
            return new KnockoutStatePacket(b.readBoolean(), b.readVarInt());
        }
        static void handle(KnockoutStatePacket p, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.mzmiyazxakii.banderamz.client.KnockoutOverlay.setState(p.knocked, p.seconds)));
            c.setPacketHandled(true);
        }
    }
}
