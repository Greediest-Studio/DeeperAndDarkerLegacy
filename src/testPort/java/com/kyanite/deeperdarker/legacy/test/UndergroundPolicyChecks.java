package com.kyanite.deeperdarker.legacy.test;

import java.util.Random;
import java.util.function.BiConsumer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldType;
import net.minecraft.world.gen.feature.WorldGenDungeons;
import net.minecraft.world.gen.feature.WorldGenFossils;
import sculk.core.world.SculkCavernNoise;
import sculk.core.world.SculkUndergroundPolicy;
import xy177.farmersfuturedelight.common.worldgen.WorldGenLegacyAmethystGeodes;

final class UndergroundPolicyChecks {
    static void run(WorldServer world,BiConsumer<Boolean,String> check)throws Exception {
        check.accept(!SculkUndergroundPolicy.suppressNativeStructures(world.getMinecraftServer().getWorld(0)),"overworld structure generation unaffected");
        check.accept(SculkUndergroundPolicy.suppressNativeStructures(world),"native structure ban independent of cavern configuration");
        if(net.minecraftforge.fml.common.Loader.isModLoaded("sculks_of_arda")){
            net.minecraft.world.gen.IChunkGenerator generator=world.getChunkProvider().chunkGenerator;
            check.accept(generator.getNearestStructurePos(world,"Mineshaft",BlockPos.ORIGIN,false)==null,"ASL does not locate disabled vanilla mineshafts");
            check.accept(!generator.isInsideStructure(world,"minecraft:mineshaft",BlockPos.ORIGIN),"disabled vanilla mineshaft is not exposed");
        }
        int loaded=world.getChunkProvider().getLoadedChunkCount();
        Random forbidden=new Random(){@Override protected int next(int bits){throw new AssertionError("Suppressed feature consumed random");}};
        BlockPos remote=new BlockPos(160000,20,160000);
        for(net.minecraft.world.gen.structure.MapGenStructure structure:new net.minecraft.world.gen.structure.MapGenStructure[]{
                new net.minecraft.world.gen.structure.MapGenMineshaft(),new net.minecraft.world.gen.structure.MapGenStronghold(),
                new net.minecraft.world.gen.structure.MapGenVillage(),new net.minecraft.world.gen.structure.MapGenScatteredFeature(),
                new net.minecraft.world.gen.structure.StructureOceanMonument(),new net.minecraft.world.gen.structure.MapGenNetherBridge(),
                new net.minecraft.world.gen.structure.MapGenEndCity(null)}){
            structure.generate(world,10000,10000,null);
            check.accept(!structure.generateStructure(world,forbidden,new net.minecraft.util.math.ChunkPos(10000,10000)),"native structure preparation and placement blocked: "+structure.getClass().getSimpleName());
        }
        check.accept(!new WorldGenDungeons().generate(world,forbidden,remote),"vanilla dungeon entry is suppressed");
        check.accept(!new WorldGenFossils().generate(world,forbidden,remote),"vanilla fossil entry is suppressed");
        WorldGenLegacyAmethystGeodes geodes=new WorldGenLegacyAmethystGeodes();
        WorldType previous=world.getWorldInfo().getTerrainType();
        try{world.getWorldInfo().setTerrainType(WorldType.DEFAULT);geodes.generate(world,10000,10000);}
        finally{world.getWorldInfo().setTerrainType(previous);}
        java.lang.reflect.Field field=WorldGenLegacyAmethystGeodes.class.getDeclaredField("geodes");field.setAccessible(true);
        check.accept(field.get(geodes)==null,"FFD geode entry returns before planning or block reads");
        check.accept(world.getChunkProvider().getLoadedChunkCount()==loaded,"suppressed native structures generate no chunks");
    }
}
