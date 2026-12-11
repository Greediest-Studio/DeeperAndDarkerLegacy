package com.kyanite.deeperdarker.legacy.content;

import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import xy177.farmersfuturedelight.common.registry.FFDItems;
import com.kyanite.deeperdarker.legacy.world.TemplateData;

/** Explicit legacy names plus FFD's AUTO handoffs; never assume a missing item exists. */
public final class ModernRegistry {
    private static final Map<String,Block> VANILLA=new HashMap<>();
    private static final Map<ResourceLocation,Item> FFD_ITEMS=new HashMap<>();
    static {
        VANILLA.put("oak_log",Blocks.LOG);VANILLA.put("oak_wood",Blocks.LOG);VANILLA.put("oak_planks",Blocks.PLANKS);
        VANILLA.put("oak_slab",Blocks.WOODEN_SLAB);VANILLA.put("oak_leaves",Blocks.LEAVES);VANILLA.put("oak_sapling",Blocks.SAPLING);
        VANILLA.put("oak_button",Blocks.WOODEN_BUTTON);VANILLA.put("oak_door",Blocks.OAK_DOOR);VANILLA.put("oak_fence",Blocks.OAK_FENCE);
        VANILLA.put("oak_fence_gate",Blocks.OAK_FENCE_GATE);VANILLA.put("oak_pressure_plate",Blocks.WOODEN_PRESSURE_PLATE);
        VANILLA.put("oak_sign",Blocks.STANDING_SIGN);VANILLA.put("oak_wall_sign",Blocks.WALL_SIGN);VANILLA.put("oak_trapdoor",Blocks.TRAPDOOR);
        VANILLA.put("oak_wall_hanging_sign",Blocks.WALL_SIGN);
        VANILLA.put("stone_bricks",Blocks.STONEBRICK);VANILLA.put("grass",Blocks.TALLGRASS);VANILLA.put("grass_block",Blocks.GRASS);
        VANILLA.put("dirt_path",Blocks.GRASS_PATH);
        VANILLA.put("spawner",Blocks.MOB_SPAWNER);VANILLA.put("snow",Blocks.SNOW_LAYER);VANILLA.put("snow_block",Blocks.SNOW);
        VANILLA.put("dead_bush",Blocks.DEADBUSH);VANILLA.put("fern",Blocks.TALLGRASS);
        for(String plant:new String[]{"sunflower","lilac","rose_bush","peony","tall_grass","large_fern"})VANILLA.put(plant,Blocks.DOUBLE_PLANT);
        for(String wood:new String[]{"spruce","birch","jungle"}){VANILLA.put(wood+"_log",Blocks.LOG);VANILLA.put(wood+"_wood",Blocks.LOG);VANILLA.put(wood+"_leaves",Blocks.LEAVES);}
        for(String wood:new String[]{"acacia","dark_oak"}){VANILLA.put(wood+"_log",Blocks.LOG2);VANILLA.put(wood+"_wood",Blocks.LOG2);VANILLA.put(wood+"_leaves",Blocks.LEAVES2);}
    }
    private ModernRegistry() { }
    /** Prototype properties do not depend on a feature being registered/enabled. */
    public static Block prototype(String name) {
        if(VANILLA.containsKey(name))return VANILLA.get(name);
        ResourceLocation id=new ResourceLocation("minecraft",name);
        if(ForgeRegistries.BLOCKS.containsKey(id))return ForgeRegistries.BLOCKS.getValue(id);
        ResourceLocation modern=new ResourceLocation("farmers_future_delight",name);
        if(ForgeRegistries.BLOCKS.containsKey(modern))return ForgeRegistries.BLOCKS.getValue(modern);
        Block local=FFDItems.localBlock(new ResourceLocation("farmers_future_delight",name));
        if(local!=null)return local;
        try {
            java.lang.reflect.Field field=xy177.farmersfuturedelight.common.registry.FFDBlocks.class.getField(name.toUpperCase(Locale.ROOT));
            if(Block.class.isAssignableFrom(field.getType()))return (Block)field.get(null);
        }catch(ReflectiveOperationException ignored){ }
        throw new IllegalStateException("Unknown source block prototype minecraft:"+name);
    }
    public static ItemStack stack(String name,int count) {
        ResourceLocation id=Content.effectiveItemId(Content.id(name));
        if(id.equals(Content.id("acid_bucket"))) return Acid.bucket(count);
        if(id.getNamespace().equals("deeperdarker")) {
            Item own=Content.ITEMS.get(id.getPath());return own==null?ItemStack.EMPTY:new ItemStack(own,count);
        }
        if(id.toString().equals("minecraft:lapis_lazuli"))return new ItemStack(Items.DYE,count,4);
        if(id.toString().equals("minecraft:bone_meal"))return new ItemStack(Items.DYE,count,15);
        if((id.getNamespace().equals("minecraft")||id.getNamespace().equals("farmers_future_delight"))
                &&(id.getPath().equals("raw_iron")||id.getPath().equals("raw_iron_block"))&&TemplateData.rawOreDisabled("iron"))return new ItemStack(Blocks.IRON_ORE,count);
        if((id.getNamespace().equals("minecraft")||id.getNamespace().equals("farmers_future_delight"))
                &&(id.getPath().equals("raw_gold")||id.getPath().equals("raw_gold_block"))&&TemplateData.rawOreDisabled("gold"))return new ItemStack(Blocks.GOLD_ORE,count);
        if(id.getNamespace().equals("minecraft")) {
            ItemStack mapped=xy177.farmersfuturedelight.common.registry.FFDModernItemLookup.resolve(name);
            if(!mapped.isEmpty()){mapped.setCount(count);return mapped;}
            for(EnumDyeColor dye:EnumDyeColor.values())if(id.getPath().equals(dye.getName()+"_dye"))return new ItemStack(Items.DYE,count,dye.getDyeDamage());
            if(id.getPath().equals("chain"))return FFDItems.effectiveStack(FFDItems.IRON_CHAIN,count);
            if(id.getPath().equals("scute")||id.getPath().equals("turtle_scute"))return FFDItems.effectiveStack(FFDItems.TURTLE_SCUTE,count);
        }
        if(ForgeRegistries.ITEMS.containsKey(id))return new ItemStack(ForgeRegistries.ITEMS.getValue(id),count);
        if(id.getNamespace().equals("minecraft"))id=new ResourceLocation("farmers_future_delight",id.getPath());
        if(FFD_ITEMS.isEmpty())try {
            for(java.lang.reflect.Field field:FFDItems.class.getFields()) {
                if(Item.class.isAssignableFrom(field.getType()))remember((Item)field.get(null));
                else if(field.getType().isArray()&&Item.class.isAssignableFrom(field.getType().getComponentType()))
                    for(Item item:(Item[])field.get(null))remember(item);
            }
        }catch(IllegalAccessException failure){throw new IllegalStateException(failure);}
        Item local=FFD_ITEMS.get(id);
        if(local==null)local=FFDItems.localBlockItem(id);
        return local==null?ItemStack.EMPTY:FFDItems.effectiveStack(local,count);
    }
    private static void remember(Item item){if(item!=null&&item.getRegistryName()!=null)FFD_ITEMS.put(item.getRegistryName(),item);}
    public static IBlockState state(String name) {
        if(name.startsWith("deeperdarker:"))return Content.block(name).getDefaultState();
        if(name.startsWith("minecraft:")&&VANILLA.containsKey(name.substring(10)))return VANILLA.get(name.substring(10)).getDefaultState();
        return sculk.core.world.CoreWorldData.state(name);
    }
}
