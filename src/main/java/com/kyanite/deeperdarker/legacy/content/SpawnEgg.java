package com.kyanite.deeperdarker.legacy.content;

import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.init.Items;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.EntityRegistry;

public final class SpawnEgg {
    private static final Pattern COLOR = Pattern.compile("0x([0-9a-fA-F]+)");
    private static final Map<String, ResourceLocation> LEGACY_TARGETS = new HashMap<>();

    private SpawnEgg() { }

    static void register(String name, JsonObject definition) {
        Matcher colors = COLOR.matcher(definition.get("source").getAsString());
        if (!colors.find()) throw new IllegalStateException("Missing primary egg color for " + name);
        int primary = Integer.parseInt(colors.group(1), 16);
        if (!colors.find()) throw new IllegalStateException("Missing secondary egg color for " + name);
        register(name, primary, Integer.parseInt(colors.group(1), 16));
    }

    static void register(String name, int primary, int secondary) {
        ResourceLocation id = Content.id(name);
        EntityRegistry.registerEgg(id, primary, secondary);
        LEGACY_TARGETS.put(Content.id(name + "_spawn_egg").toString(), id);
    }

    static ResourceLocation legacyTarget(String id) {
        return LEGACY_TARGETS.get(id);
    }

    public static ItemStack create(String name) {
        ItemStack stack = new ItemStack(Items.SPAWN_EGG);
        ItemMonsterPlacer.applyEntityIdToItemStack(stack, Content.id(name));
        return stack;
    }

    public static NBTTagCompound migrate(NBTTagCompound saved) {
        ResourceLocation target = legacyTarget(saved.getString("id"));
        if (target == null) return saved;
        NBTTagCompound result = saved.copy();
        NBTTagCompound tag = result.getCompoundTag("tag");
        NBTTagCompound entity = tag.getCompoundTag("EntityTag");
        entity.setString("id", target.toString());
        tag.setTag("EntityTag", entity);
        result.setTag("tag", tag);
        result.setString("id", "minecraft:spawn_egg");
        result.setShort("Damage", (short) 0);
        return result;
    }
}
