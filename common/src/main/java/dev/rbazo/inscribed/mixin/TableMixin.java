package dev.rbazo.inscribed.mixin;

import dev.rbazo.inscribed.InscriptionMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantingTableBlock.class)
abstract class TableMixin {
    @Inject(method = "getMenuProvider", at = @At("RETURN"), cancellable = true)
    private void inscribed$openLibrary(BlockState state, Level world, BlockPos pos,
                                       CallbackInfoReturnable<MenuProvider> cir) {
        MenuProvider original = cir.getReturnValue();
        if (original != null) {
            cir.setReturnValue(new SimpleMenuProvider((id, inventory, player) ->
                    new InscriptionMenu(id, inventory, ContainerLevelAccess.create(world, pos)), original.getDisplayName()));
        }
    }
}
