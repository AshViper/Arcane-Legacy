package com.arcanelegacy.neoforge.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.neoforge.shadow.ShadowParticleTypes;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * 専用ボスの粒子の見た目と動き。絵は ChatGPT の発光のドット絵（明るさ = 不透明度）なので、どれも暗い所でも光る。
 * 動きは種類ごとの {@link Style}。平らな 2 つ（衝撃の輪・地面の印）は地面に寝かせて描く。
 */
@EventBusSubscriber(modid = ArcaneLegacy.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ShadowParticles {

    private ShadowParticles() {
    }

    /** 粒子の種類ごとの動き */
    enum Style {
        MOTE, SPARK, RUNE, SLASH, BURST, SHARD, FLAME, SMOKE, BLADE, SHOCKWAVE, GROUND_SIGIL,
        // SS の大ボス（超越神）の技（2026-11-25、ChatGPT のシート）
        SS_BEAM, SS_FLARE, SS_VOID, SS_METEOR, SS_TRAIL, SS_PILLAR, SS_RIFT, SS_LASER, SS_RING, SS_BLAST, SS_CIRCLE,
        SS_DEBRIS;

        /** 平らに寝かせて描く */
        boolean flat() {
            return this == SHOCKWAVE || this == GROUND_SIGIL || this == SS_RING || this == SS_CIRCLE;
        }

        /** 減らしても見た目が崩れない細かい粒子（混んだ tick は捨てる） */
        boolean minor() {
            return this == MOTE || this == SPARK || this == SHARD || this == FLAME || this == SMOKE || this == RUNE
                    || this == SS_LASER || this == SS_TRAIL || this == SS_DEBRIS;
        }

        /** 画面を大きく覆う半透明の粒子（重ね塗りが重い）。予兆の輪・印は含めない（避ける手がかり） */
        boolean heavy() {
            return this == SS_BEAM || this == SS_PILLAR || this == SS_BLAST || this == SS_FLARE || this == SS_VOID
                    || this == SS_RIFT || this == SS_METEOR || this == BLADE || this == BURST || this == SLASH;
        }

        /** 大きいので画面の外の判定を広げる・外さない */
        boolean big() {
            return flat() || this == BLADE || this == SS_PILLAR || this == SS_BLAST || this == SS_VOID
                    || this == SS_FLARE || this == SS_RIFT || this == SS_BEAM || this == SS_METEOR;
        }
    }

    @SubscribeEvent
    public static void onRegister(RegisterParticleProvidersEvent event) {
        // 影の軍団: 動きは既存の粒子と同じで、絵だけ影のもの
        reg(event, ShadowParticleTypes.SHADOW_WISP.get(), Style.FLAME);
        reg(event, ShadowParticleTypes.SHADOW_SMOKE.get(), Style.SMOKE);
        reg(event, ShadowParticleTypes.SHADOW_CIRCLE.get(), Style.GROUND_SIGIL);
        reg(event, ShadowParticleTypes.SHADOW_EYE.get(), Style.SS_RIFT);
        reg(event, ShadowParticleTypes.SHADOW_SPARK.get(), Style.MOTE);
        reg(event, ShadowParticleTypes.SHADOW_BURST.get(), Style.BURST);
        reg(event, ShadowParticleTypes.SHADOW_RUNE.get(), Style.RUNE);
    }

    private static void reg(RegisterParticleProvidersEvent event, SimpleParticleType type, Style style) {
        event.registerSpriteSet(type, sprites -> new Provider(sprites, style));
    }

    /** 1 tick に作る粒子の上限（細かい粒子・大きな半透明の粒子）。超えた分は作らない（軽量化 2026-11-29） */
    private static final int MINOR_PER_TICK = 220;
    private static final int HEAVY_PER_TICK = 48;
    private static long budgetTick = Long.MIN_VALUE;
    private static int minorThisTick;
    private static int heavyThisTick;

    private static boolean allow(ClientLevel level, Style style) {
        long now = level.getGameTime();
        if (now != budgetTick) {
            budgetTick = now;
            minorThisTick = 0;
            heavyThisTick = 0;
        }
        if (style.minor()) {
            return ++minorThisTick <= MINOR_PER_TICK;
        }
        if (style.heavy()) {
            return ++heavyThisTick <= HEAVY_PER_TICK;
        }
        return true;
    }

    record Provider(SpriteSet sprites, Style style) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xd, double yd, double zd) {
            if (!allow(level, style)) {
                return null;
            }
            return new ShadowParticle(level, x, y, z, xd, yd, zd, sprites, style);
        }
    }

    static final class ShadowParticle extends TextureSheetParticle {
        private final Style style;
        private final float baseSize;
        private final float spin;
        /** 平らな粒子の届く半径・光の剣の大きさ */
        private final float span;
        /** 衝撃の輪を広げずにそのままの大きさで描く（寿命を負で送ったとき。縮む輪を送り直しで見せる） */
        private boolean fixed;

        ShadowParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
                     SpriteSet sprites, Style style) {
            super(level, x, y, z, 0, 0, 0);
            this.style = style;
            pickSprite(sprites);
            hasPhysics = false;
            gravity = 0;
            float r = random.nextFloat();
            float span = 1;
            float size;
            float spin = 0;
            switch (style) {
                case MOTE -> {
                    lifetime = 14 + random.nextInt(10);
                    size = 0.12f + r * 0.12f;
                    friction = 0.9f;
                    setVel(xd, yd + 0.01, zd);
                }
                case SPARK -> {
                    lifetime = 8 + random.nextInt(8);
                    size = 0.14f + r * 0.16f;
                    friction = 0.82f;
                    setVel(xd, yd, zd);
                    spin = (random.nextFloat() - 0.5f) * 0.3f;
                }
                case RUNE -> {
                    lifetime = 22 + random.nextInt(8);
                    size = 0.35f + r * 0.25f;
                    friction = 0.85f;
                    setVel(xd * 0.3, 0.02 + yd * 0.2, zd * 0.3);
                    spin = (random.nextFloat() - 0.5f) * 0.12f;
                }
                case SLASH -> {
                    lifetime = 6 + random.nextInt(3);
                    size = 1.1f + r * 0.7f;
                    friction = 0.6f;
                    setVel(0, 0, 0);
                    roll = random.nextFloat() * Mth.TWO_PI;
                    spin = (random.nextBoolean() ? 1 : -1) * 0.25f;
                }
                case BURST -> {
                    lifetime = 7 + random.nextInt(3);
                    size = 1.2f + r * 0.8f;
                    setVel(0, 0, 0);
                    roll = random.nextFloat() * Mth.TWO_PI;
                }
                case SHARD -> {
                    lifetime = 18 + random.nextInt(14);
                    size = 0.14f + r * 0.14f;
                    friction = 0.9f;
                    gravity = 0.02f;
                    setVel(xd, yd + 0.04, zd);
                    roll = random.nextFloat() * Mth.TWO_PI;
                    spin = (random.nextFloat() - 0.5f) * 0.5f;
                }
                case FLAME -> {
                    lifetime = 16 + random.nextInt(10);
                    size = 0.2f + r * 0.18f;
                    friction = 0.92f;
                    setVel(xd * 0.5, 0.03 + Math.abs(yd) * 0.5, zd * 0.5);
                }
                case SMOKE -> {
                    lifetime = 30 + random.nextInt(20);
                    size = 0.5f + r * 0.5f;
                    friction = 0.94f;
                    setVel(xd, 0.015 + yd * 0.5, zd);
                    roll = random.nextFloat() * Mth.TWO_PI;
                    spin = (random.nextFloat() - 0.5f) * 0.06f;
                }
                case BLADE -> {
                    // 数 0 で送る: xd = 大きさ。上から落ちて地面に刺さり、光って消える
                    span = (float) Math.max(0.5, xd);
                    lifetime = 16;
                    size = span;
                    setVel(0, -0.9, 0);
                    this.y += 3.6;
                    this.yo = this.y;
                }
                case SHOCKWAVE -> {
                    // 数 0 で送る: xd = 届く半径、yd = 寿命
                    span = (float) Math.max(0.5, xd);
                    lifetime = (int) Math.max(4, yd);
                    size = 0.3f;
                    setVel(0, 0, 0);
                }
                case GROUND_SIGIL -> {
                    span = (float) Math.max(0.5, xd);
                    lifetime = (int) Math.max(4, yd);
                    size = span;
                    setVel(0, 0, 0);
                    roll = random.nextFloat() * Mth.TWO_PI;
                    spin = 0.04f;
                }
                // ---- SS の大ボス
                case SS_BEAM, SS_METEOR -> {
                    // 毎 tick 送り直す: 短い命で途切れない光
                    span = (float) Math.max(0.3, xd);
                    lifetime = 3;
                    size = span;
                    setVel(0, 0, 0);
                    roll = random.nextFloat() * Mth.TWO_PI;
                    if (style == Style.SS_METEOR) {
                        roll = 0; // 絵は右下へ向かう
                    }
                }
                case SS_FLARE, SS_VOID, SS_PILLAR, SS_RIFT, SS_BLAST -> {
                    span = (float) Math.max(0.3, xd);
                    lifetime = (int) Math.max(3, yd);
                    size = span;
                    setVel(0, 0, 0);
                    roll = style == Style.SS_PILLAR || style == Style.SS_RIFT ? 0 : random.nextFloat() * Mth.TWO_PI;
                    spin = style == Style.SS_FLARE ? 0.05f : style == Style.SS_VOID ? 0.02f : 0;
                }
                case SS_RING, SS_CIRCLE -> {
                    span = (float) Math.max(0.5, xd);
                    fixed = style == Style.SS_RING && yd < 0;
                    lifetime = fixed ? (int) Math.max(2, -yd) : (int) Math.max(4, yd);
                    size = span;
                    setVel(0, 0, 0);
                    roll = random.nextFloat() * Mth.TWO_PI;
                    spin = style == Style.SS_CIRCLE ? 0.03f : 0.08f;
                }
                case SS_TRAIL -> {
                    lifetime = 10 + random.nextInt(6);
                    size = 0.8f + r * 0.7f;
                    friction = 0.9f;
                    setVel(xd, yd, zd);
                }
                case SS_LASER -> {
                    lifetime = 5 + random.nextInt(3);
                    size = 0.35f + r * 0.3f;
                    friction = 0.8f;
                    setVel(xd, yd, zd);
                    roll = random.nextFloat() * Mth.TWO_PI;
                }
                case SS_DEBRIS -> {
                    lifetime = 30 + random.nextInt(15);
                    size = 0.5f + r * 0.6f;
                    friction = 0.98f;
                    gravity = 0.9f;
                    hasPhysics = true;
                    setVel(xd, yd, zd);
                    roll = random.nextFloat() * Mth.TWO_PI;
                    spin = (random.nextFloat() - 0.5f) * 0.3f;
                }
                default -> size = 0.2f;
            }
            this.baseSize = size;
            this.quadSize = size;
            this.spin = spin;
            this.span = span;
            this.alpha = style.flat() || style == Style.RUNE ? 0 : 1;
        }

        private void setVel(double x, double y, double z) {
            this.xd = x;
            this.yd = y;
            this.zd = z;
        }

        @Override
        public void tick() {
            oRoll = roll;
            roll += spin;
            if (style == Style.BLADE && age >= 4) {
                yd = 0; // 刺さった
            }
            super.tick();
            float t = (float) age / lifetime;
            switch (style) {
                case MOTE, SPARK, SHARD -> {
                    alpha = 1 - t * t;
                    quadSize = baseSize * (1 - t * 0.5f);
                }
                case FLAME -> {
                    alpha = 1 - t;
                    quadSize = baseSize * (1 - t * 0.7f);
                }
                case SMOKE -> {
                    alpha = 0.85f * (1 - t);
                    quadSize = baseSize * (1 + t * 0.8f);
                }
                case RUNE -> {
                    alpha = t < 0.2f ? t / 0.2f : 1 - (t - 0.2f) / 0.8f;
                    quadSize = baseSize * (0.6f + t * 0.8f);
                }
                case SLASH -> {
                    alpha = 1 - t;
                    quadSize = baseSize * (0.8f + t * 0.5f);
                }
                case BURST -> {
                    alpha = 1 - t * t;
                    quadSize = baseSize * (0.5f + t * 1.0f);
                }
                case BLADE -> alpha = age < 6 ? 1 : 1 - (age - 6f) / (lifetime - 6f);
                case SHOCKWAVE -> {
                    // 速く広がって遅くなる
                    float e = 1 - (1 - t) * (1 - t) * (1 - t);
                    quadSize = 0.3f + (span - 0.3f) * e;
                    alpha = t < 0.1f ? t / 0.1f : 1 - (t - 0.1f) / 0.9f;
                }
                case SS_BEAM, SS_METEOR -> alpha = 1;
                case SS_FLARE -> {
                    alpha = 1 - t * t;
                    quadSize = baseSize * (t < 0.2f ? 0.4f + 3f * t : 1.0f - (t - 0.2f) * 0.4f);
                }
                case SS_VOID -> {
                    alpha = t > 0.85f ? (1 - t) / 0.15f : 1;
                    quadSize = baseSize * (0.95f + 0.05f * Mth.sin(age * 0.6f));
                }
                case SS_PILLAR -> alpha = t < 0.15f ? t / 0.15f : 1 - (t - 0.15f) / 0.85f;
                case SS_RIFT -> alpha = (1 - t) * (0.6f + 0.4f * Mth.sin(age * 1.7f));
                case SS_BLAST -> {
                    alpha = 1 - t * t;
                    quadSize = baseSize * (0.3f + 0.9f * (1 - (1 - t) * (1 - t)));
                }
                case SS_RING -> {
                    if (fixed) {
                        // 内側まで光る絵なので薄めに（濃いと闘技場が白く塗りつぶされて見えない）
                        quadSize = span;
                        alpha = 0.5f;
                        return;
                    }
                    float e = 1 - (1 - t) * (1 - t);
                    quadSize = span * (0.15f + 0.85f * e);
                    alpha = t < 0.1f ? t / 0.1f : 1 - (t - 0.1f) / 0.9f;
                }
                case SS_CIRCLE -> {
                    float pulse = 0.8f + 0.2f * Mth.sin(age * (0.25f + t * 0.8f));
                    alpha = (t < 0.12f ? t / 0.12f : t > 0.9f ? (1 - t) / 0.1f : 1) * pulse;
                    quadSize = span * (t < 0.12f ? 0.5f + 0.5f * t / 0.12f : 1);
                }
                case SS_TRAIL, SS_LASER -> {
                    alpha = 1 - t;
                    quadSize = baseSize * (1 - t * 0.6f);
                }
                case SS_DEBRIS -> alpha = t > 0.8f ? (1 - t) / 0.2f : 1;
                case GROUND_SIGIL -> {
                    // 現れて、落ちる直前ほど強く明滅する
                    float pulse = 0.75f + 0.25f * Mth.sin(age * (0.3f + t * 0.9f));
                    alpha = (t < 0.15f ? t / 0.15f : 1) * pulse;
                    quadSize = span * (t < 0.15f ? 0.6f + 0.4f * t / 0.15f : 1);
                }
                default -> {
                }
            }
        }

        /**
         * 画面外の判定に使う箱。平らな粒子・光の剣は中心が画面外（足元など）でも絵が見えるので、
         * 広がる大きさぶん箱を広げる（小さな既定の箱のままだと消える）
         */
        @Override
        public net.minecraft.world.phys.AABB getRenderBoundingBox(float partialTick) {
            if (style.big()) {
                return getBoundingBox().inflate(span + 1, style == Style.BLADE ? span + 4 : 1, span + 1);
            }
            return super.getRenderBoundingBox(partialTick);
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        @Override
        protected int getLightColor(float partialTick) {
            return style == Style.SMOKE ? super.getLightColor(partialTick) : 0xF000F0;
        }

        @Override
        public void render(VertexConsumer buffer, Camera camera, float partialTick) {
            if (!style.flat()) {
                super.render(buffer, camera, partialTick);
                return;
            }
            // 平ら: 地面のすぐ上に寝かせて、上からも下からも見えるよう両面に描く
            Vec3 cam = camera.getPosition();
            float x = (float) (Mth.lerp(partialTick, xo, this.x) - cam.x());
            float y = (float) (Mth.lerp(partialTick, yo, this.y) - cam.y());
            float z = (float) (Mth.lerp(partialTick, zo, this.z) - cam.z());
            float s = getQuadSize(partialTick);
            float a = Mth.lerp(partialTick, oRoll, roll);
            float c = Mth.cos(a) * s, n = Mth.sin(a) * s;
            float[][] p = {{-c + n, -n - c}, {-c - n, -n + c}, {c - n, n + c}, {c + n, n - c}};
            float u0 = getU0(), u1 = getU1(), v0 = getV0(), v1 = getV1();
            float[][] uv = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
            int light = getLightColor(partialTick);
            for (int i = 0; i < 4; i++) {
                vertex(buffer, x + p[i][0], y, z + p[i][1], uv[i][0], uv[i][1], light);
            }
            for (int i = 3; i >= 0; i--) {
                vertex(buffer, x + p[i][0], y, z + p[i][1], uv[i][0], uv[i][1], light);
            }
        }

        private void vertex(VertexConsumer b, float x, float y, float z, float u, float v, int light) {
            b.addVertex(x, y, z).setUv(u, v).setColor(rCol, gCol, bCol, alpha).setLight(light);
        }
    }
}
