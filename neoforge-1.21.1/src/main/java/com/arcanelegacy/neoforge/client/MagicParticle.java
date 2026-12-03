package com.arcanelegacy.neoforge.client;

import com.arcanelegacy.fx.FxSprite;
import com.arcanelegacy.spell.Element;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 魔法の粒子（属性 × {@link FxSprite}）。絵は ChatGPT の発光ドット絵なので、暗い所でも光る（フルブライト）。
 * 動きは種類ごとに決まり、属性で少し変える（水の粒は落ちる、自然の葉は揺れながら舞う、光の羽根はゆっくり降りる…）。
 * {@link FxSprite#placed()} の種類は速度の代わりに (xd = 大きさ, yd = 寿命) を受け取る。
 * SHOCKWAVE・SIGIL は地面に寝かせて両面に描く。
 */
public class MagicParticle extends TextureSheetParticle {
    private final FxSprite kind;
    private final Element element;
    private final float baseSize;
    private final float spin;
    private final float swayPhase;

    private float spinFromTweak;
    private float sizeOverride = -1F;

    protected MagicParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
                            SpriteSet sprites, Element element, FxSprite kind) {
        super(level, x, y, z, 0, 0, 0);
        this.kind = kind;
        this.element = element;
        pickSprite(sprites);
        setColor(1F, 1F, 1F);
        hasPhysics = false;
        gravity = 0F;
        friction = 0.92F;
        float r = random.nextFloat();
        float size;
        float spin = 0F;
        if (kind.placed()) {
            size = (float) Math.max(0.1, xd);
            lifetime = (int) Math.max(2, yd);
            setVel(0, 0, 0);
            roll = kind == FxSprite.PILLAR ? 0F : random.nextFloat() * Mth.TWO_PI;
            if (kind == FxSprite.SIGIL) spin = 0.04F;
            if (kind == FxSprite.CORE) spin = 0.06F;
            if (kind == FxSprite.SHOCKWAVE) spin = 0.02F;
            if (kind == FxSprite.PUFF) {
                spin = (random.nextFloat() - 0.5F) * 0.06F;
                setVel(0, 0.05, 0);
                friction = 0.98F;
            }
            // 超大型の爆発の芯は、画面の閃光と揺れの合図
            if (element == Element.EXPLOSION && kind == FxSprite.CORE
                    && size >= com.arcanelegacy.fx.ExplosionFx.FLASH_CORE_SIZE) {
                com.arcanelegacy.fx.ScreenShock.trigger(x, y, z);
            }
        } else {
            double up = 0;
            switch (kind) {
                case MOTE -> { lifetime = 16 + random.nextInt(10); size = 0.08F + r * 0.08F; }
                case SPARK -> { lifetime = 8 + random.nextInt(7); size = 0.1F + r * 0.08F; friction = 0.85F; }
                case FLAME -> { lifetime = 14 + random.nextInt(8); size = 0.18F + r * 0.14F; up = 0.02; }
                case WISP -> {
                    lifetime = 14 + random.nextInt(8);
                    size = 0.25F + r * 0.15F;
                    roll = random.nextFloat() * Mth.TWO_PI;
                    spin = (random.nextBoolean() ? 1 : -1) * (0.15F + random.nextFloat() * 0.15F);
                }
                case TWINKLE -> { lifetime = 10 + random.nextInt(7); size = 0.15F + r * 0.15F; friction = 0.85F; }
                case STREAK -> { lifetime = 8 + random.nextInt(5); size = 0.25F + r * 0.15F; friction = 0.88F; }
                case CLOUD -> {
                    lifetime = 30 + random.nextInt(16);
                    size = 0.4F + r * 0.3F;
                    friction = 0.94F;
                    up = 0.01;
                    roll = random.nextFloat() * Mth.TWO_PI;
                    spin = (random.nextFloat() - 0.5F) * 0.05F;
                }
                default -> { lifetime = 12; size = 0.15F; }
            }
            setVel(xd, yd + up, zd);
            elementTweak();
            if (sizeOverride > 0) size = sizeOverride;
            if (spin == 0F) spin = spinFromTweak;
        }
        this.baseSize = size;
        this.quadSize = size;
        this.spin = spin;
        this.swayPhase = random.nextFloat() * Mth.TWO_PI;
        this.alpha = flat() ? 0F : 1F;
    }

    /** 属性ごとの動きの違い */
    private void elementTweak() {
        switch (element) {
            case WATER -> {
                if (kind == FxSprite.MOTE) { gravity = 0.55F; friction = 0.98F; lifetime += 6; }           // 水滴は落ちる
                if (kind == FxSprite.SPARK) { gravity = -0.04F; friction = 0.96F; lifetime += 12; }        // 泡は昇る
                if (kind == FxSprite.FLAME) { gravity = 0.35F; friction = 0.97F; }                         // しぶきは跳ねて落ちる
            }
            case NATURE -> {
                if (kind == FxSprite.MOTE || kind == FxSprite.SPARK) {                                     // 葉・花びらは揺れながら舞い降りる
                    gravity = 0.03F; friction = 0.95F; lifetime += 18; sizeOverride = 0.1F + random.nextFloat() * 0.06F;
                    roll = random.nextFloat() * Mth.TWO_PI; spinFromTweak = (random.nextFloat() - 0.5F) * 0.2F;
                }
            }
            case LIGHT -> {
                if (kind == FxSprite.MOTE) { gravity = -0.01F; lifetime += 10; }                          // 光の粒は浮かぶ
                if (kind == FxSprite.FLAME) {                                                              // 羽根はゆっくり降りる
                    gravity = 0.015F; friction = 0.95F; lifetime = 40 + random.nextInt(15); yd = 0;
                    spinFromTweak = (random.nextFloat() - 0.5F) * 0.1F;
                }
            }
            case DARK -> {
                if (kind == FxSprite.MOTE) { lifetime += 8; spinFromTweak = (random.nextFloat() - 0.5F) * 0.2F; }
            }
            case EXPLOSION -> {
                if (kind == FxSprite.MOTE || kind == FxSprite.SPARK) { gravity = 0.06F; friction = 0.9F; lifetime -= 4; }  // 爆ぜる火の粉は素早く散る
            }
            case GRAVITY -> {
                if (kind == FxSprite.MOTE || kind == FxSprite.SPARK) { gravity = 0.25F; friction = 0.92F; }  // 粒は重く沈む
            }
            case TIME -> {
                if (kind == FxSprite.MOTE || kind == FxSprite.TWINKLE) { friction = 0.8F; lifetime += 14; }  // 時の粒はすぐ止まって漂う
            }
            case WIND -> {
                if (kind == FxSprite.MOTE || kind == FxSprite.SPARK) { gravity = -0.005F; friction = 0.93F; lifetime += 10; }  // 風の粒は漂う
                if (kind == FxSprite.WISP) { gravity = 0F; friction = 0.97F; }
            }
            default -> {
            }
        }
    }

    private void setVel(double x, double y, double z) {
        xd = x;
        yd = y;
        zd = z;
    }

    @Override
    public void tick() {
        oRoll = roll;
        roll += spin;
        super.tick();
        float t = (float) age / lifetime;
        boolean swaying = (element == Element.NATURE && (kind == FxSprite.MOTE || kind == FxSprite.SPARK))
                || (element == Element.LIGHT && kind == FxSprite.FLAME);
        if (swaying) {
            xd += Mth.sin(age * 0.25F + swayPhase) * 0.004;
            zd += Mth.cos(age * 0.21F + swayPhase) * 0.004;
        }
        switch (kind) {
            case CORE -> {
                quadSize = baseSize * (t < 0.25F ? 0.4F + 2.4F * t : 1.0F - (t - 0.25F) * 0.4F);
                alpha = 1F - t * t;
            }
            case BURST -> {
                quadSize = baseSize * (0.4F + 1.0F * (1 - (1 - t) * (1 - t)));
                alpha = 1F - t * t;
            }
            case SHOCKWAVE -> {
                float e = 1 - (1 - t) * (1 - t) * (1 - t);
                quadSize = baseSize * (0.1F + 0.9F * e);
                alpha = t < 0.1F ? t / 0.1F : 1F - (t - 0.1F) / 0.9F;
            }
            case SIGIL -> {
                float pulse = 0.8F + 0.2F * Mth.sin(age * 0.5F);
                alpha = (t < 0.15F ? t / 0.15F : t > 0.75F ? (1F - t) / 0.25F : 1F) * pulse;
                quadSize = baseSize * (t < 0.15F ? 0.5F + 0.5F * t / 0.15F : 1F);
            }
            case PILLAR -> {
                alpha = (t < 0.15F ? t / 0.15F : 1F - (t - 0.15F) / 0.85F) * (0.85F + 0.15F * Mth.sin(age * 1.3F));
                quadSize = baseSize * (t < 0.15F ? 0.7F + 2F * t : 1F);
            }
            case MOTE, SPARK -> {
                alpha = 1F - t * t;
                quadSize = baseSize * (1F - t * 0.5F);
                if (element == Element.WATER && kind == FxSprite.MOTE && onGround) remove();
            }
            case FLAME -> {
                alpha = 1F - t;
                quadSize = baseSize * (element == Element.LIGHT ? 1F : 1F - t * 0.7F);
            }
            case WISP, STREAK -> {
                alpha = 1F - t;
                quadSize = baseSize * (1F - t * 0.4F);
            }
            case TWINKLE -> {
                alpha = 1F;
                quadSize = baseSize * Mth.sin(t * Mth.PI);
            }
            case CLOUD -> {
                alpha = 0.55F * (1F - t);
                quadSize = baseSize * (1F + t * 0.8F);
            }
            case PUFF -> {
                float k = Math.min(1F, t * 1.35F);
                setColor(1F - 0.72F * k, 1F - 0.78F * k, 1F - 0.8F * k);
                alpha = t < 0.6F ? 0.92F : 0.92F * (1F - (t - 0.6F) / 0.4F);
                quadSize = baseSize * (0.7F + 0.7F * t);
            }
        }
    }

    private boolean flat() {
        return kind == FxSprite.SHOCKWAVE || kind == FxSprite.SIGIL;
    }

    @Override
    public AABB getRenderBoundingBox(float partialTick) {
        if (kind.placed()) {
            float s = baseSize * 1.5F + 1F;
            return getBoundingBox().inflate(s, s, s);
        }
        return super.getRenderBoundingBox(partialTick);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        if (!flat()) {
            // カメラに重なる粒子は引き伸ばされて四角い板に見えるので、近いほど薄くする
            float full = alpha;
            alpha *= nearFade(camera, partialTick);
            if (alpha > 0.01F) super.render(buffer, camera, partialTick);
            alpha = full;
            return;
        }
        // 地面のすぐ上に寝かせ、上からも下からも見えるよう両面に描く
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
        for (int i = 0; i < 4; i++) vertex(buffer, x + p[i][0], y, z + p[i][1], uv[i][0], uv[i][1], light);
        for (int i = 3; i >= 0; i--) vertex(buffer, x + p[i][0], y, z + p[i][1], uv[i][0], uv[i][1], light);
    }

    /** 0（カメラの位置）〜 1（離れている）。柱は縦に長いので水平の距離で測る */
    private float nearFade(Camera camera, float partialTick) {
        Vec3 cam = camera.getPosition();
        double dx = Mth.lerp(partialTick, xo, x) - cam.x();
        double dy = kind == FxSprite.PILLAR ? 0 : Mth.lerp(partialTick, yo, y) - cam.y();
        double dz = Mth.lerp(partialTick, zo, z) - cam.z();
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double near = 0.4 + Math.min(2F, getQuadSize(partialTick)) * 0.8;
        return (float) Mth.clamp((dist - near) / 1.2, 0, 1);
    }

    private void vertex(VertexConsumer b, float x, float y, float z, float u, float v, int light) {
        b.addVertex(x, y, z).setUv(u, v).setColor(rCol, gCol, bCol, alpha).setLight(light);
    }

    public static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites, Element element, FxSprite kind) {
        return (type, level, x, y, z, xd, yd, zd) -> new MagicParticle(level, x, y, z, xd, yd, zd, sprites, element, kind);
    }
}
