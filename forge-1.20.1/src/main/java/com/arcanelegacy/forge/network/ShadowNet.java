package com.arcanelegacy.forge.network;

import com.arcanelegacy.shadow.ShadowFusionPlan;
import com.arcanelegacy.shadow.ShadowRules;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 影の合成の画面の通信。中身の形は NeoForge 版と同じ。
 * <ul>
 *   <li>サーバー → クライアント: 軍団の中身（open なら画面を開く、でなければ開いている画面を更新）</li>
 *   <li>クライアント → サーバー: ベースと素材で合成する（サーバーで確かめ直す）</li>
 * </ul>
 */
public final class ShadowNet {

    private static final int MAX_SHADOWS = 4096;

    private ShadowNet() {
    }

    static void register(SimpleChannel channel, int firstId) {
        channel.messageBuilder(Roster.class, firstId, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Roster::encode)
                .decoder(Roster::decode)
                .consumerMainThread(Roster::handle)
                .add();
        channel.messageBuilder(Fuse.class, firstId + 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Fuse::encode)
                .decoder(Fuse::decode)
                .consumerMainThread(Fuse::handle)
                .add();
    }

    public static void sendRoster(ServerPlayer player, List<ShadowFusionPlan.Shadow> shadows, int base, boolean open) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Roster(shadows, base, open));
    }

    /** クライアントから: 合成させる */
    public static void requestFuse(int base, List<Integer> materials) {
        ModNetwork.CHANNEL.sendToServer(new Fuse(base, materials));
    }

    static void writeShadow(FriendlyByteBuf buf, ShadowFusionPlan.Shadow s) {
        buf.writeVarInt(s.id());
        buf.writeUtf(s.type(), 256);
        buf.writeByte(s.grade().ordinal());
        buf.writeByte(s.level());
        buf.writeVarInt(s.exp());
        buf.writeVarInt(s.traits().size());
        s.traits().forEach((k, v) -> {
            buf.writeUtf(k, 32);
            buf.writeByte(v);
        });
        buf.writeDouble(s.bonusHealth());
        buf.writeDouble(s.bonusDamage());
        buf.writeDouble(s.bonusArmor());
        buf.writeUtf(s.signature(), 32);
        buf.writeDouble(s.baseHealth());
        buf.writeDouble(s.baseDamage());
        buf.writeDouble(s.baseArmor());
        buf.writeBoolean(s.active());
    }

    static ShadowFusionPlan.Shadow readShadow(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        String type = buf.readUtf(256);
        ShadowRules.Grade grade = ShadowRules.Grade.values()[Math.min(buf.readByte(), ShadowRules.Grade.values().length - 1)];
        int level = buf.readByte();
        int exp = buf.readVarInt();
        int n = Math.min(buf.readVarInt(), 64);
        Map<String, Integer> traits = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            traits.put(buf.readUtf(32), (int) buf.readByte());
        }
        return new ShadowFusionPlan.Shadow(id, type, grade, level, exp, traits, buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readUtf(32), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readBoolean());
    }

    public record Roster(List<ShadowFusionPlan.Shadow> shadows, int base, boolean open) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(shadows.size());
            shadows.forEach(s -> writeShadow(buf, s));
            buf.writeVarInt(base);
            buf.writeBoolean(open);
        }

        static Roster decode(FriendlyByteBuf buf) {
            int n = Math.min(buf.readVarInt(), MAX_SHADOWS);
            List<ShadowFusionPlan.Shadow> list = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                list.add(readShadow(buf));
            }
            return new Roster(list, buf.readVarInt(), buf.readBoolean());
        }

        void handle(Supplier<NetworkEvent.Context> context) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.arcanelegacy.forge.client.ShadowFusionScreen.receive(shadows, base, open));
            context.get().setPacketHandled(true);
        }
    }

    public record Fuse(int base, List<Integer> materials) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(base);
            buf.writeVarInt(materials.size());
            materials.forEach(buf::writeVarInt);
        }

        static Fuse decode(FriendlyByteBuf buf) {
            int base = buf.readVarInt();
            int n = Math.min(buf.readVarInt(), MAX_SHADOWS);
            List<Integer> mats = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                mats.add(buf.readVarInt());
            }
            return new Fuse(base, mats);
        }

        void handle(Supplier<NetworkEvent.Context> context) {
            ServerPlayer player = context.get().getSender();
            if (player != null) {
                com.arcanelegacy.forge.shadow.ShadowFusion.fuse(player, base, materials);
            }
            context.get().setPacketHandled(true);
        }
    }
}
