package com.arcanelegacy.fx;

import com.arcanelegacy.spell.Element;

/**
 * 粒子の出し先（各ローダーが実装する）。サーバーは sendParticles の数 0（1 粒・速度そのまま）、
 * クライアントは addParticle で出す。
 */
public interface FxOut {
    /**
     * 1 粒出す。動く粒子は (vx, vy, vz) が速度（ブロック/tick）。
     * {@link FxSprite#placed()} の粒子は vx = 大きさ（ブロック）、vy = 寿命（tick）。
     */
    void emit(Element element, FxSprite sprite, double x, double y, double z, double vx, double vy, double vz);
}
