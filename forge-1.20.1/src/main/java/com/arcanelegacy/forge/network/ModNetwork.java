package com.arcanelegacy.forge.network;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.forge.item.SpellBookItem;
import com.arcanelegacy.forge.magic.BookLocator;
import com.arcanelegacy.forge.magic.SpellCaster;
import com.arcanelegacy.input.SpellAction;
import com.arcanelegacy.mana.ClientMana;
import com.arcanelegacy.spell.ClientCasting;
import com.arcanelegacy.spell.SpellCooldowns;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** クライアント → サーバーの通信（キー操作による発動・切替）。 */
public final class ModNetwork {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    private ModNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(SpellActionPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SpellActionPacket::encode)
                .decoder(SpellActionPacket::decode)
                .consumerMainThread(SpellActionPacket::handle)
                .add();
        CHANNEL.messageBuilder(CooldownPacket.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CooldownPacket::encode)
                .decoder(CooldownPacket::decode)
                .consumerMainThread(CooldownPacket::handle)
                .add();
        CHANNEL.messageBuilder(ManaPacket.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ManaPacket::encode)
                .decoder(ManaPacket::decode)
                .consumerMainThread(ManaPacket::handle)
                .add();
        CHANNEL.messageBuilder(CastingPacket.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CastingPacket::encode)
                .decoder(CastingPacket::decode)
                .consumerMainThread(CastingPacket::handle)
                .add();
        ShadowNet.register(CHANNEL, 4);
    }

    public static void sendMana(ServerPlayer player, int mana, int max) {
        if (player.connection == null) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ManaPacket(mana, max));
    }

    /** 本人と周りのプレイヤーに詠唱の開始（castTicks が 0 なら中断）を知らせる */
    public static void sendCasting(ServerPlayer player, int castTicks) {
        if (player.connection == null) return;
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new CastingPacket(player.getId(), castTicks));
    }

    /** サーバー → クライアント：詠唱（腕のポーズと詠唱ゲージ用） */
    public record CastingPacket(int entityId, int castTicks) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(entityId);
            buf.writeVarInt(castTicks);
        }

        static CastingPacket decode(FriendlyByteBuf buf) {
            return new CastingPacket(buf.readVarInt(), buf.readVarInt());
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().setPacketHandled(true);
            ClientCasting.set(entityId, castTicks);
        }
    }

    /** サーバー → クライアント：魔力（ゲージ表示用） */
    public record ManaPacket(int mana, int max) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(mana);
            buf.writeVarInt(max);
        }

        static ManaPacket decode(FriendlyByteBuf buf) {
            return new ManaPacket(buf.readVarInt(), buf.readVarInt());
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().setPacketHandled(true);
            ClientMana.set(mana, max);
        }
    }

    /** spellId が空なら、クライアントのクールダウン表示を全部消す */
    public static void sendCooldown(ServerPlayer player, String spellId, long endTime, int duration) {
        if (player.connection == null) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new CooldownPacket(spellId, endTime, duration));
    }

    /** サーバー → クライアント：スペルのクールダウン（HUD 表示用） */
    public record CooldownPacket(String spellId, long endTime, int duration) {
        void encode(FriendlyByteBuf buf) {
            buf.writeUtf(spellId);
            buf.writeVarLong(endTime);
            buf.writeVarInt(duration);
        }

        static CooldownPacket decode(FriendlyByteBuf buf) {
            return new CooldownPacket(buf.readUtf(), buf.readVarLong(), buf.readVarInt());
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().setPacketHandled(true);
            if (spellId.isEmpty()) SpellCooldowns.CLIENT.clear();
            else SpellCooldowns.CLIENT.set(spellId, endTime, duration);
        }
    }

    public record SpellActionPacket(SpellAction action) {
        void encode(FriendlyByteBuf buf) {
            buf.writeByte(action.ordinal());
        }

        static SpellActionPacket decode(FriendlyByteBuf buf) {
            return new SpellActionPacket(SpellAction.byId(buf.readByte()));
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            ctx.get().setPacketHandled(true);
            if (player == null || player.isSpectator()) return;
            if (action == SpellAction.CAST_CANCEL) {
                SpellCaster.cancel(player.serverLevel(), player);
                return;
            }
            ItemStack book = BookLocator.find(player);
            if (book.isEmpty()) {
                player.displayClientMessage(Component.translatable("message.arcanelegacy.no_book"), true);
                return;
            }
            switch (action) {
                case CAST -> SpellBookItem.castSelected(player.serverLevel(), player, book);
                case NEXT_SPELL -> SpellBookItem.cycleSpell(player, book);
                default -> {}
            }
        }
    }
}
