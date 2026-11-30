package pl.easytags;

import java.util.List;
import java.util.UUID;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;

/** stacks: 0-3 = zbroja (głowa, tors, nogi, buty), 4 = offhand, 5-13 = hotbar 1-9 */
public record DataPayload(UUID target, List<ItemStack> stacks) implements CustomPayload {
    public static final Id<DataPayload> ID = new Id<>(Identifier.of("easytags", "data"));
    public static final PacketCodec<RegistryByteBuf, DataPayload> CODEC = PacketCodec.tuple(
            Uuids.PACKET_CODEC, DataPayload::target,
            ItemStack.OPTIONAL_LIST_PACKET_CODEC, DataPayload::stacks,
            DataPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
