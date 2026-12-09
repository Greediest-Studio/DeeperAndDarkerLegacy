package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.*;
import java.io.*;
import java.util.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.structure.template.*;

/** Modern fossil placement using Minecraft's existing fossil templates. */
final class CaveFossils {
    private static final Map<String,NBTTagCompound> templates=new HashMap<>();
    static void place(CaveFeatures f,CaveFeatures.Context c,JsonObject p,int x,int y,int z,Random r){
        Rotation rotation=Rotation.values()[r.nextInt(4)];int choice=r.nextInt(p.getAsJsonArray("fossil_structures").size());
        NBTTagCompound bone=template(p.getAsJsonArray("fossil_structures").get(choice).getAsString());
        NBTTagCompound coal=template(p.getAsJsonArray("overlay_structures").get(choice).getAsString());
        Template geometry=new Template();geometry.read(bone);BlockPos size=geometry.transformedSize(rotation);
        int ox=x-size.getX()/2,oz=z-size.getZ()/2,height=y;
        for(int dx=0;dx<size.getX();dx++)for(int dz=0;dz<size.getZ();dz++)
            height=Math.min(height,c.height(ox+dx,oz+dz,false));
        height=Math.max(height-15-r.nextInt(10),-54);
        BlockPos origin=geometry.getZeroPositionWithTransform(new BlockPos(ox,height,oz),Mirror.NONE,rotation);
        int empty=0;
        for(int dx:new int[]{0,size.getX()-1})for(int dy:new int[]{0,size.getY()-1})for(int dz:new int[]{0,size.getZ()-1}){
            IBlockState state=c.get(ox+dx,height+dy,oz+dz);if(state.getBlock()==Blocks.AIR||state.getBlock()==Blocks.WATER||state.getBlock()==Blocks.LAVA)empty++;
        }
        if(empty>p.get("max_empty_corners_allowed").getAsInt())return;
        write(f,c,bone,origin,rotation,.9F,false,r);
        write(f,c,coal,origin,rotation,.1F,p.get("overlay_processors").getAsString().endsWith("diamonds"),r);
    }
    private static synchronized NBTTagCompound template(String id){
        return templates.computeIfAbsent(id,key->{
            String path=key.substring("minecraft:fossil/".length()).replaceAll("_(\\d)","_0$1");
            try(InputStream in=CaveFossils.class.getResourceAsStream("/assets/minecraft/structures/fossils/fossil_"+path+".nbt")){
                if(in==null)throw new IllegalStateException("Missing vanilla fossil "+key);
                return CompressedStreamTools.readCompressed(in);
            }catch(IOException e){throw new IllegalStateException(key,e);}
        });
    }
    private static void write(CaveFeatures f,CaveFeatures.Context c,NBTTagCompound n,BlockPos origin,Rotation rotation,float integrity,boolean diamonds,Random r){
        NBTTagList palette=n.getTagList("palette",10),blocks=n.getTagList("blocks",10);
        PlacementSettings settings=new PlacementSettings().setRotation(rotation);
        // StructurePlaceSettings selects a palette even for a single-palette template.
        r.nextInt(1);
        List<NBTTagCompound> ordered=new ArrayList<>();for(int i=0;i<blocks.tagCount();i++)ordered.add(blocks.getCompoundTagAt(i));
        ordered.sort(Comparator.comparingInt((NBTTagCompound b)->b.getTagList("pos",3).getIntAt(1)).thenComparingInt(b->b.getTagList("pos",3).getIntAt(0)).thenComparingInt(b->b.getTagList("pos",3).getIntAt(2)));
        Map<BlockPos,IBlockState> processed=new LinkedHashMap<>();
        for(NBTTagCompound block:ordered){
            NBTTagList a=block.getTagList("pos",3);BlockPos pos=origin.add(Template.transformedBlockPos(settings,new BlockPos(a.getIntAt(0),a.getIntAt(1),a.getIntAt(2))));
            if(r.nextFloat()>integrity)continue;
            if(f.matches(c.get(pos.getX(),pos.getY(),pos.getZ()),"minecraft:features_cannot_replace"))continue;
            IBlockState state=TemplateData.state(palette.getCompoundTagAt(block.getInteger("state"))).withRotation(rotation);
            if(diamonds&&state.getBlock()==Blocks.COAL_ORE)state=com.kyanite.deeperdarker.legacy.content.ModernRegistry.state("minecraft:deepslate_diamond_ore");
            processed.put(pos,state);
        }
        for(Map.Entry<BlockPos,IBlockState> block:processed.entrySet()){
            BlockPos pos=block.getKey();
            c.set(pos.getX(),pos.getY(),pos.getZ(),block.getValue());
        }
    }
}
