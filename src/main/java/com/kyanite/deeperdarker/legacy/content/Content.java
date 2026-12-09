package com.kyanite.deeperdarker.legacy.content;

import com.google.gson.*;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import sculk.core.world.CoreWorldData;

@Mod.EventBusSubscriber(modid="deeperdarker")
public final class Content {
    public static final Map<String,Block> BLOCKS=new LinkedHashMap<>();
    public static final Map<String,Item> ITEMS=new LinkedHashMap<>();
    public static final Map<String,JsonObject> DEFINITIONS=new LinkedHashMap<>();
    public static final Map<String,SoundEvent> SOUNDS=new LinkedHashMap<>();
    public static final CreativeTabs TAB=new CreativeTabs("deeperdarker") {
        @Override public ItemStack createIcon() { return new ItemStack(item("heart_of_the_deep")); }
    };
    public static ResourceLocation id(String name) { return new ResourceLocation(name.contains(":")?name:"deeperdarker:"+name); }
    public static Block block(String name) {
        ResourceLocation id=id(name); Block own=BLOCKS.get(id.getPath());
        return "deeperdarker".equals(id.getNamespace())&&own!=null?own:CoreWorldData.state(id.toString()).getBlock();
    }
    public static Item item(String name) {
        ResourceLocation id=id(name);Item own=ITEMS.get(id.getPath());
        if("deeperdarker".equals(id.getNamespace())&&own!=null)return own;
        return ForgeRegistries.ITEMS.getValue(id);
    }
    @SubscribeEvent public static void blocks(RegistryEvent.Register<Block> event) {
        for(JsonElement e:SourceData.CONTENT.getAsJsonArray("blocks")) {
            JsonObject d=e.getAsJsonObject();DEFINITIONS.put(d.get("id").getAsString(),d);
        }
        for(JsonObject d:DEFINITIONS.values()) {
            String name=d.get("id").getAsString();
            Block base=prototype(d,new HashSet<>());
            Block b=LegacyBlocks.create(d,base);
            b.setRegistryName(id(name));b.setTranslationKey("deeperdarker."+name);b.setCreativeTab(TAB);
            b.setHardness(SourceData.number(d,"hardness",base.getDefaultState().getBlockHardness(null,BlockPosHolder.ZERO)));
            b.setResistance(SourceData.number(d,"resistance",base.getExplosionResistance(null)*5F/3F));
            b.setLightLevel(SourceData.number(d,"light",base.getLightValue(base.getDefaultState()))/15F);
            b.slipperiness=base.slipperiness;
            SoundType sound=base.getSoundType();
            if(d.has("sound")) try { sound=(SoundType)SoundType.class.getField(d.get("sound").getAsString()).get(null); }catch(ReflectiveOperationException ignored) { }
            ObfuscationReflectionHelper.setPrivateValue(Block.class,b,sound,"field_149762_H");
            if(base.getMaterial(base.getDefaultState())==net.minecraft.block.material.Material.ROCK)b.setHarvestLevel("pickaxe",0);
            event.getRegistry().register(b);BLOCKS.put(name,b);
        }
    }
    private static Block prototype(JsonObject d,Set<String> seen) {
        String copy=SourceData.text(d,"copy","");
        if(copy.isEmpty())return Blocks.STONE;
        if(!seen.add(copy)) throw new IllegalStateException("Cyclic block prototype "+copy);
        if(BLOCKS.containsKey(copy))return BLOCKS.get(copy);
        if(DEFINITIONS.containsKey(copy))return prototype(DEFINITIONS.get(copy),seen);
        try { return ModernRegistry.prototype(copy); }
        catch(IllegalStateException failure) { throw new IllegalStateException("Missing FFD block required by "+d.get("id")+": "+copy,failure); }
    }
    @SubscribeEvent public static void items(RegistryEvent.Register<Item> event) {
        for(Map.Entry<String,Block> entry:BLOCKS.entrySet()) {
            JsonObject d=DEFINITIONS.get(entry.getKey());if(!SourceData.flag(d,"item"))continue;
            Item item=entry.getValue() instanceof BlockDoor?new ItemDoor(entry.getValue()):
                    entry.getValue() instanceof LegacyBlocks.Slab?new LegacyBlocks.SlabItem((LegacyBlocks.Slab)entry.getValue()):new ItemBlock(entry.getValue());
            registerItem(event,entry.getKey(),item);
        }
        for(JsonElement e:SourceData.CONTENT.getAsJsonArray("items")) {
            JsonObject d=e.getAsJsonObject();
            String name=d.get("id").getAsString();
            if ("SpawnEggItem".equals(d.get("base").getAsString())) {
                SpawnEgg.register(name.substring(0,name.length()-"_spawn_egg".length()),d);
            } else registerItem(event,name,LegacyItems.create(d));
        }
        SpawnEgg.register("blooming_golem", 0x164842, 0xE597C8);
        SpawnEgg.register("floater", 0x233243, 0x4EACBB);
        SpawnEgg.register("overcast_vessel", 0x3E3C49, 0xC0A572);
        SpawnEgg.register("overcaster", 0x313A55, 0x76A3C4);
        SpawnEgg.register("overseer", 0x172B3C, 0xA882DC);
        SpawnEgg.register("sculk_millipede", 0x163B43, 0x40C3AE);
        LegacyOreDictionary.register();
    }
    private static void registerItem(RegistryEvent.Register<Item> event,String name,Item item) {
        item.setRegistryName(id(name));item.setTranslationKey("deeperdarker."+name);item.setCreativeTab(TAB);
        event.getRegistry().register(item);ITEMS.put(name,item);
    }
    @SubscribeEvent public static void missingItems(RegistryEvent.MissingMappings<Item> event) {
        for (RegistryEvent.MissingMappings.Mapping<Item> mapping : event.getMappings())
            if (SpawnEgg.legacyTarget(mapping.key.toString()) != null) mapping.remap(net.minecraft.init.Items.SPAWN_EGG);
    }
    @SubscribeEvent public static void sounds(RegistryEvent.Register<SoundEvent> event) {
        try(java.io.InputStream in=Content.class.getResourceAsStream("/assets/deeperdarker/sounds.json")) {
            JsonObject sounds=new JsonParser().parse(new java.io.InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            for(Map.Entry<String,JsonElement> entry:sounds.entrySet()) { String name=entry.getKey();SoundEvent sound=new SoundEvent(id(name)).setRegistryName(id(name));event.getRegistry().register(sound);SOUNDS.put(name,sound); }
        }catch(java.io.IOException ex){throw new IllegalStateException(ex);}
    }
    private static final class BlockPosHolder { static final net.minecraft.util.math.BlockPos ZERO=net.minecraft.util.math.BlockPos.ORIGIN; }
}
