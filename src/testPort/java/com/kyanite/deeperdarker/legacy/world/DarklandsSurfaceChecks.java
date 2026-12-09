package com.kyanite.deeperdarker.legacy.world;

import com.kyanite.deeperdarker.legacy.content.Content;
import java.lang.reflect.Field;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.init.Blocks;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import sculk.core.world.*;

/** A palette ownership/height boundary is not an exposed terrain surface. */
public final class DarklandsSurfaceChecks {
    public static void run(WorldServer world,BiConsumer<Boolean,String> check)throws Exception{
        SculkBiomeProvider darklands=new SculkBiomeProvider(world.getSeed());
        Field list=SculkBiomeProvider.class.getDeclaredField("underground");list.setAccessible(true);
        List<?> entries=(List<?>)list.get(darklands);Field biome=entries.get(0).getClass().getDeclaredField("biome");biome.setAccessible(true);
        entries.removeIf(e->{try{return biome.get(e)!=OthersideBiomes.BIOMES.get("darklands");}catch(IllegalAccessException ex){throw new RuntimeException(ex);}});
        SculkChunkGenerator generator=(SculkChunkGenerator)world.getChunkProvider().chunkGenerator;
        OthersideTerrain painter=new OthersideTerrain(world,generator);
        int tissue=0,capInteriors=0;
        for(int cx:new int[]{-7,0,11,37}){
            int cz=-cx-3;
            for(SculkBiomeProvider provider:new SculkBiomeProvider[]{darklands,(SculkBiomeProvider)world.getBiomeProvider()}){
                SculkTerrainBuffer buffer=new SculkTerrainBuffer(new Chunk(world,cx,cz));painter.paintSurfaceOnly(buffer,provider);
                for(int x=0;x<16;x++)for(int z=0;z<16;z++){
                    int gx=cx*16+x,gz=cz*16+z;
                    if(generator.undergroundDensity(gx,46,gz)>0&&generator.undergroundDensity(gx,47,gz)>0)capInteriors++;
                    for(int y=-63;y<=46;y++)if(buffer.get(x,y,z).getBlock()==Content.block("sculk_tissue")){
                        tissue++;
                        check.accept(generator.undergroundDensity(gx,y,gz)>0&&generator.undergroundDensity(gx,y+1,gz)<=0,
                                "Darklands tissue must face natural air, not a height/biome boundary at "+gx+","+y+","+gz);
                    }
                }
            }
        }
        check.accept(tissue>20,"Darklands keeps its natural tissue surfaces");
        check.accept(capInteriors>20,"fixture covers solid rock crossing the cave coating cap");
        // Spatially coherent palette transitions must not jump 24 blocks
        // between adjacent columns and shred a one-block tissue surface.
        Class<?> regions=Class.forName("sculk.core.world.SculkCaveRegions");
        java.lang.reflect.Constructor<?> constructor=regions.getDeclaredConstructor(long.class);constructor.setAccessible(true);
        Object sampler=constructor.newInstance(world.getSeed());
        java.lang.reflect.Method offset=regions.getDeclaredMethod("materialOffset",int.class,int.class,int.class);offset.setAccessible(true);
        for(int x=-40;x<=40;x++)for(int z=-40;z<=40;z++)for(int axis=0;axis<3;axis++){
            int a=(Integer)offset.invoke(sampler,x,z,axis),b=(Integer)offset.invoke(sampler,x+1,z,axis),c=(Integer)offset.invoke(sampler,x,z+1,axis);
            check.accept(Math.abs(a)<=12&&Math.abs(a-b)<=3&&Math.abs(a-c)<=3,"material ecotone varies continuously across negative/positive coordinates");
        }
    }
}
