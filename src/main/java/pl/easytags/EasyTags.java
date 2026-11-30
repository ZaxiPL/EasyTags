package pl.easytags;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

public class EasyTags implements ModInitializer {
    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(RequestPayload.ID, RequestPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(DataPayload.ID, DataPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(RequestPayload.ID, (payload, context) -> {
            ServerPlayerEntity requester = context.player();
            context.server().execute(() -> {
                if (!(requester.getServerWorld().getEntity(payload.target()) instanceof PlayerEntity target)) return;
                if (requester.squaredDistanceTo(target) > 40 * 40) return;

                List<ItemStack> stacks = new ArrayList<>(14);
                stacks.add(target.getEquippedStack(EquipmentSlot.HEAD).copy());
                stacks.add(target.getEquippedStack(EquipmentSlot.CHEST).copy());
                stacks.add(target.getEquippedStack(EquipmentSlot.LEGS).copy());
                stacks.add(target.getEquippedStack(EquipmentSlot.FEET).copy());
                stacks.add(target.getOffHandStack().copy());
                for (int i = 0; i < 9; i++) stacks.add(target.getInventory().getStack(i).copy());

                ServerPlayNetworking.send(requester, new DataPayload(target.getUuid(), stacks));
            });
        });
    }
}
