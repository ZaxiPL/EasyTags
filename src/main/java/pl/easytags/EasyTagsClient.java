package pl.easytags;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class EasyTagsClient implements ClientModInitializer {
    private static boolean enabled = true;
    private static KeyBinding toggleKey;
    private static KeyBinding lineKey;
    private static boolean lineEnabled = true;

    private static UUID currentTarget = null;
    private static String currentName = "";
    private static List<ItemStack> stacks = emptyList();
    private static boolean fullData = false; // true gdy serwer też ma moda
    private static int tick = 0;

    private static List<ItemStack> emptyList() {
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; i < 14; i++) l.add(ItemStack.EMPTY);
        return l;
    }

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.easytags.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.easytags"));

        lineKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.easytags.line", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.easytags"));

        ClientPlayNetworking.registerGlobalReceiver(DataPayload.ID, (payload, context) -> {
            if (payload.target().equals(currentTarget) && payload.stacks().size() == 14) {
                stacks = payload.stacks();
                fullData = true;
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) enabled = !enabled;
            while (lineKey.wasPressed()) lineEnabled = !lineEnabled;
            if (client.player == null || client.world == null || !enabled) {
                currentTarget = null;
                return;
            }

            PlayerEntity target = findLookedAtPlayer(client);
            if (target == null) {
                currentTarget = null;
                return;
            }

            if (!target.getUuid().equals(currentTarget)) {
                currentTarget = target.getUuid();
                fullData = false;
                tick = 0;
            }
            currentName = target.getName().getString();

            // Dane znane klientowi (zbroja + ręce) – fallback, gdy serwer nie ma moda
            if (!fullData) {
                List<ItemStack> l = emptyList();
                l.set(0, target.getEquippedStack(EquipmentSlot.HEAD));
                l.set(1, target.getEquippedStack(EquipmentSlot.CHEST));
                l.set(2, target.getEquippedStack(EquipmentSlot.LEGS));
                l.set(3, target.getEquippedStack(EquipmentSlot.FEET));
                l.set(4, target.getOffHandStack());
                l.set(5, target.getMainHandStack());
                stacks = l;
            }

            // Co pół sekundy odśwież dane z serwera
            if (tick++ % 10 == 0 && ClientPlayNetworking.canSend(RequestPayload.ID)) {
                ClientPlayNetworking.send(new RequestPayload(target.getUuid()));
            }
        });

        HudRenderCallback.EVENT.register(EasyTagsClient::render);
        WorldRenderEvents.AFTER_ENTITIES.register(EasyTagsClient::renderLine);
    }


    /** Kreska od ręki/dołu ekranu do gracza, na którego patrzysz. */
    private static void renderLine(WorldRenderContext context) {
        if (!enabled || !lineEnabled || currentTarget == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        PlayerEntity target = mc.world.getPlayerByUuid(currentTarget);
        MatrixStack matrices = context.matrixStack();
        if (target == null || matrices == null || context.consumers() == null) return;

        float delta = context.tickCounter().getTickDelta(true);
        Vec3d cam = context.camera().getPos();
        Vec3d end = target.getLerpedPos(delta).add(0, target.getHeight() * 0.6, 0).subtract(cam);
        Vec3d start = mc.player.getRotationVec(delta).multiply(0.6).add(0, -0.25, 0);

        Vec3d dir = end.subtract(start);
        if (dir.length() < 0.01) return;
        dir = dir.normalize();

        MatrixStack.Entry entry = matrices.peek();
        VertexConsumer buf = context.consumers().getBuffer(RenderLayer.getLines());
        buf.vertex(entry, (float) start.x, (float) start.y, (float) start.z)
                .color(255, 255, 0, 255).normal(entry, (float) dir.x, (float) dir.y, (float) dir.z);
        buf.vertex(entry, (float) end.x, (float) end.y, (float) end.z)
                .color(255, 255, 0, 255).normal(entry, (float) dir.x, (float) dir.y, (float) dir.z);
    }

    private static PlayerEntity findLookedAtPlayer(MinecraftClient client) {
        Vec3d eye = client.player.getEyePos();
        Vec3d look = client.player.getRotationVec(1.0f);
        PlayerEntity best = null;
        double bestDot = 0.995;
        for (PlayerEntity p : client.world.getPlayers()) {
            if (p == client.player || p.isInvisible()) continue;
            Vec3d to = p.getBoundingBox().getCenter().subtract(eye);
            double dist = to.length();
            if (dist > 30 || dist < 0.1) continue;
            double dot = to.normalize().dotProduct(look);
            if (dot > bestDot && client.player.canSee(p)) {
                bestDot = dot;
                best = p;
            }
        }
        return best;
    }

    private static String setName(List<ItemStack> s) {
        String material = null;
        int count = 0;
        boolean same = true;
        for (int i = 0; i < 4; i++) {
            ItemStack st = s.get(i);
            if (st.isEmpty()) continue;
            count++;
            String path = Registries.ITEM.getId(st.getItem()).getPath();
            String m = path.replaceAll("_(helmet|chestplate|leggings|boots)$", "");
            if (m.equals(path)) m = "other";
            if (material == null) material = m;
            else if (!material.equals(m)) same = false;
        }
        if (count == 0) return "no armor";
        if (!same) return "mixed (" + count + "/4)";
        String pretty = material.substring(0, 1).toUpperCase(Locale.ROOT) + material.substring(1).replace('_', ' ');
        return pretty + " (" + count + "/4)";
    }

    private static List<Text> enchantLines(ItemStack st) {
        List<Text> out = new ArrayList<>();
        for (var comp : new ItemEnchantmentsComponent[]{
                st.getOrDefault(DataComponentTypes.ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT),
                st.getOrDefault(DataComponentTypes.STORED_ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT)}) {
            for (var e : comp.getEnchantmentEntries()) {
                RegistryEntry<Enchantment> entry = e.getKey();
                out.add(Enchantment.getName(entry, e.getIntValue()));
            }
        }
        return out;
    }

    private static void render(DrawContext ctx, net.minecraft.client.render.RenderTickCounter counter) {
        if (!enabled || currentTarget == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer tr = mc.textRenderer;

        int x = ctx.getScaledWindowWidth() / 2 + 20;
        int y = ctx.getScaledWindowHeight() / 2 - 60;
        int width = 9 * 18 + 8;

        // zbierz linie enchantów
        List<Text> lines = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            ItemStack st = stacks.get(i);
            if (st.isEmpty()) continue;
            List<Text> ench = enchantLines(st);
            if (ench.isEmpty()) continue;
            Text line = Text.empty().append(st.getName()).append(Text.literal(": "));
            for (int k = 0; k < ench.size(); k++) {
                if (k > 0) line = ((net.minecraft.text.MutableText) line).append(Text.literal(", "));
                line = ((net.minecraft.text.MutableText) line).append(ench.get(k));
            }
            lines.add(line);
        }
        for (Text l : lines) width = Math.max(width, tr.getWidth(l) + 8);

        int height = 14 + 12 + 20 + 22 + (lines.isEmpty() ? 0 : lines.size() * 10 + 4) + (fullData ? 0 : 12);
        ctx.fill(x - 4, y - 4, x + width, y + height, 0xAA000000);

        ctx.drawText(tr, currentName, x, y, 0xFFFFFF55, true);
        ctx.drawText(tr, "Set: " + setName(stacks), x, y + 12, 0xFFFFFFFF, true);

        // zbroja
        int ay = y + 26;
        for (int i = 0; i < 4; i++) {
            ctx.drawItem(stacks.get(i), x + i * 18, ay);
            ctx.drawStackOverlay(tr, stacks.get(i), x + i * 18, ay);
        }
        ctx.drawItem(stacks.get(4), x + 5 * 18 + 6, ay); // offhand
        ctx.drawStackOverlay(tr, stacks.get(4), x + 5 * 18 + 6, ay);

        // pasek
        int hy = ay + 22;
        for (int i = 0; i < 9; i++) {
            ItemStack st = stacks.get(5 + i);
            ctx.drawItem(st, x + i * 18, hy);
            ctx.drawStackOverlay(tr, st, x + i * 18, hy);
        }

        int ty = hy + 22;
        for (Text l : lines) {
            ctx.drawText(tr, l, x, ty, 0xFFAAAAFF, true);
            ty += 10;
        }
        if (!fullData) {
            ctx.drawText(tr, "Brak moda na serwerze: widać tylko zbroję i ręce", x, ty + 2, 0xFFFF5555, true);
        }
    }
}
