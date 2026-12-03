package com.arcanelegacy.forge.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.shadow.ShadowFusionPlan;
import com.arcanelegacy.shadow.ShadowRules;
import com.arcanelegacy.shadow.ShadowTraits;
import com.arcanelegacy.forge.network.ShadowNet;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static com.arcanelegacy.shadow.FusionLayout.*;

/**
 * 影の合成の画面。ChatGPT で描いたパネル（{@link com.arcanelegacy.shadow.FusionLayout}）の受け口に、
 * 軍団の影（魔物の 3D の姿。どれも受け口に収まる同じ大きさ）・ベースの魔物・合成後の見込みを重ねる。
 *
 * <p>操作: 受け口を左クリックで素材に選ぶ／外す（ベースが無いときはベースにする）、右クリックでベースにする、
 * 窓を押すとベースを外す。「同種」でベースと同じ種類を全部選び、「合成する」でサーバーに頼む。
 * 見込みは common の {@link ShadowFusionPlan}（サーバーの合成と同じ計算）。
 */
public final class ShadowFusionScreen extends Screen {

    private static final ResourceLocation PANEL = new ResourceLocation(ArcaneLegacy.MOD_ID, PANEL_TEXTURE);
    private static final ResourceLocation ICONS = new ResourceLocation(ArcaneLegacy.MOD_ID, ICONS_TEXTURE);

    private static final int TEXT = 0xFFE8DCFF;
    private static final int TEXT_DIM = 0xFF8C7AA8;
    private static final int GLOW = 0xFFD08CFF;
    private static final int GOLD = 0xFFFFD25A;
    private static final int GREEN = 0xFF7CFF7C;
    private static final int HOVER = 0xC0FFFFFF;
    private static final int[] GRADE_COLORS = {0xFFB8B8C8, 0xFF7CC8FF, 0xFFD08CFF, 0xFFFFC24A};

    private List<ShadowFusionPlan.Shadow> shadows;
    private int base;
    private final Set<Integer> picked = new LinkedHashSet<>();
    private int scrollRow;
    /** 合成が済んだ直後の光（tick 数） */
    private int flash;

    private final Map<String, LivingEntity> bodies = new HashMap<>();
    /** 描くと落ちた魔物の種類 */
    private final Set<EntityType<?>> broken = new java.util.HashSet<>();

    private float scale = 1f;
    private int left;
    private int top;

    private ShadowFusionScreen(List<ShadowFusionPlan.Shadow> shadows, int base) {
        super(Component.translatable("arcanelegacy.shadow.screen.title"));
        this.shadows = shadows;
        this.base = find(base) != null ? base : 0;
    }

    /** サーバーから軍団の中身が届いた */
    public static void receive(List<ShadowFusionPlan.Shadow> shadows, int base, boolean open) {
        Minecraft mc = Minecraft.getInstance();
        if (open) {
            mc.setScreen(new ShadowFusionScreen(shadows, base));
        } else if (mc.screen instanceof ShadowFusionScreen screen) {
            screen.shadows = shadows;
            screen.base = screen.find(base) != null ? base : 0;
            screen.picked.clear();
            screen.flash = 20;
            screen.clampScroll();
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ENCHANTMENT_TABLE_USE, 1.0f, 0.8f));
        }
    }

    @Override
    protected void init() {
        double fit = Math.min((width - 8.0) / WIDTH, (height - 8.0) / HEIGHT);
        scale = (float) Math.min(1.0, fit);
        left = Math.round((width - WIDTH * scale) / 2f);
        top = Math.round((height - HEIGHT * scale) / 2f);
        clampScroll();
    }

    @Override
    public void tick() {
        if (flash > 0) {
            flash--;
        }
    }

    // ------------------------------------------------------------------ 描く

    /** 開発用の確認: マウスの位置の代わり（パネルの単位）。null なら本物のマウス */
    private double[] debugMouse;

    public void debugHover(double px, double py) {
        debugMouse = new double[]{px, py};
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (debugMouse != null) {
            mouseX = Math.round(left + (float) debugMouse[0] * scale);
            mouseY = Math.round(top + (float) debugMouse[1] * scale);
        }
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        double px = (mouseX - left) / scale;
        double py = (mouseY - top) / scale;
        ShadowFusionPlan.Shadow b = find(base);
        List<ShadowFusionPlan.Shadow> mats = materials();

        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(left, top, 0);
        pose.scale(scale, scale, 1f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(PANEL, 0, 0, WIDTH, HEIGHT, 0, 0, WIDTH * TEXEL, HEIGHT * TEXEL, WIDTH * TEXEL, HEIGHT * TEXEL);

        centered(g, title, TITLE, TEXT);
        centered(g, b == null ? Component.translatable("arcanelegacy.shadow.screen.choose_base") : name(b),
                NAME, b == null ? TEXT_DIM : TEXT);
        if (b == null) {
            wrapped(g, Component.translatable("arcanelegacy.shadow.screen.hint_base"), PEDESTAL, TEXT_DIM);
        } else if (inside(PEDESTAL, px, py)) {
            g.renderOutline(PEDESTAL[0], PEDESTAL[1], PEDESTAL[2], PEDESTAL[3], 0x60FFFFFF);
        }
        drawInfo(g, b);
        drawSlots(g, px, py);
        drawScroll(g);
        drawResult(g, b, mats);
        drawButtons(g, px, py, b, mats);
        if (flash > 0) {
            int a = flash * 8;
            g.fill(PEDESTAL[0], PEDESTAL[1], PEDESTAL[0] + PEDESTAL[2], PEDESTAL[1] + PEDESTAL[3], (a << 24) | 0xD08CFF);
        }
        if (b != null) {
            drawBase(g, b, px);
        }
        pose.popPose();
        drawTooltip(g, px, py, mouseX, mouseY, b, mats);
    }

    /** ベースの魔物を窓に立たせる（窓に収まる大きさ。マウスのある方へ少し向く） */
    private void drawBase(GuiGraphics g, ShadowFusionPlan.Shadow b, double px) {
        LivingEntity body = body(b.type());
        if (body == null) {
            return;
        }
        float cx = PEDESTAL[0] + PEDESTAL[2] / 2f;
        float y0 = PEDESTAL[1] + 9;
        float h = PEDESTAL_FEET[1] - y0;
        float yaw = (float) Mth.clamp((px - cx) * 1.2, -70, 70);
        renderModel(g, body, cx, y0 + h / 2f, PEDESTAL[2] - 12, h, -yaw);
    }

    private void drawInfo(GuiGraphics g, ShadowFusionPlan.Shadow b) {
        if (b == null) {
            return;
        }
        int x = INFO[0];
        int y = INFO[1];
        g.drawString(font, gradeLine(b.grade(), b.level()), x, y, TEXT, false);
        expBar(g, x, y + 10, INFO[2], b.level(), b.exp());
        // 窓は狭いので体力と攻撃力だけ（防御は吹き出しで）
        g.drawString(font, trim(Component.translatable("arcanelegacy.shadow.screen.stats_short", fmt(b.bonusHealth()),
                fmt(b.bonusDamage())), INFO[2]), x, y + 15, 0xFF9FD8E8, false);
        traitIcons(g, b.traits(), x, y + 25, INFO[2]);
    }

    private void expBar(GuiGraphics g, int x, int y, int w, int level, int exp) {
        g.fill(x, y, x + w, y + 3, 0xFF1A1024);
        float f = level >= ShadowRules.MAX_LEVEL ? 1f : exp / (float) ShadowRules.expToNext(level);
        g.fill(x, y, x + Math.round(w * Math.min(1f, f)), y + 3, level >= ShadowRules.MAX_LEVEL ? GOLD : 0xFF9B5CFF);
    }

    /** 能力の印を並べる（右下に段階の数字） */
    private void traitIcons(GuiGraphics g, Map<String, Integer> traits, int x, int y, int maxWidth) {
        int cx = x;
        for (Map.Entry<String, Integer> t : traits.entrySet()) {
            ShadowTraits.Trait trait = ShadowTraits.Trait.parse(t.getKey());
            if (trait == null) {
                continue;
            }
            if (cx + 9 > x + maxWidth) {
                g.drawString(font, "…", cx, y, TEXT_DIM, false);
                break;
            }
            icon(g, trait.ordinal(), cx, y, 8);
            small(g, String.valueOf(t.getValue()), cx + 6, y + 5, 0xFFFFFFFF);
            cx += 10;
        }
    }

    private void drawSlots(GuiGraphics g, double px, double py) {
        int first = scrollRow * COLUMNS;
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            int[] r = slot(i);
            int index = first + i;
            if (index >= shadows.size()) {
                continue;
            }
            ShadowFusionPlan.Shadow s = shadows.get(index);
            boolean isBase = s.id() == base;
            boolean on = picked.contains(s.id());
            if (on) {
                g.fill(r[0] + 1, r[1] + 1, r[0] + r[2] - 1, r[1] + r[3] - 1, 0x709B5CFF);
            } else if (isBase) {
                g.fill(r[0] + 1, r[1] + 1, r[0] + r[2] - 1, r[1] + r[3] - 1, 0x60FFD25A);
            }
            drawMob(g, s, r);
            // 下の縁に格の色
            g.fill(r[0] + 2, r[1] + r[3] - 2, r[0] + r[2] - 2, r[1] + r[3] - 1, GRADE_COLORS[s.grade().ordinal()]);
            if (s.level() > 0) {
                String lv = "+" + s.level();
                small(g, lv, r[0] + r[2] - 1 - font.width(lv) / 2, r[1] + r[3] - 6, s.level() >= ShadowRules.MAX_LEVEL ? GOLD : 0xFFFFFFFF);
            }
            if (isBase) {
                icon(g, ICON_BASE, r[0] - 1, r[1] - 2, 7);
            } else if (on) {
                icon(g, ICON_CHECK, r[0] + r[2] - 6, r[1] - 1, 7);
            }
            if (s.active()) {
                icon(g, ICON_ACTIVE, r[0], r[1] + r[3] - 7, 6);
            }
            if (on) {
                g.renderOutline(r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, GLOW);
            } else if (isBase) {
                g.renderOutline(r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, GOLD);
            } else if (inside(r, px, py)) {
                g.renderOutline(r[0], r[1], r[2], r[3], HOVER);
            }
        }
    }

    /**
     * 受け口に魔物の 3D の姿を描く。どの魔物も受け口に収まる同じ大きさにそろえる（大きい魔物ほど縮める）。
     * 描けない魔物は名前の頭文字
     */
    private void drawMob(GuiGraphics g, ShadowFusionPlan.Shadow s, int[] r) {
        LivingEntity body = body(s.type());
        if (body != null) {
            // 脚などが当たり判定より外に出る魔物（クモなど）は受け口で切る（切り取りは画面の座標）
            g.enableScissor(Math.round(left + (r[0] + 1) * scale), Math.round(top + (r[1] + 1) * scale),
                    Math.round(left + (r[0] + r[2] - 1) * scale), Math.round(top + (r[1] + r[3] - 1) * scale));
            boolean ok = renderModel(g, body, r[0] + r[2] / 2f, r[1] + r[3] / 2f, r[2] - 3, r[3] - 2, 35f);
            g.disableScissor();
            if (ok) {
                return;
            }
        }
        String c = name(s).getString();
        c = c.isEmpty() ? "?" : c.substring(0, 1).toUpperCase(Locale.ROOT);
        g.drawString(font, c, r[0] + (r[2] - font.width(c)) / 2 + 1, r[1] + 4, TEXT, true);
    }

    /** 魔物の姿を (cx, cy) を中心に、w x h の枠に収まる大きさで、斜め前から描く（パネルの単位） */
    private boolean renderModel(GuiGraphics g, LivingEntity body, float cx, float cy, float w, float h, float yaw) {
        float bw = Math.max(0.3f, body.getBbWidth());
        float bh = Math.max(0.3f, body.getBbHeight());
        // 斜めから見ると幅は少し広がる
        float fit = Math.min(h / bh, w / (bw * 1.3f));
        body.yBodyRot = 180f + yaw;
        body.yBodyRotO = body.yBodyRot;
        body.setYRot(180f + yaw);
        body.yHeadRot = body.getYRot();
        body.yHeadRotO = body.getYRot();
        body.setXRot(0f);
        body.xRotO = 0f;
        org.joml.Quaternionf pose = new org.joml.Quaternionf().rotateZ((float) Math.PI);
        org.joml.Quaternionf camera = new org.joml.Quaternionf().rotateX((float) Math.toRadians(-12));
        pose.mul(camera);
        try {
            PoseStack stack = g.pose();
            stack.pushPose();
            stack.translate(cx, cy + bh * fit / 2f, 0);
            stack.scale(fit, fit, fit);
            InventoryScreen.renderEntityInInventory(g, 0, 0, 1, pose, camera, body);
            stack.popPose();
            return true;
        } catch (RuntimeException e) {
            // 他の MOD の描画で落ちる魔物は頭文字にする（次からも）
            ArcaneLegacy.LOGGER.debug("Cannot render {} in the fusion screen: {}", EntityType.getKey(body.getType()), e.toString());
            broken.add(body.getType());
            return false;
        }
    }

    private void drawScroll(GuiGraphics g) {
        int rows = totalRows();
        if (rows <= ROWS) {
            return;
        }
        int h = Math.max(8, SCROLL[3] * ROWS / rows);
        int y = SCROLL[1] + (SCROLL[3] - h) * scrollRow / Math.max(1, rows - ROWS);
        g.fill(SCROLL[0], y, SCROLL[0] + SCROLL[2], y + h, 0xFFB98CFF);
    }

    private void drawResult(GuiGraphics g, ShadowFusionPlan.Shadow b, List<ShadowFusionPlan.Shadow> mats) {
        int x = RESULT[0];
        int y = RESULT[1];
        if (b == null || mats.isEmpty()) {
            wrapped(g, Component.translatable(b == null ? "arcanelegacy.shadow.screen.hint_base_short"
                    : "arcanelegacy.shadow.screen.hint_pick"), RESULT, TEXT_DIM);
            return;
        }
        ShadowFusionPlan.Outcome o = ShadowFusionPlan.simulate(b, mats);
        MutableComponent line = Component.literal("→ ").withStyle(s -> s.withColor(GLOW & 0xFFFFFF)).append(gradeLine(o.grade(), o.level()));
        g.drawString(font, trim(line, RESULT[2] - 10), x, y, TEXT, false);
        if (o.promoted() > 0) {
            icon(g, ICON_PROMOTE, x + RESULT[2] - 9, y - 1, 9);
        }
        traitIcons(g, o.traits(), x, y + 11, RESULT[2]);
    }

    private void drawButtons(GuiGraphics g, double px, double py, ShadowFusionPlan.Shadow b, List<ShadowFusionPlan.Shadow> mats) {
        boolean same = b != null && shadows.stream().anyMatch(s -> s.id() != base && s.type().equals(b.type()));
        button(g, SAME_BUTTON, Component.translatable("arcanelegacy.shadow.screen.same"), same, px, py);
        Component fuse = mats.isEmpty() ? Component.translatable("arcanelegacy.shadow.screen.fuse")
                : Component.translatable("arcanelegacy.shadow.screen.fuse_n", mats.size());
        button(g, FUSE_BUTTON, fuse, b != null && !mats.isEmpty(), px, py);
    }

    private void button(GuiGraphics g, int[] r, Component text, boolean active, double px, double py) {
        if (!active) {
            g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], 0x80000000);
        } else if (inside(r, px, py)) {
            g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], 0x30FFFFFF);
        }
        centered(g, text, r, active ? 0xFFFFFFFF : TEXT_DIM);
    }

    // ------------------------------------------------------------------ 吹き出し

    private void drawTooltip(GuiGraphics g, double px, double py, int mouseX, int mouseY,
                             ShadowFusionPlan.Shadow b, List<ShadowFusionPlan.Shadow> mats) {
        ShadowFusionPlan.Shadow hovered = slotAt(px, py);
        if (hovered != null) {
            List<Component> lines = describe(hovered);
            if (b != null && hovered.id() != base) {
                boolean same = hovered.type().equals(b.type());
                ShadowTraits.Trait gives = ShadowTraits.Trait.parse(hovered.signature());
                lines.add(Component.empty());
                lines.add(Component.translatable("arcanelegacy.shadow.screen.as_material").withStyle(ChatFormatting.GOLD));
                if (gives != null) {
                    lines.add(Component.literal(" ").append(Component.translatable("arcanelegacy.shadow.screen.gives",
                            Component.translatable(gives.translationKey()))).withStyle(ChatFormatting.YELLOW));
                }
                lines.add(Component.literal(" ").append(stats(
                        ShadowRules.inherit(hovered.baseHealth(), hovered.bonusHealth(), same),
                        ShadowRules.inherit(hovered.baseDamage(), hovered.bonusDamage(), same),
                        ShadowRules.inherit(hovered.baseArmor(), hovered.bonusArmor(), same))).withStyle(ChatFormatting.AQUA));
                if (same) {
                    lines.add(Component.translatable("arcanelegacy.shadow.screen.same_bonus").withStyle(ChatFormatting.GOLD));
                }
            }
            lines.add(Component.translatable(hovered.id() == base ? "arcanelegacy.shadow.screen.click_unbase"
                    : b == null ? "arcanelegacy.shadow.screen.click_base" : "arcanelegacy.shadow.screen.click_pick")
                    .withStyle(ChatFormatting.DARK_GRAY));
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
            return;
        }
        if (b != null && inside(PEDESTAL, px, py)) {
            List<Component> lines = describe(b);
            lines.add(Component.translatable("arcanelegacy.shadow.screen.click_unbase").withStyle(ChatFormatting.DARK_GRAY));
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
            return;
        }
        if (b != null && !mats.isEmpty() && (inside(RESULT, px, py) || inside(FUSE_BUTTON, px, py))) {
            ShadowFusionPlan.Outcome o = ShadowFusionPlan.simulate(b, mats);
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("arcanelegacy.shadow.screen.after", mats.size()).withStyle(ChatFormatting.LIGHT_PURPLE));
            lines.add(gradeLine(o.grade(), o.level()).copy().append(expText(o.level(), o.exp())));
            if (o.promoted() > 0) {
                lines.add(Component.translatable("arcanelegacy.shadow.fuse.promote").withStyle(ChatFormatting.GOLD));
            }
            lines.add(Component.translatable("arcanelegacy.shadow.screen.exp_gain", o.gained()).withStyle(ChatFormatting.GRAY));
            lines.add(stats(o.health(), o.damage(), o.armor()).copy().withStyle(ChatFormatting.AQUA));
            addTraits(lines, o.traits());
            if (inside(FUSE_BUTTON, px, py)) {
                lines.add(Component.translatable("arcanelegacy.shadow.screen.warn").withStyle(ChatFormatting.RED));
            }
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
            return;
        }
        if (inside(SAME_BUTTON, px, py)) {
            g.renderTooltip(font, Component.translatable("arcanelegacy.shadow.fuse.hover_same"), mouseX, mouseY);
        }
    }

    private List<Component> describe(ShadowFusionPlan.Shadow s) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("#" + s.id() + " ").withStyle(ChatFormatting.GRAY).append(name(s).copy().withStyle(ChatFormatting.WHITE)));
        lines.add(gradeLine(s.grade(), s.level()).copy().append(expText(s.level(), s.exp())));
        if (s.active()) {
            lines.add(Component.translatable("arcanelegacy.shadow.list_active").withStyle(ChatFormatting.GREEN));
        }
        lines.add(stats(s.bonusHealth(), s.bonusDamage(), s.bonusArmor()).copy().withStyle(ChatFormatting.AQUA));
        addTraits(lines, s.traits());
        return lines;
    }

    private static void addTraits(List<Component> lines, Map<String, Integer> traits) {
        for (Map.Entry<String, Integer> t : traits.entrySet()) {
            ShadowTraits.Trait trait = ShadowTraits.Trait.parse(t.getKey());
            if (trait != null) {
                lines.add(Component.literal(" ◆ ").withStyle(ChatFormatting.DARK_PURPLE)
                        .append(Component.translatable(trait.translationKey()).withStyle(ChatFormatting.YELLOW))
                        .append(Component.literal(" Lv" + t.getValue()).withStyle(ChatFormatting.WHITE))
                        .append(Component.literal("  ").append(Component.translatable("arcanelegacy.shadow.trait_desc." + trait.id()))
                                .withStyle(ChatFormatting.GRAY)));
            }
        }
    }

    // ------------------------------------------------------------------ 押す

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double px = (mouseX - left) / scale;
        double py = (mouseY - top) / scale;
        ShadowFusionPlan.Shadow s = slotAt(px, py);
        if (s != null) {
            if (button == 1 || base == 0) {
                base = s.id() == base ? 0 : s.id();
                picked.remove(s.id());
            } else if (s.id() == base) {
                base = 0;
                picked.clear();
            } else if (!picked.remove(s.id())) {
                picked.add(s.id());
            }
            click();
            return true;
        }
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (base != 0 && inside(PEDESTAL, px, py)) {
            base = 0;
            picked.clear();
            click();
            return true;
        }
        ShadowFusionPlan.Shadow b = find(base);
        if (b != null && inside(SAME_BUTTON, px, py)) {
            for (ShadowFusionPlan.Shadow o : shadows) {
                if (o.id() != base && o.type().equals(b.type())) {
                    picked.add(o.id());
                }
            }
            click();
            return true;
        }
        if (b != null && inside(FUSE_BUTTON, px, py) && !materials().isEmpty()) {
            click();
            ShadowNet.requestFuse(base, new ArrayList<>(picked));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (delta != 0) {
            scrollRow -= (int) Math.signum(delta);
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private void clampScroll() {
        scrollRow = Mth.clamp(scrollRow, 0, Math.max(0, totalRows() - ROWS));
    }

    private int totalRows() {
        return (shadows.size() + COLUMNS - 1) / COLUMNS;
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.0f));
    }

    // ------------------------------------------------------------------ 小物

    private ShadowFusionPlan.Shadow find(int id) {
        for (ShadowFusionPlan.Shadow s : shadows) {
            if (s.id() == id) {
                return s;
            }
        }
        return null;
    }

    private List<ShadowFusionPlan.Shadow> materials() {
        List<ShadowFusionPlan.Shadow> out = new ArrayList<>();
        picked.removeIf(id -> id == base || find(id) == null);
        for (int id : picked) {
            out.add(find(id));
        }
        return out;
    }

    private ShadowFusionPlan.Shadow slotAt(double px, double py) {
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            int index = scrollRow * COLUMNS + i;
            if (index < shadows.size() && inside(slot(i), px, py)) {
                return shadows.get(index);
            }
        }
        return null;
    }

    private LivingEntity body(String type) {
        LivingEntity cached = bodies.computeIfAbsent(type, k -> {
            if (minecraft.level == null) {
                return null;
            }
            Entity e = EntityType.byString(k).map(t -> t.create(minecraft.level)).orElse(null);
            return e instanceof LivingEntity l ? l : null;
        });
        return cached == null || broken.contains(cached.getType()) ? null : cached;
    }

    private static Component name(ShadowFusionPlan.Shadow s) {
        return EntityType.byString(s.type()).map(EntityType::getDescription).orElse(Component.literal(s.type()));
    }

    private static Component gradeLine(ShadowRules.Grade grade, int level) {
        return Component.translatable(grade.translationKey()).withStyle(st -> st.withColor(GRADE_COLORS[grade.ordinal()] & 0xFFFFFF))
                .append(Component.literal(" +" + level).withStyle(level >= ShadowRules.MAX_LEVEL ? ChatFormatting.GOLD : ChatFormatting.AQUA));
    }

    private static Component expText(int level, int exp) {
        return Component.literal(level >= ShadowRules.MAX_LEVEL ? " (MAX)" : " (" + exp + "/" + ShadowRules.expToNext(level) + ")")
                .withStyle(ChatFormatting.DARK_GRAY);
    }

    private static Component stats(double health, double damage, double armor) {
        return Component.translatable("arcanelegacy.shadow.screen.stats", fmt(health), fmt(damage), fmt(armor));
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, v >= 10 ? "%.0f" : "%.1f", v);
    }

    private static void icon(GuiGraphics g, int index, int x, int y, int size) {
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(0, 0, 3000);
        g.blit(ICONS, x, y, size, size, iconU(index), iconV(index), ICON_CELL, ICON_CELL, ICONS_SIZE, ICONS_SIZE);
        pose.popPose();
    }

    /** 半分の大きさの文字（段階の数字など）。(x, y) は文字の左上 */
    private void small(GuiGraphics g, String text, int x, int y, int color) {
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 3000);
        pose.scale(0.5f, 0.5f, 1f);
        g.drawString(font, text, 0, 0, color, true);
        pose.popPose();
    }

    private void centered(GuiGraphics g, Component text, int[] r, int color) {
        FormattedCharSequence line = trim(text, r[2] - 2);
        g.drawString(font, line, r[0] + (r[2] - font.width(line)) / 2, r[1] + (r[3] - 8) / 2 + (r[3] >= 10 ? 1 : 0), color, true);
    }

    private void wrapped(GuiGraphics g, Component text, int[] r, int color) {
        List<FormattedCharSequence> lines = font.split(text, r[2] - 4);
        int y = r[1] + (r[3] - lines.size() * 9) / 2 + 1;
        for (FormattedCharSequence l : lines) {
            g.drawString(font, l, r[0] + (r[2] - font.width(l)) / 2, y, color, false);
            y += 9;
        }
    }

    private FormattedCharSequence trim(Component text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text.getVisualOrderText();
        }
        FormattedText cut = font.substrByWidth(text, maxWidth - font.width("…"));
        return Language.getInstance().getVisualOrder(FormattedText.composite(cut, Component.literal("…")));
    }

    /** パネルの単位の位置を押す（開発用の確認から使う） */
    public boolean clickPanel(double px, double py, int button) {
        return mouseClicked(left + px * scale, top + py * scale, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
