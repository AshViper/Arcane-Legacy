package com.arcanelegacy.neoforge.client;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.neoforge.item.SpellBookItem;
import com.arcanelegacy.neoforge.magic.BookLocator;
import com.arcanelegacy.mana.ClientMana;
import com.arcanelegacy.spell.ClientCasting;
import com.arcanelegacy.spell.Spell;
import com.arcanelegacy.spell.SpellCooldowns;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 装備中（または手に持った）魔導書のスペルを、ホットバーの左隣に 5 列のグリッドでアイコンを並べる。
 * 選択中は金枠、それ以外は暗く、クールダウン中のスペルには下から暗幕を掛ける（スペルごと）。
 * 魔導書の中身は Curios / インベントリの同期でクライアントにも届いているので通信は不要。
 * ホットバーの右隣には魔力ゲージ（枠＋中身を残量の割合だけ切り出して重ねる）。魔力はサーバーから同期（ClientMana）。
 */
public final class SpellHud {
    private static final int ICON = 16;
    private static final int CAST_W = 100;
    private static final int CAST_H = 6;
    private static final int STEP = 18;
    /** 横の列数（5×3 の横長グリッド。端数の行は中央ぞろえ） */
    private static final int COLS = 5;
    /** ホットバーとの隙間 */
    private static final int GAP = 4;
    /** オフハンド枠（ホットバー左隣）の幅 */
    private static final int OFFHAND_WIDTH = 29;
    private static final int FRAME_COLOR = 0xFFFFC94A;
    private static final int BACK_COLOR = 0x90000000;
    private static final int COOLDOWN_COLOR = 0xA0000000;
    private static final Map<String, ResourceLocation> ICONS = new HashMap<>();

    private static final ResourceLocation GAUGE_FRAME =
            ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "textures/gui/mana_gauge_frame.png");
    private static final ResourceLocation GAUGE_FILL =
            ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, "textures/gui/mana_gauge_fill.png");
    private static final int GAUGE_W = 80;
    private static final int GAUGE_H = 11;
    /** 中身（魔力の液体）が入る溝の左端・右端（テクスチャ内の x、両端含む） */
    private static final int CHANNEL_X0 = 9;
    private static final int CHANNEL_X1 = 75;

    private SpellHud() {}

    public static void render(GuiGraphics g, int screenWidth, int screenHeight, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator()) return;
        ItemStack book = BookLocator.find(player);
        renderCastBar(g, player, book, screenWidth, screenHeight, partialTick);
        if (book.isEmpty()) return;
        renderManaGauge(g, player, screenWidth, screenHeight);
        List<Spell> spells = SpellBookItem.getSpells(book);
        if (spells.isEmpty()) return;

        int selected = SpellBookItem.getSelected(book);
        long gameTime = player.level().getGameTime();

        // ホットバー左端。右利きでオフハンドに物があるとその枠が左にあるので、さらに左へ寄せる
        int right = screenWidth / 2 - 91 - GAP;
        if (!player.getOffhandItem().isEmpty() && player.getMainArm() == HumanoidArm.RIGHT) right -= OFFHAND_WIDTH;
        int yBottom = screenHeight - 19;
        int gridLeft = right - COLS * STEP + (STEP - ICON);
        int rows = (spells.size() + COLS - 1) / COLS;

        // 左上から右へ、COLS 個ごとに折り返す。最後の行が埋まらないときは中央ぞろえ
        for (int i = 0; i < spells.size(); i++) {
            int row = i / COLS;
            int inRow = Math.min(COLS, spells.size() - row * COLS);
            int x = gridLeft + (COLS - inRow) * STEP / 2 + (i % COLS) * STEP;
            int y = yBottom - (rows - 1 - row) * STEP;
            boolean isSelected = i == selected;
            g.fill(x - 1, y - 1, x + ICON + 1, y + ICON + 1, BACK_COLOR);
            if (!isSelected) g.setColor(0.55F, 0.55F, 0.55F, 1F);
            g.blit(icon(spells.get(i)), x, y, 0, 0, ICON, ICON, ICON, ICON);
            g.setColor(1F, 1F, 1F, 1F);
            float cooldown = SpellCooldowns.CLIENT.percent(spells.get(i).id(), gameTime, partialTick);
            if (cooldown > 0) {
                int h = Math.round(ICON * cooldown);
                g.fill(x, y + ICON - h, x + ICON, y + ICON, COOLDOWN_COLOR);
            }
            // 下端の線でランクを示す
            g.fill(x, y + ICON - 1, x + ICON, y + ICON, 0xFF000000 | SpellBookItem.getRank(book, spells.get(i)).color());
            if (isSelected) frame(g, x - 1, y - 1, ICON + 2);
        }
    }

    /** 照準の少し下に、唱え終わるまでの残り時間を減っていくゲージと秒数で出す */
    private static void renderCastBar(GuiGraphics g, Player player, ItemStack book, int screenWidth,
                                      int screenHeight, float partialTick) {
        long gameTime = player.level().getGameTime();
        float progress = ClientCasting.progress(player.getId(), gameTime, partialTick);
        if (progress < 0F) return;
        int color = FRAME_COLOR;
        if (!book.isEmpty()) {
            List<Spell> spells = SpellBookItem.getSpells(book);
            if (!spells.isEmpty()) color = 0xFF000000 | spells.get(SpellBookItem.getSelected(book)).color();
        }
        int x = screenWidth / 2 - CAST_W / 2;
        int y = screenHeight / 2 + 18;
        // 白枠 → 黒地 → 残り時間。暗い所でも明るい所でも見えるようにする
        g.fill(x - 2, y - 2, x + CAST_W + 2, y + CAST_H + 2, 0xE0FFFFFF);
        g.fill(x - 1, y - 1, x + CAST_W + 1, y + CAST_H + 1, 0xFF000000);
        int left = Math.round(CAST_W * (1F - progress));
        g.fill(x, y, x + left, y + CAST_H, color);
        g.fill(x, y, x + left, y + 2, 0x80FFFFFF);
        String seconds = String.format(java.util.Locale.ROOT, "%.1f",
                ClientCasting.remainingTicks(player.getId(), gameTime, partialTick) / 20F);
        g.drawCenteredString(Minecraft.getInstance().font, seconds, screenWidth / 2, y + CAST_H + 4, 0xFFFFFFFF);
    }

    private static void renderManaGauge(GuiGraphics g, Player player, int screenWidth, int screenHeight) {
        // ホットバー右端。左利きでオフハンドに物があるとその枠が右にあるので、さらに右へ
        int x = screenWidth / 2 + 91 + GAP;
        if (!player.getOffhandItem().isEmpty() && player.getMainArm() == HumanoidArm.LEFT) x += OFFHAND_WIDTH;
        x = Math.min(x, screenWidth - GAUGE_W - 2);
        int y = screenHeight - 16;

        g.blit(GAUGE_FRAME, x, y, 0, 0, GAUGE_W, GAUGE_H, GAUGE_W, GAUGE_H);
        int channel = CHANNEL_X1 - CHANNEL_X0 + 1;
        int filled = Math.round(channel * ClientMana.ratio());
        if (filled > 0) {
            int w = CHANNEL_X0 + filled;
            g.blit(GAUGE_FILL, x, y, 0, 0, w, GAUGE_H, GAUGE_W, GAUGE_H);
        }
    }

    private static void frame(GuiGraphics g, int x, int y, int size) {
        g.fill(x, y, x + size, y + 1, FRAME_COLOR);
        g.fill(x, y + size - 1, x + size, y + size, FRAME_COLOR);
        g.fill(x, y, x + 1, y + size, FRAME_COLOR);
        g.fill(x + size - 1, y, x + size, y + size, FRAME_COLOR);
    }

    private static ResourceLocation icon(Spell spell) {
        return ICONS.computeIfAbsent(spell.id(),
                id -> ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, spell.iconPath()));
    }
}
