package org.streamwizard.challenges.randomletterblocks.letters;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.streamwizard.challenges.randomletterblocks.settings.Settings;
import org.streamwizard.challenges.shared.block.EnglishNames;

/**
 * The name of every block, upper case, as the letter rule sees it.
 */
public final class BlockNames {

    /** Blocks you can't get in survival: never shown as hints. */
    private static final Set<Material> NOT_IN_SURVIVAL = EnumSet.of(
            Material.BEDROCK, Material.BARRIER, Material.LIGHT, Material.STRUCTURE_VOID, Material.STRUCTURE_BLOCK,
            Material.JIGSAW, Material.COMMAND_BLOCK, Material.CHAIN_COMMAND_BLOCK, Material.REPEATING_COMMAND_BLOCK,
            Material.SPAWNER, Material.TRIAL_SPAWNER, Material.VAULT, Material.END_PORTAL_FRAME,
            Material.REINFORCED_DEEPSLATE, Material.BUDDING_AMETHYST, Material.PETRIFIED_OAK_SLAB, Material.TEST_BLOCK,
            Material.TEST_INSTANCE_BLOCK);

    /** Blocks most players can find or make fast. Hints list these first. */
    private static final Set<Material> COMMON = EnumSet.of(
            Material.STONE, Material.COBBLESTONE, Material.DIRT, Material.GRASS_BLOCK, Material.COARSE_DIRT,
            Material.SAND, Material.RED_SAND, Material.GRAVEL, Material.CLAY, Material.SANDSTONE,
            Material.DEEPSLATE, Material.COBBLED_DEEPSLATE, Material.ANDESITE, Material.DIORITE, Material.GRANITE,
            Material.TUFF, Material.CALCITE, Material.SMOOTH_STONE, Material.STONE_BRICKS, Material.MOSSY_COBBLESTONE,
            Material.BRICKS, Material.TERRACOTTA, Material.PODZOL, Material.MUD, Material.MOSS_BLOCK,
            Material.SNOW_BLOCK, Material.ICE, Material.PACKED_ICE, Material.MYCELIUM, Material.OBSIDIAN,
            Material.OAK_LOG, Material.OAK_PLANKS, Material.SPRUCE_LOG, Material.SPRUCE_PLANKS,
            Material.BIRCH_LOG, Material.BIRCH_PLANKS, Material.JUNGLE_LOG, Material.JUNGLE_PLANKS,
            Material.ACACIA_LOG, Material.ACACIA_PLANKS, Material.DARK_OAK_LOG, Material.DARK_OAK_PLANKS,
            Material.CHERRY_LOG, Material.CHERRY_PLANKS, Material.MANGROVE_LOG, Material.MANGROVE_PLANKS,
            Material.OAK_LEAVES, Material.CRAFTING_TABLE, Material.FURNACE, Material.CHEST, Material.BARREL,
            Material.GLASS, Material.WHITE_WOOL, Material.HAY_BLOCK, Material.BOOKSHELF, Material.PUMPKIN,
            Material.MELON, Material.COAL_ORE, Material.IRON_ORE, Material.COPPER_ORE,
            Material.NETHERRACK, Material.SOUL_SAND, Material.BASALT, Material.BLACKSTONE, Material.END_STONE);

    private final Map<Material, String> names = new EnumMap<>(Material.class);
    /** Names as shown in game, for hints. */
    private final Map<Material, String> display = new EnumMap<>(Material.class);

    public BlockNames(boolean english) {
        for (Material material : Material.values()) {
            if (material.isLegacy() || !material.isBlock() || material.isAir()) continue;
            String name = english ? EnglishNames.of(material) : material.getKey().getKey();
            names.put(material, name.toUpperCase(Locale.ROOT));
            display.put(material, name);
        }
    }

    public String name(Material material) {
        return names.getOrDefault(material, material.getKey().getKey().toUpperCase(Locale.ROOT));
    }

    /**
     * Up to {@code count} blocks that match the letter, that you can stand on and get in survival.
     * Common blocks first, then random others. By display name.
     */
    public List<String> hints(char letter, Settings.LetterRule rule, int count) {
        List<Material> common = new ArrayList<>();
        List<Material> other = new ArrayList<>();
        for (Material material : matching(letter, rule)) {
            if (!material.isItem() || !material.isSolid() || NOT_IN_SURVIVAL.contains(material)
                    || material.name().startsWith("INFESTED_")) continue;
            (COMMON.contains(material) ? common : other).add(material);
        }
        Collections.shuffle(common);
        Collections.shuffle(other);
        List<String> result = new ArrayList<>();
        for (List<Material> group : List.of(common, other)) {
            for (Material material : group) {
                if (result.size() == count) return result;
                result.add(display.get(material));
            }
        }
        return result;
    }

    /** Every block whose name matches the letter. */
    public Set<Material> matching(char letter, Settings.LetterRule rule) {
        Set<Material> result = EnumSet.noneOf(Material.class);
        names.forEach((material, name) -> {
            if (rule.matches(name, letter)) result.add(material);
        });
        return result;
    }
}
