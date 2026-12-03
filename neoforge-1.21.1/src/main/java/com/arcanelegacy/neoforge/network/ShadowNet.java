package com.arcanelegacy.neoforge.network;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.shadow.ShadowFusionPlan;
import com.arcanelegacy.shadow.ShadowRules;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 影の合成の画面の通信。
 * <ul>
 *   <li>サーバー → クライアント: 軍団の中身（open なら画面を開く、でなければ開いている画面を更新）</li>
 *   <li>クライアント → サーバー: ベースと素材で合成する（サーバーで確かめ直す）</li>
 * </ul>
 */
public final class ShadowNet {

    private static final String VERSION = "1";
    private static final int MAX_SHADOWS = 4096;

    private ShadowNet() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("al_shadow_" + VERSION)
                .playToClient(Roster.TYPE, Roster.CODEC, ShadowNet::handleRoster)
                .playToServer(Fuse.TYPE, Fuse.CODEC, ShadowNet::handleFuse);
    }

    public static void sendRoster(ServerPlayer player, List<ShadowFusionPlan.Shadow> shadows, int base, boolean open) {
        PacketDistributor.sendToPlayer(player, new Roster(shadows, base, open));
    }

    /** クライアントから: 合成させる */
    public static void requestFuse(int base, List<Integer> materials) {
        PacketDistributor.sendToServer(new Fuse(base, materials));
    }

    private static void handleRoster(Roster payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) {
                com.arcanelegacy.neoforge.client.ShadowFusionScreen.receive(payload.shadows(), payload.base(), payload.open());
            }
        });
    }

    private static void handleFuse(Fuse payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                com.arcanelegacy.neoforge.shadow.ShadowFusion.fuse(player, payload.base(), payload.materials());
            }
        });
    }

    // ------------------------------------------------------------------ 中身の読み書き（Forge 版と同じ形）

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

    public record Roster(List<ShadowFusionPlan.Shadow> shadows, int base, boolean open) implements CustomPacketPayload {
        public static final Type<Roster> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "shadow_roster"));
        public static final StreamCodec<FriendlyByteBuf, Roster> CODEC = StreamCodec.ofMember(Roster::write, Roster::read);

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(shadows.size());
            shadows.forEach(s -> writeShadow(buf, s));
            buf.writeVarInt(base);
            buf.writeBoolean(open);
        }

        private static Roster read(FriendlyByteBuf buf) {
            int n = Math.min(buf.readVarInt(), MAX_SHADOWS);
            List<ShadowFusionPlan.Shadow> list = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                list.add(readShadow(buf));
            }
            return new Roster(list, buf.readVarInt(), buf.readBoolean());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Fuse(int base, List<Integer> materials) implements CustomPacketPayload {
        public static final Type<Fuse> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "shadow_fuse"));
        public static final StreamCodec<FriendlyByteBuf, Fuse> CODEC = StreamCodec.ofMember(Fuse::write, Fuse::read);

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(base);
            buf.writeVarInt(materials.size());
            materials.forEach(buf::writeVarInt);
        }

        private static Fuse read(FriendlyByteBuf buf) {
            int base = buf.readVarInt();
            int n = Math.min(buf.readVarInt(), MAX_SHADOWS);
            List<Integer> mats = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                mats.add(buf.readVarInt());
            }
            return new Fuse(base, mats);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
