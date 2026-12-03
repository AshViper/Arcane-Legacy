package com.arcanelegacy.neoforge.item;

import com.arcanelegacy.spell.SpellRank;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import com.arcanelegacy.spell.Spell;
import com.arcanelegacy.spell.SpellBookData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/** スペルの巻物。もう片方の手に魔導書を持って使うと、そのスペルを魔導書に書き込む。 */
public class SpellScrollItem extends Item {
    private final Spell spell;

    public SpellScrollItem(Spell spell, Properties properties) {
        super(properties);
        this.spell = spell;
    }

    public Spell getSpell() {
        return spell;
    }

    public static SpellRank getRank(ItemStack stack) {
        return SpellRank.byIndex(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(SpellRank.SCROLL_KEY));
    }

    public static ItemStack withRank(ItemStack stack, SpellRank rank) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.putInt(SpellRank.SCROLL_KEY, rank.ordinal()));
        return stack;
    }

    /** 名前をランクの色にする */
    @Override
    public Component getName(ItemStack stack) {
        return super.getName(stack).copy().withStyle(style -> style.withColor(getRank(stack).color()));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack scroll = player.getItemInHand(hand);
        InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack book = player.getItemInHand(other);
        if (!(book.getItem() instanceof SpellBookItem)) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.arcanelegacy.need_book"), true);
            return InteractionResultHolder.fail(scroll);
        }

        List<Spell> spells = new ArrayList<>(SpellBookItem.getSpells(book));
        Component name = Component.translatable(spell.translationKey());
        SpellBookData.InscribeResult result = SpellBookData.canInscribe(spells, spell);
        SpellRank rank = getRank(scroll);
        // 書き込み済みでも、より高いランクの巻物なら書き換える（古い巻物は手元に戻る）
        SpellRank old = SpellBookItem.getRank(book, spell);
        boolean upgrade = result == SpellBookData.InscribeResult.ALREADY_KNOWN && rank.compareTo(old) > 0;
        if (result != SpellBookData.InscribeResult.OK && !upgrade) {
            if (!level.isClientSide) {
                player.displayClientMessage(result == SpellBookData.InscribeResult.FULL
                        ? Component.translatable("message.arcanelegacy.book_full")
                        : Component.translatable("message.arcanelegacy.already_known", name), true);
            }
            return InteractionResultHolder.fail(scroll);
        }

        if (!level.isClientSide) {
            if (!upgrade) spells.add(spell);
            SpellBookItem.setSpells(book, spells);
            SpellBookItem.setRank(book, spell, rank);
            SpellBookItem.setSelected(book, spells.indexOf(spell));
            if (!player.getAbilities().instabuild) {
                scroll.shrink(1);
                if (upgrade) player.getInventory().placeItemBackInInventory(withRank(new ItemStack(this), old));
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
            player.displayClientMessage(Component.translatable("message.arcanelegacy.inscribed", name)
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        return InteractionResultHolder.sidedSuccess(scroll, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.arcanelegacy.spell_entry",
                Component.translatable(spell.translationKey()), spell.manaCost()).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.arcanelegacy.rank",
                Component.translatable(getRank(stack).translationKey()), getRank(stack).power())
                .withStyle(style -> style.withColor(getRank(stack).color())));
        tooltip.add(Component.translatable("tooltip.arcanelegacy.element",
                Component.translatable(spell.element().translationKey())).withStyle(ChatFormatting.RED));
        tooltip.add(Component.translatable("tooltip.arcanelegacy.desc." + spell.name()).withStyle(ChatFormatting.GRAY));
        SpellRank next = getRank(stack).next();
        if (next != null) {
            tooltip.add(Component.translatable("tooltip.arcanelegacy.upgrade",
                    Component.translatable(next.translationKey()),
                    Component.translatable("item." + next.material().replace(':', '.')),
                    next.materialCount()).withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("tooltip.arcanelegacy.scroll_usage").withStyle(ChatFormatting.DARK_GRAY));
    }
}
