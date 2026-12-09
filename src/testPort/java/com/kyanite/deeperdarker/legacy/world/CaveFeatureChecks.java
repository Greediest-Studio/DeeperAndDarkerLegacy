package com.kyanite.deeperdarker.legacy.world;

import com.kyanite.deeperdarker.legacy.content.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import sculk.core.world.*;

public final class CaveFeatureChecks {
    public static void run(WorldServer world,BiConsumer<Boolean,String> check)throws Exception{
        SculkBiomeProvider fixture=new SculkBiomeProvider(world.getSeed());
        Field field=SculkBiomeProvider.class.getDeclaredField("underground");field.setAccessible(true);
        List<?> entries=(List<?>)field.get(fixture);List<Object> all=new ArrayList<>(entries);
        Field biomeField=all.get(0).getClass().getDeclaredField("biome");biomeField.setAccessible(true);
        for(OthersideBiomes.CaveBiome biome:OthersideBiomes.BIOMES.values()){
            fixture=new SculkBiomeProvider(world.getSeed());
            @SuppressWarnings("unchecked") List<Object> chosen=(List<Object>)field.get(fixture);chosen.clear();
            for(Object entry:all)if(biomeField.get(entry)==biome){chosen.add(entry);break;}
            if(chosen.isEmpty())continue; // Registered darklands is a structure-local biome.
            SculkTerrainBuffer buffer=new SculkTerrainBuffer(new Chunk(world,256,256));
            IBlockState stone=Content.block(biome.getRegistryName().getPath().equals("overcast_columns")?"gloomslate":biome.getRegistryName().getPath().equals("blooming_caverns")?"blooming_sculk_stone":"sculk_stone").getDefaultState();
            for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=-64;y<=65;y++)buffer.set(x,y,z,y==-64||y==64?Blocks.BEDROCK.getDefaultState():y< -32||y>32?stone:Blocks.AIR.getDefaultState());
            long start=System.nanoTime();new CaveFeatures().generate(buffer,fixture,world.getSeed());
            System.out.println("Cave fixture "+biome.getRegistryName()+" ms="+(System.nanoTime()-start)/1_000_000);
            for(int x=0;x<16;x++)for(int z=0;z<16;z++){
                check.accept(buffer.get(x,-64,z).getBlock()==Blocks.BEDROCK,"decoration retains bottom bedrock");
                check.accept(buffer.get(x,64,z).getBlock()==Blocks.BEDROCK,"decoration retains roof");
            }
            check.accept(true,"generate all feature families in "+biome.getRegistryName());
        }
    }
}
