package com.arcanelegacy.forge.client;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.forge.menu.SpellBookMenu;
import com.arcanelegacy.spell.SpellBookData;
import com.arcanelegacy.spell.SpellBookLayout;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** 魔導書スクリーン。背景は textures/gui/spell_book.png、マスの枠はここで描く。 */
public class SpellBookScreen extends AbstractContainerScreen<SpellBookMenu> {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "textures/gui/spell_book.png");
    private static final int TEXT_COLOR = 0xFFE9C4;
    /** タイトルは羊皮紙の上に載るので濃い茶色 */
    private static final int TITLE_COLOR = 0x3B2A14;

    public SpellBookScreen(SpellBookMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = SpellBookLayout.WIDTH;
        this.imageHeight = SpellBookLayout.HEIGHT;
        this.titleLabelY = SpellBookLayout.TITLE_Y;
        this.inventoryLabelY = SpellBookLayout.INVENTORY_LABEL_Y;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, SpellBookLayout.WIDTH, SpellBookLayout.HEIGHT,
                0, 0, SpellBookLayout.TEXTURE_WIDTH, SpellBookLayout.TEXTURE_HEIGHT,
                SpellBookLayout.TEXTURE_WIDTH, SpellBookLayout.TEXTURE_HEIGHT);
        for (int i = 0; i < menu.slots.size(); i++) {
            var slot = menu.slots.get(i);
            drawSlotFrame(graphics, leftPos + slot.x, topPos + slot.y, i < SpellBookData.MAX_SPELLS);
        }
    }

    private static void drawSlotFrame(GuiGraphics g, int x, int y, boolean spellSlot) {
        int edge = spellSlot ? 0xFFC9A24B : 0xFF4A2418;
        int inner = spellSlot ? 0xCC1E0E08 : 0xAA120804;
        g.fill(x - 1, y - 1, x + 17, y + 17, edge);
        g.fill(x, y, x + 16, y + 16, inner);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 16, titleLabelY, TITLE_COLOR, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT_COLOR, true);
    }
}
