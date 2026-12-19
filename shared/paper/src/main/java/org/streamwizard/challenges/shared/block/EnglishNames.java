package org.streamwizard.challenges.shared.block;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;

/**
 * English names of blocks and items, as players see them in game.
 */
public final class EnglishNames {

    private EnglishNames() {}

    /** "Oak Planks", "Block of Iron". Falls back to the id with spaces if there's no translation. */
    public static String of(Material material) {
        String key = material.translationKey();
        String text = PlainTextComponentSerializer.plainText().serialize(Component.translatable(key));
        return text.isBlank() || text.equals(key) ? material.getKey().getKey().replace('_', ' ') : text;
    }
}
