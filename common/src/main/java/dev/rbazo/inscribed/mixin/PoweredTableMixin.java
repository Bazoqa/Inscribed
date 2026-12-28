package dev.rbazo.inscribed.mixin;

import dev.rbazo.inscribed.InscriptionMenu;
import dev.rbazo.inscribed.OrbitingRune;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.client.ParticleStatus;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnchantingTableBlockEntity.class)
abstract class PoweredTableMixin {
    @Inject(method = "bookAnimationTick", at = @At("TAIL"))
    private static void inscribed$fullPower(Level level, BlockPos pos, BlockState state,
                                            EnchantingTableBlockEntity table, CallbackInfo ci) {
        if (!(level instanceof ClientLevel client) || table.time % OrbitingRune.INTERVAL != 0) return;
        var mc = Minecraft.getInstance();
        var particles = mc.options.particles().get();
        if (particles == ParticleStatus.MINIMAL || !pos.closerToCenterThan(mc.gameRenderer.getMainCamera().getPosition(), 24)) return;
        if (particles == ParticleStatus.DECREASED && table.time % (2 * OrbitingRune.INTERVAL) != 0) return;
        int count = 0;
        for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
            if (!EnchantingTableBlock.isValidBookShelf(level, pos, offset)) continue;
            if (++count * 2 < InscriptionMenu.MAX_POWER) continue;
            if (mc.getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES) instanceof TextureAtlas atlas) {
                mc.particleEngine.add(new OrbitingRune(client, pos, table.time, atlas));
            }
            return;
        }
    }
}
