package com.t3wm0n.rpgit.client.tooltip.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Иконки атрибутов из ДРУГИХ модов (SpellEngine/Spell Power и т.д.), которых нет в нашем атласе.
 * <p>
 * Для атрибута {@code ns:path} по очереди проверяются текстуры (первая найденная побеждает):
 * <ol>
 *   <li>{@code legendarytiers:textures/gui/tooltip/attribute_icons/<ns>/<path>.png} — сюда можно положить
 *       свои иконки (например, руны из Runes) через ресурспак или в сам мод;</li>
 *   <li>{@code <ns>:textures/attribute/<path>.png}, {@code <ns>:textures/gui/attribute/<path>.png},
 *       {@code <ns>:textures/mob_effect/<path>.png} (иконка эффекта школы в Spell Power).</li>
 * </ol>
 * Если ничего нет — рисуется цветной самоцвет по школе магии. Результат кэшируется до перезагрузки ресурсов.
 */
@OnlyIn(Dist.CLIENT)
public final class ExternalIcons {

    private record Tex(ResourceLocation id, int w, int h) {}

    private static final Tex NONE = new Tex(null, 0, 0);
    private static final Map<String, Tex> CACHE = new HashMap<>();

    private static final Map<String, Integer> GEM_COLORS = Map.of(
            "fire", 0xFFFF7A1A, "frost", 0xFF7FD6FF, "arcane", 0xFFB070FF,
            "lightning", 0xFFFFE04A, "soul", 0xFF3FE0C8, "healing", 0xFF6BE070,
            "haste", 0xFFFFFFFF);

    private ExternalIcons() {
    }

    /** Вызывать при перезагрузке ресурсов (иконки могли измениться). */
    public static void clear() {
        CACHE.clear();
    }

    public static void draw(GuiGraphics graphics, String attributeId, int x, int y, int size) {
        Tex tex = CACHE.computeIfAbsent(attributeId, ExternalIcons::resolve);
        if (tex != NONE) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            graphics.blit(tex.id(), x, y, size, size, 0f, 0f, tex.w(), tex.h(), tex.w(), tex.h());
            return;
        }
        drawGem(graphics, attributeId, x, y, size);
    }

    private static Tex resolve(String attributeId) {
        ResourceLocation rl = ResourceLocation.tryParse(attributeId);
        if (rl == null) return NONE;
        String ns = rl.getNamespace();
        String path = rl.getPath().replace('.', '/');
        String last = rl.getPath().substring(rl.getPath().lastIndexOf('.') + 1);

        List<ResourceLocation> candidates = List.of(
                ResourceLocation.fromNamespaceAndPath("legendarytiers", "textures/gui/tooltip/attribute_icons/" + ns + "/" + path + ".png"),
                ResourceLocation.fromNamespaceAndPath(ns, "textures/attribute/" + path + ".png"),
                ResourceLocation.fromNamespaceAndPath(ns, "textures/gui/attribute/" + path + ".png"),
                ResourceLocation.fromNamespaceAndPath(ns, "textures/mob_effect/" + last + ".png"));

        var manager = Minecraft.getInstance().getResourceManager();
        for (ResourceLocation c : candidates) {
            var res = manager.getResource(c);
            if (res.isEmpty()) continue;
            try (InputStream in = res.get().open(); NativeImage img = NativeImage.read(in)) {
                return new Tex(c, img.getWidth(), img.getHeight());
            } catch (Exception ignored) {
                // битая текстура — пробуем следующую
            }
        }
        return NONE;
    }

    /** Запасной вариант: цветной ромб по названию школы магии. */
    private static void drawGem(GuiGraphics g, String attributeId, int x, int y, int size) {
        String name = attributeId.substring(attributeId.lastIndexOf(':') + 1);
        name = name.substring(name.lastIndexOf('.') + 1);
        int color = GEM_COLORS.getOrDefault(name, 0xFFC8C8C8);
        int dark = 0xFF000000 | ((color >> 1) & 0x7F7F7F);
        int c = size / 2;
        for (int row = 0; row < size; row++) {
            int half = row < c ? row : size - 1 - row;
            g.fill(x + c - half - 1, y + row, x + c + half + 1, y + row + 1, row < c ? color : dark);
        }
    }
}
