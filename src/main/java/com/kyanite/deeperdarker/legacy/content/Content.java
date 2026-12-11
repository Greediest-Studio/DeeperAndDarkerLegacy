package com.kyanite.deeperdarker.legacy.content;

import com.google.gson.*;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import sculk.core.world.CoreWorldData;
import sculk.core.api.SculkMaterials;
import com.kyanite.deeperdarker.legacy.world.TemplateData;

@Mod.EventBusSubscriber(modid="deeperdarker")
public final class Content {
    public static final Map<String,Block> BLOCKS=new LinkedHashMap<>();
    public static final Map<String,Item> ITEMS=new LinkedHashMap<>();
    public static final Map<String,JsonObject> DEFINITIONS=new LinkedHashMap<>();
    public static final Map<String,SoundEvent> SOUNDS=new LinkedHashMap<>();
    private static final ResourceLocation OLD_ACID_BUCKET=id("acid_bucket");
    private static final ResourceLocation SCULK_BONE=id("sculk_bone");
    private static final ResourceLocation RAW_LEAD=id("raw_lead");
    private static final ResourceLocation RAW_LEAD_BLOCK=id("raw_lead_block");
    private static final ResourceLocation LEAD_ORE=id("sculk_stone_lead_ore");
    private static final ResourceLocation LEAD_BLOCK=id("lead_block");
    public static final CreativeTabs TAB=new CreativeTabs("deeperdarker") {
        @Override public ItemStack createIcon() { return new ItemStack(item("heart_of_the_deep")); }
        @Override @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        public void displayAllRelevantItems(NonNullList<ItemStack> stacks) {
            super.displayAllRelevantItems(stacks);
            stacks.add(Acid.bucket(1));
        }
    };
    public static ResourceLocation id(String name) { return new ResourceLocation(name.contains(":")?name:"deeperdarker:"+name); }
    public static Block block(String name) {
        ResourceLocation id=id(name); Block own=BLOCKS.get(id.getPath());
        return "deeperdarker".equals(id.getNamespace())&&own!=null?own:CoreWorldData.state(id.toString()).getBlock();
    }
    public static Item item(String name) {
        ResourceLocation id=effectiveItemId(id(name));Item own=ITEMS.get(id.getPath());
        if("deeperdarker".equals(id.getNamespace())&&own!=null)return own;
        return ForgeRegistries.ITEMS.getValue(id);
    }
    static ResourceLocation effectiveItemId(ResourceLocation itemId) {
        return SCULK_BONE.equals(itemId) && SculkMaterials.mergesWardenBone() ? SculkMaterials.WARDEN_CLAWS : itemId;
    }
    static boolean rawLeadDisabled(ResourceLocation id) {
        return (RAW_LEAD.equals(id) || RAW_LEAD_BLOCK.equals(id)) && TemplateData.rawOreDisabled("lead");
    }
    @SubscribeEvent public static void blocks(RegistryEvent.Register<Block> event) {
        for(JsonElement e:SourceData.CONTENT.getAsJsonArray("blocks")) {
            JsonObject d=e.getAsJsonObject();DEFINITIONS.put(d.get("id").getAsString(),d);
        }
        for(JsonObject d:DEFINITIONS.values()) {
            String name=d.get("id").getAsString();
            if (rawLeadDisabled(id(name))) continue;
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
            ResourceLocation itemId=id(name);
            if (OLD_ACID_BUCKET.equals(itemId) || !effectiveItemId(itemId).equals(itemId) || rawLeadDisabled(itemId)) continue;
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
        for (RegistryEvent.MissingMappings.Mapping<Item> mapping : event.getMappings()) {
            if (SpawnEgg.legacyTarget(mapping.key.toString()) != null) mapping.remap(Items.SPAWN_EGG);
            else if (OLD_ACID_BUCKET.equals(mapping.key)) mapping.remap(Acid.bucket(1).getItem());
            else if (!effectiveItemId(mapping.key).equals(mapping.key)) mapping.remap(item(mapping.key.toString()));
            else if (rawLeadDisabled(mapping.key)) mapping.remap(ITEMS.get(rawLeadReplacement(mapping.key).getPath()));
        }
    }
    @SubscribeEvent public static void missingBlocks(RegistryEvent.MissingMappings<Block> event) {
        for (RegistryEvent.MissingMappings.Mapping<Block> mapping : event.getMappings()) {
            if (RAW_LEAD_BLOCK.equals(mapping.key) && rawLeadDisabled(mapping.key)) mapping.remap(BLOCKS.get(LEAD_BLOCK.getPath()));
        }
    }
    private static ResourceLocation rawLeadReplacement(ResourceLocation id) {
        return RAW_LEAD.equals(id) ? LEAD_ORE : LEAD_BLOCK;
    }
    public static NBTTagCompound migrateItem(NBTTagCompound saved) {
        String oldId=saved.getString("id");
        ResourceLocation rawLeadId=RAW_LEAD.toString().equals(oldId) ? RAW_LEAD : RAW_LEAD_BLOCK.toString().equals(oldId) ? RAW_LEAD_BLOCK : null;
        if (rawLeadId != null && rawLeadDisabled(rawLeadId)) {
            NBTTagCompound result=saved.copy();
            result.setString("id",rawLeadReplacement(rawLeadId).toString());
            return result;
        }
        if (SCULK_BONE.toString().equals(oldId) && SculkMaterials.mergesWardenBone()) {
            NBTTagCompound result=saved.copy();
            result.setString("id",SculkMaterials.WARDEN_CLAWS.toString());
            return result;
        }
        if (!OLD_ACID_BUCKET.toString().equals(oldId)) return SpawnEgg.migrate(saved);
        ItemStack bucket=Acid.bucket(1);
        if (bucket.isEmpty()) return saved;
        NBTTagCompound result=saved.copy();
        NBTTagCompound tag=result.getCompoundTag("tag");
        tag.merge(bucket.getTagCompound());
        result.setTag("tag",tag);
        result.setString("id",bucket.getItem().getRegistryName().toString());
        result.setShort("Damage",(short)0);
        result.removeTag("ForgeCaps");
        return result;
    }
    @SubscribeEvent public static void sounds(RegistryEvent.Register<SoundEvent> event) {
        try(java.io.InputStream in=Content.class.getResourceAsStream("/assets/deeperdarker/sounds.json")) {
            JsonObject sounds=new JsonParser().parse(new java.io.InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            for(Map.Entry<String,JsonElement> entry:sounds.entrySet()) { String name=entry.getKey();SoundEvent sound=new SoundEvent(id(name)).setRegistryName(id(name));event.getRegistry().register(sound);SOUNDS.put(name,sound); }
        }catch(java.io.IOException ex){throw new IllegalStateException(ex);}
    }
    private static final class BlockPosHolder { static final net.minecraft.util.math.BlockPos ZERO=net.minecraft.util.math.BlockPos.ORIGIN; }
}
