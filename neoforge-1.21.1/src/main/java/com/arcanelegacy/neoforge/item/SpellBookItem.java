package com.arcanelegacy.neoforge.item;

import com.arcanelegacy.spell.SpellRank;
import com.arcanelegacy.neoforge.magic.CooldownHandler;
import com.arcanelegacy.neoforge.menu.SpellBookMenu;
import com.arcanelegacy.neoforge.magic.ManaHandler;
import com.arcanelegacy.neoforge.magic.SpellCaster;
import com.arcanelegacy.mana.ManaRules;
import com.arcanelegacy.spell.Spell;
import com.arcanelegacy.spell.SpellBookData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

/** 魔導書。使用（右クリック）でスペル設定画面を開く。発動・切替は R / G キー。 */
public class SpellBookItem extends Item {
    public SpellBookItem(Properties properties) {
        super(properties);
    }

    public static List<Spell> getSpells(ItemStack stack) {
        return SpellBookData.parse(tag(stack).getString(SpellBookData.SPELLS_KEY));
    }

    public static void setSpells(ItemStack stack, List<Spell> spells) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.putString(SpellBookData.SPELLS_KEY, SpellBookData.encode(spells)));
    }

    public static SpellRank getRank(ItemStack stack, Spell spell) {
        return SpellRank.byIndex(tag(stack).getInt(SpellRank.BOOK_KEY_PREFIX + spell.name()));
    }

    public static void setRank(ItemStack stack, Spell spell, SpellRank rank) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.putInt(SpellRank.BOOK_KEY_PREFIX + spell.name(), rank.ordinal()));
    }

    public static int getSelected(ItemStack stack) {
        return SpellBookData.clampSelected(getSpells(stack), tag(stack).getInt(SpellBookData.SELECTED_KEY));
    }

    public static void setSelected(ItemStack stack, int index) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.putInt(SpellBookData.SELECTED_KEY, index));
    }

    /** 読み取り専用のコピー（1.21 ではアイテムの NBT は CUSTOM_DATA コンポーネント） */
    private static CompoundTag tag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(
                    new SimpleMenuProvider((id, inventory, p) -> new SpellBookMenu(id, inventory, hand),
                            Component.translatable("container.arcanelegacy.spell_book")),
                    buf -> buf.writeEnum(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** 選択中のスペルを次へ（サーバー側）。右クリックとキー操作の共通処理。 */
    public static boolean cycleSpell(Player player, ItemStack stack) {
        List<Spell> spells = getSpells(stack);
        if (spells.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.arcanelegacy.no_spell"), true);
            return false;
        }
        int next = SpellBookData.clampSelected(spells, getSelected(stack) + 1);
        setSelected(stack, next);
        player.displayClientMessage(Component.translatable("message.arcanelegacy.selected",
                Component.translatable(spells.get(next).translationKey())).withStyle(ChatFormatting.GOLD), true);
        return true;
    }

    /** 選択中のスペルを発動（サーバー側）。魔力・クールダウンを確認する。右クリックとキー操作の共通処理。 */
    public static boolean castSelected(ServerLevel level, Player player, ItemStack stack) {
        List<Spell> spells = getSpells(stack);
        if (spells.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.arcanelegacy.no_spell"), true);
            return false;
        }
        Spell spell = spells.get(getSelected(stack));
        if (!CooldownHandler.isReady(player, spell)) return false;

        boolean creative = player.getAbilities().instabuild;
        int mana = ManaHandler.getMana(player);
        if (!creative && mana < spell.manaCost()) {
            player.displayClientMessage(Component.translatable("message.arcanelegacy.not_enough_mana",
                    spell.manaCost(), mana).withStyle(ChatFormatting.RED), true);
            return false;
        }
        if (!SpellCaster.cast(level, player, spell, getRank(stack, spell))) return false;

        if (!creative) {
            mana -= spell.manaCost();
            ManaHandler.setMana(player, mana);
        }
        player.displayClientMessage(Component.translatable("message.arcanelegacy.cast",
                Component.translatable(spell.translationKey()), mana, ManaRules.MAX_MANA).withStyle(ChatFormatting.AQUA), true);
        return true;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return !getSpells(stack).isEmpty();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        List<Spell> spells = getSpells(stack);
        if (spells.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.arcanelegacy.empty").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.arcanelegacy.spells").withStyle(ChatFormatting.GRAY));
            int selected = getSelected(stack);
            for (int i = 0; i < spells.size(); i++) {
                Spell s = spells.get(i);
                tooltip.add(Component.literal(i == selected ? "> " : "  ")
                        .append(Component.translatable("tooltip.arcanelegacy.spell_entry",
                                Component.translatable(s.translationKey()), s.manaCost()))
                        .withStyle(i == selected ? ChatFormatting.GOLD : ChatFormatting.GRAY)
                        .append(Component.literal(" [")
                                .append(Component.translatable(getRank(stack, s).translationKey()))
                                .append("]")
                                .withStyle(style -> style.withColor(getRank(stack, s).color()))));
            }
        }
        tooltip.add(Component.translatable("tooltip.arcanelegacy.book_usage").withStyle(ChatFormatting.DARK_GRAY));
    }
}
