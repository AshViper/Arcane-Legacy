package com.arcanelegacy.neoforge.network;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.input.SpellAction;
import com.arcanelegacy.mana.ClientMana;
import com.arcanelegacy.spell.ClientCasting;
import com.arcanelegacy.spell.SpellCooldowns;
import com.arcanelegacy.neoforge.item.SpellBookItem;
import com.arcanelegacy.neoforge.magic.BookLocator;
import com.arcanelegacy.neoforge.magic.SpellCaster;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** クライアント → サーバーの通信（キー操作による発動・切替）。 */
public final class ModNetwork {
    private ModNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToServer(SpellActionPayload.TYPE, SpellActionPayload.CODEC, ModNetwork::handle)
                .playToClient(CooldownPayload.TYPE, CooldownPayload.CODEC, (payload, ctx) -> {
                    if (payload.spellId().isEmpty()) SpellCooldowns.CLIENT.clear();
                    else SpellCooldowns.CLIENT.set(payload.spellId(), payload.endTime(), payload.duration());
                })
                .playToClient(ManaPayload.TYPE, ManaPayload.CODEC, (payload, ctx) -> ClientMana.set(payload.mana(), payload.max()))
                .playToClient(CastingPayload.TYPE, CastingPayload.CODEC,
                        (payload, ctx) -> ClientCasting.set(payload.entityId(), payload.castTicks()));
    }

    public static void sendMana(ServerPlayer player, int mana, int max) {
        if (player.connection == null) return;
        PacketDistributor.sendToPlayer(player, new ManaPayload(mana, max));
    }

    /** 本人と周りのプレイヤーに詠唱の開始（castTicks が 0 なら中断）を知らせる */
    public static void sendCasting(ServerPlayer player, int castTicks) {
        if (player.connection == null) return;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new CastingPayload(player.getId(), castTicks));
    }

    /** サーバー → クライアント：詠唱（腕のポーズと詠唱ゲージ用） */
    public record CastingPayload(int entityId, int castTicks) implements CustomPacketPayload {
        public static final Type<CastingPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "casting"));
        public static final StreamCodec<ByteBuf, CastingPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, CastingPayload::entityId,
                ByteBufCodecs.VAR_INT, CastingPayload::castTicks,
                CastingPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** サーバー → クライアント：魔力（ゲージ表示用） */
    public record ManaPayload(int mana, int max) implements CustomPacketPayload {
        public static final Type<ManaPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "mana"));
        public static final StreamCodec<ByteBuf, ManaPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, ManaPayload::mana,
                ByteBufCodecs.VAR_INT, ManaPayload::max,
                ManaPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** spellId が空なら、クライアントのクールダウン表示を全部消す */
    public static void sendCooldown(ServerPlayer player, String spellId, long endTime, int duration) {
        if (player.connection == null) return;
        PacketDistributor.sendToPlayer(player, new CooldownPayload(spellId, endTime, duration));
    }

    /** サーバー → クライアント：スペルのクールダウン（HUD 表示用） */
    public record CooldownPayload(String spellId, long endTime, int duration) implements CustomPacketPayload {
        public static final Type<CooldownPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "cooldown"));
        public static final StreamCodec<ByteBuf, CooldownPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, CooldownPayload::spellId,
                ByteBufCodecs.VAR_LONG, CooldownPayload::endTime,
                ByteBufCodecs.VAR_INT, CooldownPayload::duration,
                CooldownPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private static void handle(SpellActionPayload payload, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player) || player.isSpectator()) return;
        if (payload.action() == SpellAction.CAST_CANCEL) {
            SpellCaster.cancel(player.serverLevel(), player);
            return;
        }
        ItemStack book = BookLocator.find(player);
        if (book.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.arcanelegacy.no_book"), true);
            return;
        }
        switch (payload.action()) {
            case CAST -> SpellBookItem.castSelected(player.serverLevel(), player, book);
            case NEXT_SPELL -> SpellBookItem.cycleSpell(player, book);
            default -> {}
        }
    }

    public record SpellActionPayload(SpellAction action) implements CustomPacketPayload {
        public static final Type<SpellActionPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "spell_action"));
        public static final StreamCodec<ByteBuf, SpellActionPayload> CODEC = ByteBufCodecs.VAR_INT.map(
                id -> new SpellActionPayload(SpellAction.byId(id)), p -> p.action().ordinal());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
