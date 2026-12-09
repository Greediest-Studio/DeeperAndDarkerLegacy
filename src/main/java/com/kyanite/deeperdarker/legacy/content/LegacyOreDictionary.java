package com.kyanite.deeperdarker.legacy.content;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

final class LegacyOreDictionary {
    private LegacyOreDictionary() { }

    static void register() {
        add("logWood", "echo_log", "echo_wood", "stripped_echo_log", "stripped_echo_wood", "enriched_echo_log",
                "blooming_stem", "stripped_blooming_stem", "sculk_spruce_log", "sculk_spruce_wood",
                "stripped_sculk_spruce_log", "stripped_sculk_spruce_wood");
        for (String wood : new String[]{"echo", "bloom", "sculk_spruce"}) {
            add("plankWood", wood + "_planks");
            add("stairWood", wood + "_stairs");
            add("slabWood", wood + "_slab");
            add("fenceWood", wood + "_fence");
            add("fenceGateWood", wood + "_fence_gate");
            add("doorWood", wood + "_door");
            add("trapdoorWood", wood + "_trapdoor");
            add("pressurePlateWood", wood + "_pressure_plate");
            add("buttonWood", wood + "_button");
        }
        add("treeLeaves", OreDictionary.WILDCARD_VALUE, "echo_leaves", "sculk_spruce_leaves");
        add("treeSapling", "echo_sapling", "sculk_spruce_sapling");
        add("blockGlass", "soundproof_glass", "sculk_grime_glass");
        add("paneGlass", "sculk_grime_glass_pane");
        add("cobblestone", "cobbled_sculk_stone", "cobbled_gloomslate");
        add("oreCoal", "sculk_stone_coal_ore", "gloomslate_coal_ore");
        add("oreIron", "sculk_stone_iron_ore", "gloomslate_iron_ore");
        add("oreCopper", "sculk_stone_copper_ore", "gloomslate_copper_ore");
        add("oreGold", "sculk_stone_gold_ore", "gloomslate_gold_ore");
        add("oreRedstone", "sculk_stone_redstone_ore", "gloomslate_redstone_ore");
        add("oreEmerald", "sculk_stone_emerald_ore", "gloomslate_emerald_ore");
        add("oreLapis", "sculk_stone_lapis_ore", "gloomslate_lapis_ore");
        add("oreDiamond", "sculk_stone_diamond_ore", "gloomslate_diamond_ore");
        add("oreLead", "sculk_stone_lead_ore");
        add("ingotLead", "lead_ingot");
        add("blockLead", "lead_block");
        add("rawLead", "raw_lead");
        add("blockRawLead", "raw_lead_block");
        add("ingotRadioactive", "radioactive_ingot");
        add("blockRadioactive", "radioactive_block");
        add("ingotResonarium", "resonarium");
        add("plateResonarium", "resonarium_plate");
        add("gemShadowCrystal", "shadow_crystal");
        add("blockShadowCrystal", "shadow_crystal_block");
    }

    private static void add(String oreName, String... names) {
        add(oreName, 0, names);
    }

    private static void add(String oreName, int metadata, String... names) {
        for (String name : names) {
            Item item = Content.ITEMS.get(name);
            if (item == null || item == Items.AIR) throw new IllegalStateException("Unregistered ore dictionary item: " + name);
            OreDictionary.registerOre(oreName, new ItemStack(item, 1, metadata));
        }
    }
}
