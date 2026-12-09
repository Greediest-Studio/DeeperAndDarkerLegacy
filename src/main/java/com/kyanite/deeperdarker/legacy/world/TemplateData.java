package com.kyanite.deeperdarker.legacy.world;

import com.kyanite.deeperdarker.legacy.content.*;
import net.minecraft.block.*;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.util.*;
import xy177.farmersfuturedelight.common.block.BlockSculkVein;
import xy177.farmersfuturedelight.common.FFDConfig;
import xy177.farmersfuturedelight.common.worldgen.FFDJigsawPlacement;

public final class TemplateData {
    private TemplateData(){}
    public static java.util.function.BiPredicate<IBlockState,java.util.Random> extraPredicate(com.google.gson.JsonObject definition){
        if(definition==null||!"minecraft:random_blockstate_match".equals(SourceData.text(definition,"predicate_type","")))return null;
        IBlockState expected=FFDJigsawPlacement.parseFinalState(definition.get("block_state").getAsString());float probability=definition.get("probability").getAsFloat();
        return (actual,random)->expected.equals(actual)&&random.nextFloat()<probability;
    }
    /** Apply the same missing raw-ore fallback as ASL when FFD disables its raw material content. */
    public static boolean rawOreDisabled(String material){
        return FFDConfig.rawOreMode==FFDConfig.FeatureMode.DISABLED||!FFDConfig.isRawOreMaterialEnabled(material);
    }
    public static IBlockState rawOreFallback(String encoded){
        String name=encoded;
        int opening=name.indexOf('[');if(opening>=0)name=name.substring(0,opening);
        if(name.equals("minecraft:raw_iron_block")&&rawOreDisabled("iron"))return Blocks.IRON_ORE.getDefaultState();
        if(name.equals("minecraft:raw_gold_block")&&rawOreDisabled("gold"))return Blocks.GOLD_ORE.getDefaultState();
        return null;
    }
    public static NBTTagCompound prepare(NBTTagCompound n,ResourceLocation template){
        if(!template.getNamespace().equals("deeperdarker"))return n;
        NBTTagList palette=n.getTagList("palette",10);
        NBTTagCompound[] additions=new NBTTagCompound[palette.tagCount()];
        for(int i=0;i<palette.tagCount();i++){
            NBTTagCompound entry=palette.getCompoundTagAt(i);String id=entry.getString("Name");
            NBTTagCompound props=entry.getCompoundTag("Properties");
            additions[i]=specialTile(id,props);
            if(id.equals("minecraft:cobweb"))entry.setString("Name","minecraft:web");
            if(id.equals("minecraft:wall_torch"))entry.setString("Name","minecraft:torch");
            if(id.equals("minecraft:water_cauldron"))entry.setString("Name","minecraft:cauldron");
            if(id.equals("minecraft:redstone_wall_torch")){
                entry.setString("Name",entry.getCompoundTag("Properties").getString("lit").equals("false")?"minecraft:unlit_redstone_torch":"minecraft:redstone_torch");
                entry.getCompoundTag("Properties").removeTag("lit");
            }
            if(id.equals("minecraft:tnt")){props.setString("explode",props.getString("unstable"));props.removeTag("unstable");}
            if(id.equals("minecraft:chest")||id.equals("minecraft:trapped_chest"))props.removeTag("type");
            if(id.endsWith("_button")&&props.hasKey("face",8)){
                String face=props.getString("face");if(!face.equals("wall"))props.setString("facing",face.equals("floor")?"up":"down");props.removeTag("face");
            }
            IBlockState vanilla=vanillaState(entry);
            if(vanilla!=null){palette.set(i,NBTUtil.writeBlockState(new NBTTagCompound(),vanilla));continue;}
            if(id.startsWith("deeperdarker:")||id.equals("minecraft:sculk_vein"))palette.set(i,NBTUtil.writeBlockState(new NBTTagCompound(),state(entry)));
        }
        NBTTagList blocks=n.getTagList("blocks",10);
        for(int i=0;i<blocks.tagCount();i++){
            NBTTagCompound block=blocks.getCompoundTagAt(i);NBTTagCompound extra=additions[block.getInteger("state")];
            if(extra!=null){NBTTagCompound tile=block.getCompoundTag("nbt");tile.merge(extra);block.setTag("nbt",tile);}
            if(block.hasKey("nbt",10)){
                NBTTagCompound tile=block.getCompoundTag("nbt");inventory(tile);
                if(tile.hasKey("final_state",8)){
                    NBTTagCompound finalState=decode(tile.getString("final_state"));
                    NBTTagCompound data=specialTile(finalState.getString("Name"),finalState.getCompoundTag("Properties"));
                    tile.setString("final_state",encoded(NBTUtil.writeBlockState(new NBTTagCompound(),state(finalState))));
                    if(data!=null)tile.setTag("dadl_final_data",data);
                }
            }
        }
        NBTTagList entities=n.getTagList("entities",10);for(int i=0;i<entities.tagCount();i++)inventory(entities.getCompoundTagAt(i).getCompoundTag("nbt"));
        return n;
    }
    private static int color(String id,String suffix){
        for(EnumDyeColor dye:EnumDyeColor.values())if(id.equals("minecraft:"+(dye==EnumDyeColor.SILVER?"light_gray":dye.getName())+suffix))return dye.getMetadata();
        return -1;
    }
    private static int skull(String id){String name=id.replace("_wall_","_");String[] names={"skeleton_skull","wither_skeleton_skull","zombie_head","player_head","creeper_head","dragon_head"};for(int i=0;i<names.length;i++)if(name.equals("minecraft:"+names[i]))return i;return -1;}
    private static NBTTagCompound specialTile(String id,NBTTagCompound props){
        NBTTagCompound result=new NBTTagCompound();int color=color(id,"_bed");
        if(id.startsWith("minecraft:potted_")&&xy177.farmersfuturedelight.common.registry.FFDItems.localBlock(new ResourceLocation("farmers_future_delight",id.substring(10)))==null){
            ItemStack plant=ModernRegistry.stack("minecraft:"+id.substring("minecraft:potted_".length()),1);
            if(plant.isEmpty())throw new IllegalArgumentException("Unknown DAD template pot "+id);
            result.setString("Item",plant.getItem().getRegistryName().toString());result.setInteger("Data",plant.getMetadata());
        }
        if(color>=0)result.setInteger("color",color);
        color=color(id,id.endsWith("_wall_banner")?"_wall_banner":"_banner");if(color>=0)result.setInteger("Base",15-color);
        int skull=skull(id);if(skull>=0){result.setByte("SkullType",(byte)skull);result.setByte("Rot",(byte)(props.hasKey("rotation",8)?Integer.parseInt(props.getString("rotation")):0));}
        return result.isEmpty()?null:result;
    }
    /** Flattened vanilla IDs that FFD's strict structure parser does not map. */
    private static IBlockState vanillaState(NBTTagCompound entry){
        String id=entry.getString("Name");if(!id.startsWith("minecraft:"))return null;
        NBTTagCompound props=entry.getCompoundTag("Properties").copy();IBlockState state=null;
        if(id.equals("minecraft:raw_iron_block")&&rawOreDisabled("iron"))return Blocks.IRON_ORE.getDefaultState();
        if(id.equals("minecraft:raw_gold_block")&&rawOreDisabled("gold"))return Blocks.GOLD_ORE.getDefaultState();
        if(id.startsWith("minecraft:potted_")){
            Block local=xy177.farmersfuturedelight.common.registry.FFDItems.localBlock(new ResourceLocation("farmers_future_delight",id.substring(10)));
            state=local==null?Blocks.FLOWER_POT.getDefaultState():xy177.farmersfuturedelight.common.registry.FFDItems.effectiveBlockState(local);
            if(state==null)throw new IllegalArgumentException("Unavailable DAD template pot "+id);
        }
        if(color(id,"_bed")>=0)state=Blocks.BED.getDefaultState();
        if(color(id,"_banner")>=0)state=Blocks.STANDING_BANNER.getDefaultState();
        if(color(id,"_wall_banner")>=0)state=Blocks.WALL_BANNER.getDefaultState();
        if(color(id,"_concrete")>=0)state=Blocks.CONCRETE.getStateFromMeta(color(id,"_concrete"));
        if(color(id,"_concrete_powder")>=0)state=Blocks.CONCRETE_POWDER.getStateFromMeta(color(id,"_concrete_powder"));
        if(skull(id)>=0){state=Blocks.SKULL.getDefaultState().withProperty(BlockSkull.FACING,id.contains("_wall_")?EnumFacing.byName(props.getString("facing")):EnumFacing.UP);props.removeTag("rotation");props.removeTag("powered");}
        if(state==null&&!Block.REGISTRY.containsKey(new ResourceLocation(id))){
            ItemStack mapped=xy177.farmersfuturedelight.common.registry.FFDModernItemLookup.resolve(id);
            Block block=Block.getBlockFromItem(mapped.getItem());
            if(!mapped.isEmpty()&&block!=Blocks.AIR&&block.getRegistryName().getNamespace().equals("minecraft"))state=block.getStateFromMeta(mapped.getMetadata());
        }
        if(state==null)return null;
        if(state.getBlock() instanceof BlockSlab&&props.hasKey("type",8)){
            String type=props.getString("type");props.removeTag("type");
            if(type.equals("double")){Block block=state.getBlock()==Blocks.WOODEN_SLAB?Blocks.DOUBLE_WOODEN_SLAB:state.getBlock()==Blocks.STONE_SLAB2?Blocks.DOUBLE_STONE_SLAB2:Blocks.DOUBLE_STONE_SLAB;state=block.getStateFromMeta(state.getBlock().getMetaFromState(state));}
            else props.setString("half",type);
        }
        for(String key:props.getKeySet()){
            if(key.equals("waterlogged")&&props.getString(key).equals("false"))continue;
            if(state.getBlock() instanceof BlockLeaves){if(key.equals("persistent")){state=state.withProperty(BlockLeaves.DECAYABLE,!props.getString(key).equals("true"));continue;}if(key.equals("distance")){state=state.withProperty(BlockLeaves.CHECK_DECAY,false);continue;}}
            IProperty<?> property=state.getBlock().getBlockState().getProperty(key);
            if(property==null||!property.parseValue(props.getString(key)).isPresent())throw new IllegalArgumentException("Unmapped vanilla template property "+id+" "+key+"="+props.getString(key));
            state=LegacyBlocks.Stateful.set(state,property,props.getString(key));
        }
        return state;
    }
    public static IBlockState state(NBTTagCompound entry){
        String id=entry.getString("Name");NBTTagCompound properties=entry.getCompoundTag("Properties");
        IBlockState vanilla=vanillaState(entry);if(vanilla!=null)return vanilla;
        if(id.equals("minecraft:sculk_vein")){
            int mask=0;for(EnumFacing face:EnumFacing.values())if(properties.getString(face.getName()).equals("true"))mask|=BlockSculkVein.bit(face);
            return BlockSculkVein.stateFor(mask,properties.getString("waterlogged").equals("true"));
        }
        if(!id.startsWith("deeperdarker:"))return FFDJigsawPlacement.parseFinalState(encoded(entry));
        if(!Content.BLOCKS.containsKey(id.substring(13)))throw new IllegalArgumentException("Unknown DAD template material "+id);
        IBlockState state=Content.block(id).getDefaultState();
        for(String name:properties.getKeySet()){
            String value=properties.getString(name);
            if(value.equals("low")||value.equals("tall"))value="true";else if(value.equals("none"))value="false";
            state=LegacyBlocks.Stateful.with(state,name,value);
        }
        return state;
    }
    private static NBTTagCompound decode(String text){
        NBTTagCompound state=new NBTTagCompound();int opening=text.indexOf('[');state.setString("Name",opening<0?text:text.substring(0,opening));
        if(opening>=0){NBTTagCompound props=new NBTTagCompound();for(String pair:text.substring(opening+1,text.length()-1).split(",")){String[] kv=pair.split("=",2);if(kv.length==2)props.setString(kv[0],kv[1]);}state.setTag("Properties",props);}
        return state;
    }
    private static String encoded(NBTTagCompound entry){String s=entry.getString("Name");NBTTagCompound p=entry.getCompoundTag("Properties");java.util.StringJoiner j=new java.util.StringJoiner(",","[","]");for(String key:p.getKeySet())j.add(key+"="+p.getString(key));return p.isEmpty()?s:s+j;}
    private static void inventory(NBTTagCompound tile){
        for(String name:new String[]{"Items","HandItems","ArmorItems"}){
            NBTTagList items=tile.getTagList(name,10);
            for(int i=0;i<items.tagCount();i++){
                NBTTagCompound old=items.getCompoundTagAt(i);if(!old.hasKey("id",8))continue;
                ItemStack stack=ModernRegistry.stack(old.getString("id"),old.hasKey("Count",99)?old.getInteger("Count"):old.getInteger("count"));
                if(!stack.isEmpty()&&old.hasKey("tag",10))stack.setTagCompound(old.getCompoundTag("tag").copy());
                NBTTagCompound converted=new NBTTagCompound();if(old.hasKey("Slot"))converted.setByte("Slot",old.getByte("Slot"));if(!stack.isEmpty())stack.writeToNBT(converted);items.set(i,converted);
            }
        }
        if(tile.hasKey("Passengers",9)){NBTTagList passengers=tile.getTagList("Passengers",10);for(int i=0;i<passengers.tagCount();i++)inventory(passengers.getCompoundTagAt(i));}
    }
}
