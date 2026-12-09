package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.*;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.init.Blocks;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import sculk.core.api.SculkWorldgenRegistry;
import sculk.core.world.*;

/** Statistical distribution plus actual Darklands palette regression. */
public final class CaveBiomeChecks {
    public static void run(WorldServer world,BiConsumer<Boolean,String> check)throws Exception {
        Map<String,Integer> counts=new TreeMap<>();
        for(SculkWorldgenRegistry.ClimateBiome b:SculkWorldgenRegistry.biomes())
            if(b.layer==SculkWorldgenRegistry.Layer.UNDERGROUND)counts.put(b.biome.getRegistryName().toString(),0);
        int changed=0,vertical=0,total=0;long started=System.nanoTime();
        for(long seed:new long[]{371748245L,12345L,-77127L}){
            SculkBiomeProvider p=new SculkBiomeProvider(seed),repeat=new SculkBiomeProvider(seed);
            Random random=new Random(seed);
            for(int i=0;i<32000;i++){
                int x=random.nextInt(2000000)-1000000,z=random.nextInt(2000000)-1000000,y=random.nextInt(128)-64;
                Biome b=p.undergroundBiome(x,y,z);String id=b.getRegistryName().toString();counts.put(id,counts.get(id)+1);total++;
                if(i<500){
                    check.accept(b==repeat.undergroundBiome(x,y,z),"stable cave identity independent of cache history");
                    check.accept(p.undergroundMaterialBiome(x,y,z)==repeat.undergroundMaterialBiome(x,y,z),"stable material border across chunks");
                }
                if(b!=p.undergroundMaterialBiome(x,y,z))changed++;
                if(p.undergroundBiome(x,-48,z)!=p.undergroundBiome(x,48,z))vertical++;
            }
        }
        double expected=total/(double)counts.size();
        for(Map.Entry<String,Integer> e:counts.entrySet())check.accept(Math.abs(e.getValue()-expected)<expected*.08,"equal area distribution "+e);
        check.accept(changed>total*.01&&changed<total*.2,"material mixture confined to narrow borders");
        check.accept(vertical>total/5,"underground layout remains three dimensional");

        // Force all candidates to Darklands, using the real density + palette path.
        SculkBiomeProvider fixture=new SculkBiomeProvider(world.getSeed());
        Field field=SculkBiomeProvider.class.getDeclaredField("underground");field.setAccessible(true);
        List<?> entries=(List<?>)field.get(fixture);Field biome=entries.get(0).getClass().getDeclaredField("biome");biome.setAccessible(true);
        entries.removeIf(e->{try{return biome.get(e)!=OthersideBiomes.BIOMES.get("darklands");}catch(IllegalAccessException ex){throw new RuntimeException(ex);}});
        check.accept(entries.size()==1,"Darklands has one equal-weight candidate");
        SculkChunkGenerator generator=(SculkChunkGenerator)world.getChunkProvider().chunkGenerator;
        OthersideTerrain terrain=new OthersideTerrain(world,generator);int checkedAir=0;
        check.accept(SculkHeight.toWorldY(SculkHeight.SOURCE_CAVE_SURFACE_MAX_Y)==(SculkHeight.legacyMode()?110:46),"cave surface height translation");
        for(int cx:new int[]{-7,0,11}){
            int cz=-cx-3;SculkTerrainBuffer buffer=new SculkTerrainBuffer(new Chunk(world,cx,cz));
            for(int x=0;x<16;x++)for(int z=0;z<16;z++)buffer.set(x,-64,z,Blocks.BEDROCK.getDefaultState());
            for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=47;y<=64;y++)buffer.set(x,y,z,Blocks.DIAMOND_BLOCK.getDefaultState());
            terrain.paint(buffer,fixture);
            if(!SculkWorldgenRegistry.undergroundOnly())for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=47;y<=64;y++)
                check.accept(buffer.get(x,y,z).getBlock()==Blocks.DIAMOND_BLOCK,"DAD palette cannot replace surface blocks above legacy Y110");
            for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=47;y<=64;y++)buffer.set(x,y,z,Blocks.DIAMOND_BLOCK.getDefaultState());
            new CaveFeatures().generate(buffer,fixture,world.getSeed());
            for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=47;y<=64;y++)
                check.accept(buffer.get(x,y,z).getBlock()==Blocks.DIAMOND_BLOCK,"DAD decoration retains blocks above legacy Y110");
            for(int x=0;x<16;x++)for(int z=0;z<16;z++){
                check.accept(buffer.get(x,-64,z).getBlock()==Blocks.AIR,"Darklands opens into the void");
                for(int y=-63;y<=-52;y++){
                    if(buffer.get(x,y,z).getBlock()==Blocks.AIR)checkedAir++;
                }
            }
        }
        check.accept(checkedAir>6000,"Darklands preserves upstream hollow substrate above the void");
        NativeTerrainChecks.run(world,check);
        JsonObject report=new JsonObject();report.add("counts",new Gson().toJsonTree(counts));report.addProperty("samples",total);
        report.addProperty("materialBorderSamples",changed);report.addProperty("verticalChanges",vertical);report.addProperty("darklandsNativeAirChecks",checkedAir);
        report.addProperty("millis",(System.nanoTime()-started)/1000000);
        Path path=Paths.get(System.getProperty("dadl.test.output")).getParent().resolve("cave-biomes.json");
        Files.write(path,new GsonBuilder().setPrettyPrinting().create().toJson(report).getBytes(StandardCharsets.UTF_8));
    }
}
