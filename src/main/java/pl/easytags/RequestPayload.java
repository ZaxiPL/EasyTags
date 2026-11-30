package pl.easytags;

import java.util.UUID;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;

public record RequestPayload(UUID target) implements CustomPayload {
    public static final Id<RequestPayload> ID = new Id<>(Identifier.of("easytags", "request"));
    public static final PacketCodec<RegistryByteBuf, RequestPayload> CODEC =
            PacketCodec.tuple(Uuids.PACKET_CODEC, RequestPayload::target, RequestPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
