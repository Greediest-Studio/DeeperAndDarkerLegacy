package com.kyanite.deeperdarker.legacy.test;

import com.google.gson.*;
import com.kyanite.deeperdarker.legacy.content.*;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.structure.template.TemplateManager;
import sculk.core.world.SculkHeight;
import sculk.core.world.SculkTerrainBuffer;
import com.kyanite.deeperdarker.legacy.world.BufferedStructure;
import com.kyanite.deeperdarker.legacy.world.MazeStructure;
import com.kyanite.deeperdarker.legacy.world.MazeLayout;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.nbt.NBTTagCompound;
import xy177.farmersfuturedelight.common.worldgen.FFDJigsawPlacement;

final class StructureChecks {
    static void run(WorldServer world,BiConsumer<Boolean,String> check)throws Exception{
        if(xy177.farmersfuturedelight.common.FFDConfig.rawOreMode==xy177.farmersfuturedelight.common.FFDConfig.FeatureMode.DISABLED){
            check.accept(com.kyanite.deeperdarker.legacy.world.TemplateData.rawOreFallback("minecraft:raw_iron_block")
                    .getBlock()==net.minecraft.init.Blocks.IRON_ORE,"disabled raw iron block processor fallback");
            check.accept(com.kyanite.deeperdarker.legacy.world.TemplateData.rawOreFallback("minecraft:raw_gold_block")
                    .getBlock()==net.minecraft.init.Blocks.GOLD_ORE,"disabled raw gold block processor fallback");
            check.accept(ModernRegistry.stack("minecraft:raw_iron",1).getItem()==net.minecraft.item.Item.getItemFromBlock(net.minecraft.init.Blocks.IRON_ORE),"disabled raw iron item fallback");
            check.accept(ModernRegistry.stack("minecraft:raw_gold",1).getItem()==net.minecraft.item.Item.getItemFromBlock(net.minecraft.init.Blocks.GOLD_ORE),"disabled raw gold item fallback");
        }
        java.lang.reflect.Method read=FFDJigsawPlacement.class.getDeclaredMethod("readTemplate",TemplateManager.class,ResourceLocation.class);read.setAccessible(true);
        java.util.List<String> errors=new ArrayList<>();
        try(java.io.InputStream stream=StructureChecks.class.getResourceAsStream("/assets/deeperdarker/legacy/structures.json")){
            for(JsonElement name:new JsonParser().parse(new java.io.InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonArray()){
                try{check.accept(read.invoke(null,world.getSaveHandler().getStructureTemplateManager(),Content.id(name.getAsString()))!=null,"template "+name);}
                catch(java.lang.reflect.InvocationTargetException failure){errors.add(failure.getCause().toString());}
            }
        }
        check.accept(errors.isEmpty(),"source template validation: "+errors);
        int tiles=0,entities=0;
        for(Map.Entry<String,JsonElement> e:SourceData.DATA.entrySet())if(e.getKey().startsWith("deeperdarker/worldgen/structure/")){
            JsonObject source=e.getValue().getAsJsonObject();
            int loaded=world.getChunkProvider().getLoadedChunkCount();
            BlockPos start=new BlockPos(16000,SculkHeight.minY()+60,16000);
            BufferedStructure plan=source.has("maze_settings")?new MazeStructure(source.getAsJsonObject("maze_settings"),start,1):BufferedStructure.plan(world,source,start,new Random(1));
            if(source.has("maze_settings")){
                for(int seed=0;seed<16;seed++){
                    MazeLayout a=new MazeLayout(source.getAsJsonObject("maze_settings"),new Random(seed)),b=new MazeLayout(source.getAsJsonObject("maze_settings"),new Random(seed));
                    check.accept(Arrays.equals(a.tiles,b.tiles),"maze layout independent of chunk order");
                    check.accept(a.rooms.stream().filter(r->r.type.endsWith("/boss_room")).count()==1,"one required boss room");
                    for(int i=0;i<a.tiles.length;i++)check.accept(a.tiles[i]==MazeLayout.WALL||a.distance[i]>=0,"maze connected path and rooms");
                }
            }
            check.accept(plan.pieces()>0,"FFD source jigsaw planning "+e.getKey());
            check.accept(!plan.supported(p->net.minecraft.init.Blocks.AIR.getDefaultState(),0,12),"floating structure rejected: "+e.getKey());
            check.accept(!plan.supported(p->net.minecraft.init.Blocks.WATER.getDefaultState(),0,12),"underwater structure support rejected: "+e.getKey());
            if(plan.bounds.minY>SculkHeight.minY()&&plan.bounds.maxY<SculkHeight.undergroundRoofY())
                check.accept(plan.supported(p->net.minecraft.init.Blocks.STONE.getDefaultState(),0,12),"supported source structure accepted: "+e.getKey());
            if(plan.bounds.minY-24>SculkHeight.minY()&&plan.bounds.maxY-24<SculkHeight.undergroundRoofY()){
                java.util.function.Function<BlockPos,net.minecraft.block.state.IBlockState> lowerGround=p->p.getY()<plan.bounds.minY-24?net.minecraft.init.Blocks.STONE.getDefaultState():net.minecraft.init.Blocks.AIR.getDefaultState();
                check.accept(!plan.supported(lowerGround,0,12),"high structure rejected over distant floor: "+e.getKey());
                check.accept(plan.supported(lowerGround,-24,12),"structure can move down to real cave floor: "+e.getKey());
            }
            int nonAir=0;
            for(int cx=plan.bounds.minX>>4;cx<=plan.bounds.maxX>>4;cx++)for(int cz=plan.bounds.minZ>>4;cz<=plan.bounds.maxZ>>4;cz++){
                Chunk chunk=new Chunk(world,cx,cz);SculkTerrainBuffer buffer=new SculkTerrainBuffer(chunk);plan.place(world,buffer);buffer.install();
                for(net.minecraft.world.chunk.storage.ExtendedBlockStorage section:chunk.getBlockStorageArray())if(section!=null)for(int x=0;x<16;x++)for(int y=0;y<16;y++)for(int z=0;z<16;z++)if(section.get(x,y,z).getBlock()!=net.minecraft.init.Blocks.AIR)nonAir++;
                for(net.minecraft.tileentity.TileEntity tile:chunk.getTileEntityMap().values()){
                    NBTTagCompound data=tile.writeToNBT(new NBTTagCompound());
                    check.accept(data.getInteger("x")==tile.getPos().getX()&&data.getInteger("y")==tile.getPos().getY(),"template tile physical coordinates");
                    net.minecraft.tileentity.TileEntity copy=net.minecraft.tileentity.TileEntity.create(world,data);
                    check.accept(copy!=null&&copy.getClass()==tile.getClass(),"template tile save roundtrip "+data);tiles++;
                }
                for(net.minecraft.util.ClassInheritanceMultiMap<net.minecraft.entity.Entity> list:chunk.getEntityLists())for(net.minecraft.entity.Entity entity:list){
                    NBTTagCompound data=new NBTTagCompound();entity.writeToNBTOptional(data);
                    check.accept(net.minecraft.entity.EntityList.createEntityFromNBT(data,world)!=null,"template entity save roundtrip "+entity.getClass());entities++;
                }
            }
            check.accept(nonAir>0,"actual buffered blocks "+e.getKey());
            check.accept(world.getChunkProvider().getLoadedChunkCount()==loaded,"structure placement does not load adjacent chunks "+e.getKey());
        }
        check.accept(tiles>0,"structure containers and block entities installed before chunk publication");
        check.accept(entities>0,"structure inhabitants installed before chunk publication");
    }
}
