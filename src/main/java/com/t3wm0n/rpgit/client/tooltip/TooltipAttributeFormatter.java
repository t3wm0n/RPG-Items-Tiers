package com.t3wm0n.rpgit.client.tooltip;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

public final class TooltipAttributeFormatter {

    private static final DecimalFormat DECIMAL = new DecimalFormat("+#0.00;-#0.00");
    private static final DecimalFormat INTEGER = new DecimalFormat("+#0;-#0");

    public record Result(
            String name,
            String totalValue,
            String bonusValue,
            boolean hasBonus,
            boolean positiveBonus
    ) {}

    private TooltipAttributeFormatter() {
    }

    public static Result format(
            String attributeId,
            double totalValue,
            double bonusValue
    ) {

        String key = attributeId;

        int separator = key.indexOf(':');

        if (separator >= 0) {
            key = key.substring(separator + 1);
        }

        key = key.replace(':', '.');

        String name = resolveName(attributeId, key);

        AttributeFormat format =
                AttributeFormatRegistry.get(attributeId);

        String total =
                formatValue(
                        totalValue,
                        format
                );

        boolean hasBonus =
                Math.abs(bonusValue) > 0.000001D;

        String bonus =
                hasBonus
                        ? formatValue(
                        bonusValue,
                        format
                )
                        : "";

        return new Result(
                name,
                total,
                bonus,
                hasBonus,
                bonusValue >= 0.0D
        );
    }

    /**
     * Название атрибута. Порядок ключей: прежний "attribute.name.<path>", затем собственный ключ атрибута
     * (у Spell Power это attribute.name.spell_power.fire), затем "attribute.name.<ns>.<path>",
     * затем наш запасной "attribute.legendarytiers.<ns>.<path>", и в крайнем случае — читаемый id.
     */
    private static String resolveName(String attributeId, String pathKey) {
        Language lang = Language.getInstance();
        ResourceLocation rl = ResourceLocation.tryParse(attributeId);

        List<String> keys = new ArrayList<>(4);
        keys.add("attribute.name." + pathKey);
        if (rl != null) {
            var attr = BuiltInRegistries.ATTRIBUTE.get(rl);
            if (attr != null) keys.add(attr.getDescriptionId());
            keys.add("attribute.name." + rl.getNamespace() + "." + rl.getPath());
            keys.add("attribute.legendarytiers." + rl.getNamespace() + "." + rl.getPath());
        }
        for (String k : keys) {
            if (lang.has(k)) return Component.translatable(k).getString();
        }
        String last = pathKey.substring(pathKey.lastIndexOf('.') + 1).replace('_', ' ');
        return last.isEmpty() ? attributeId : Character.toUpperCase(last.charAt(0)) + last.substring(1);
    }

    private static String formatValue(
            double value,
            AttributeFormat format
    ) {

        return switch (format) {

            case INTEGER ->
                    INTEGER.format(value);

            case DECIMAL ->
                    DECIMAL.format(value);

            case PERCENT ->
                    INTEGER.format(value * 100.0) + "%";
        };

    }

}