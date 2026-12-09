package com.kyanite.deeperdarker.legacy.test;

import com.google.gson.*;
import com.kyanite.deeperdarker.legacy.content.*;
import com.kyanite.deeperdarker.legacy.world.OthersideBiomes;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import sculk.core.SculkCore;
import sculk.core.api.SculkWorldgenRegistry;
import sculk.core.world.*;

@Mod(modid="dadl_port_smoke",version="test",dependencies="required-after:deeperdarker")
public final class PortSmoke {
    private int checks;
    private void check(boolean condition,String message){checks++;if(!condition)throw new AssertionError(message);}
    @Mod.EventHandler public void started(FMLServerStartedEvent event)throws Exception {
        MinecraftServer server=FMLCommonHandler.instance().getMinecraftServerInstance();JsonObject report=new JsonObject();
        try {
            check(Content.BLOCKS.size()==SourceData.CONTENT.getAsJsonArray("blocks").size(),"all source blocks registered");
            check(OthersideBiomes.BIOMES.size()==8,"eight source cave biomes");
            for(net.minecraft.block.Block b:Content.BLOCKS.values())for(int meta=0;meta<16;meta++) {
                IBlockState s=b.getStateFromMeta(meta);check(b.getStateFromMeta(b.getMetaFromState(s)).equals(s),"metadata roundtrip: "+b.getRegistryName());
            }
            DimensionManager.initDimension(SculkCore.DIMENSION_ID);WorldServer world=DimensionManager.getWorld(SculkCore.DIMENSION_ID);
            boolean combined=Loader.isModLoaded("sculks_of_arda");
            check(SculkWorldgenRegistry.undergroundOnly()!=combined,"detect cave-only / mixed addons");
            if(Boolean.getBoolean("dadl.test.benchmark")) {
                WorldgenBenchmark.run(world,report);
                report.addProperty("success",true);
                return;
            }
            Chunk chunk=world.getChunkProvider().provideChunk(0,0);
            if(!combined){
                check(SculkHeight.undergroundRoofY()==(SculkHeight.legacyMode()?128:65),"requested absolute roof height");
                check(world.getBiome(new BlockPos(8,SculkHeight.maxYExclusive()-1,8))==Biomes.VOID,"surface is vanilla Void biome");
                for(int x=0;x<16;x++)for(int z=0;z<16;z++){
                    check(chunk.getBlockState(new BlockPos(x,SculkHeight.undergroundRoofY(),z)).getBlock()==Blocks.BEDROCK,"continuous sealed roof");
                    for(int y=SculkHeight.undergroundRoofY()+1;y<SculkHeight.maxYExclusive();y++)check(chunk.getBlockState(new BlockPos(x,y,z)).getBlock()==Blocks.AIR,"empty upper world");
                }
            }
            BehaviorChecks.run(world,this::check);
            BlockInteractionChecks.run(world,this::check);
            StructureChecks.run(world,this::check);
            UndergroundPolicyChecks.run(world,this::check);
            CavePortalChecks.run(world,this::check);
            com.kyanite.deeperdarker.legacy.world.NoiseChecks.run(this::check);
            com.kyanite.deeperdarker.legacy.world.CoverageChecks.run(this::check);
            com.kyanite.deeperdarker.legacy.world.CavernChecks.run(this::check);
            com.kyanite.deeperdarker.legacy.world.CaveFeatureChecks.run(world,this::check);
            com.kyanite.deeperdarker.legacy.world.CaveBiomeChecks.run(world,this::check);
            com.kyanite.deeperdarker.legacy.world.DarklandsSurfaceChecks.run(world,this::check);
            com.kyanite.deeperdarker.legacy.world.FeatureParityChecks.run(world,this::check);
            report.addProperty("success",true);report.addProperty("legacyHeight",SculkHeight.legacyMode());report.addProperty("combinedASL",combined);
            report.addProperty("largeUndergroundCaverns",SculkCavernNoise.ENABLED);
        }catch(Throwable failure){failure.printStackTrace();report.addProperty("success",false);report.addProperty("error",failure.toString());}
        finally {
            report.addProperty("assertions",checks);Path output=Paths.get(System.getProperty("dadl.test.output"));Files.createDirectories(output.getParent());
            Files.write(output,new GsonBuilder().setPrettyPrinting().create().toJson(report).getBytes(StandardCharsets.UTF_8));server.initiateShutdown();
        }
    }
}
