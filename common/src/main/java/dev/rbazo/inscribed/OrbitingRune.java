package dev.rbazo.inscribed;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

public final class OrbitingRune extends TextureSheetParticle {
    public static final int INTERVAL = 5;
    private static final int RUNES = 8;
    private static final double SPEED = Math.PI / 60;
    private final BlockPos table;
    private final double start;

    public OrbitingRune(ClientLevel level, BlockPos pos, int time, TextureAtlas atlas) {
        super(level, pos.getX() + 0.5, pos.getY() + 1.12, pos.getZ() + 0.5);
        table = pos.immutable();
        // Replace one glyph at a time while keeping the whole ring in phase.
        int index = (time / INTERVAL) % RUNES;
        start = time * SPEED + index * (2 * Math.PI / RUNES);
        lifetime = INTERVAL * RUNES;
        quadSize = 0.055F;
        alpha = 0;
        setColor(0.78F, 0.8F, 1.0F);
        setSprite(atlas.getSprite(ResourceLocation.withDefaultNamespace("sga_" + (char) ('a' + random.nextInt(26)))));
        orbit();
        xo = x;
        yo = y;
        zo = z;
    }

    private void orbit() {
        double angle = start + age * SPEED;
        setPos(table.getX() + 0.5 + Math.cos(angle) * 0.39,
                table.getY() + 1.12 + Math.sin(angle * 2) * 0.035,
                table.getZ() + 0.5 + Math.sin(angle) * 0.39);
    }

    @Override public void tick() {
        if (++age >= lifetime) {
            remove();
            return;
        }
        xo = x;
        yo = y;
        zo = z;
        orbit();
        alpha = 0.85F * Math.min(1F, Math.min(age, lifetime - age) / 4F);
    }

    @Override public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override public int getLightColor(float partial) {
        return LightTexture.FULL_BRIGHT;
    }
}
