package dev.rbazo.inscribed;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;

public record EnchantBatch(int menuId, List<Integer> choices) implements CustomPacketPayload {
    public static final Type<EnchantBatch> TYPE = new Type<>(Inscribed.id("enchant_batch"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EnchantBatch> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EnchantBatch::menuId,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(64)), EnchantBatch::choices,
            EnchantBatch::new);

    @Override public Type<EnchantBatch> type() {
        return TYPE;
    }

    public void handle(Player player) {
        if (player.containerMenu instanceof InscriptionMenu menu && menu.containerId == menuId) {
            menu.applyBatch(player, choices);
            menu.broadcastChanges();
        }
    }
}
