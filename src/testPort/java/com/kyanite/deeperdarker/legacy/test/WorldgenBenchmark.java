package com.kyanite.deeperdarker.legacy.test;

import com.google.gson.*;
import java.security.MessageDigest;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import sculk.core.world.*;

/** Real mixed-addon generation, including neighbouring cave plans and structures. */
final class WorldgenBenchmark {
    static void run(WorldServer world,JsonObject report)throws Exception {
        SculkChunkGenerator generator=(SculkChunkGenerator)world.getChunkProvider().chunkGenerator;
        report.addProperty("seed",world.getSeed());
        report.addProperty("coreCode",SculkChunkGenerator.class.getProtectionDomain().getCodeSource().getLocation().toString());
        report.addProperty("dadCode",com.kyanite.deeperdarker.legacy.world.OthersideTerrain.class.getProtectionDomain().getCodeSource().getLocation().toString());
        JsonArray chunks=new JsonArray();report.add("chunks",chunks);
        java.util.Map<IBlockState,byte[]> stateKeys=new java.util.IdentityHashMap<>();
        // A wide frontier reproduces the cache pressure while exploring a world.
        int baseX=option("x",180),baseZ=option("z",-80),count=option("count",20),width=option("width",4);
        long total=0;
        int rows=(count+width-1)/width;
        for(int x=baseX-1;x<=baseX+width+1;x++)for(int z=baseZ-1;z<=baseZ+rows+1;z++){
            long start=System.nanoTime();world.getChunkProvider().provideChunk(x,z);total+=System.nanoTime()-start;
        }
        java.lang.reflect.Method ready=SculkPopulation.class.getDeclaredMethod("ready",WorldServer.class,int.class,int.class);ready.setAccessible(true);
        java.lang.reflect.Field current=SculkPopulation.class.getDeclaredField("ACTIVE");current.setAccessible(true);
        @SuppressWarnings("unchecked") ThreadLocal<Object> active=(ThreadLocal<Object>)current.get(null);
        int loaded=world.getChunkProvider().getLoadedChunkCount();long decorationTotal=0;
        for(int i=0;i<count;i++){
            int x=baseX+(i%width),z=baseZ+(i/width);
            Object access=ready.invoke(null,world,x,z);
            if(access==null)throw new IllegalStateException("Benchmark population support is missing");
            boolean falling=net.minecraft.block.BlockFalling.fallInstantly;
            net.minecraft.block.BlockFalling.fallInstantly=true;active.set(access);
            long start=System.nanoTime();
            try{generator.decorate(x,z,new java.util.Random(world.getSeed()^net.minecraft.util.math.ChunkPos.asLong(x,z)));}
            finally{active.remove();net.minecraft.block.BlockFalling.fallInstantly=falling;}
            long elapsed=System.nanoTime()-start;decorationTotal+=elapsed;
            if(world.getChunkProvider().getLoadedChunkCount()!=loaded)throw new IllegalStateException("Decoration generated additional chunks at "+x+","+z);
            Chunk chunk=world.getChunkProvider().getLoadedChunk(x,z);
            MessageDigest hash=MessageDigest.getInstance("SHA-256");
            BlockPos.MutableBlockPos pos=new BlockPos.MutableBlockPos();
            for(int dx=0;dx<16;dx++)for(int dz=0;dz<16;dz++)for(int y=SculkHeight.minY();y<SculkHeight.maxYExclusive();y++){
                IBlockState state=chunk.getBlockState(pos.setPos(x*16+dx,y,z*16+dz));
                // Registry numeric IDs may shift when loading a release JAR
                // instead of development classes. Compare stable state names.
                byte[] key=stateKeys.get(state);
                if(key==null){key=MessageDigest.getInstance("SHA-256").digest(state.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));stateKeys.put(state,key);}
                hash.update(key);
            }
            StringBuilder digest=new StringBuilder();for(byte b:hash.digest())digest.append(String.format("%02x",b&255));
            JsonObject item=new JsonObject();item.addProperty("x",x);item.addProperty("z",z);item.addProperty("ms",elapsed/1e6);item.addProperty("sha256",digest.toString());chunks.add(item);
            System.out.println("WORLDGEN_BENCH "+item);
        }
        report.addProperty("generationMs",total/1e6);
        report.addProperty("generationChunks",(width+3)*(rows+3));
        report.addProperty("decorationMs",decorationTotal/1e6);
    }
    private static int option(String key,int fallback){String v=System.getProperty("dadl.benchmark."+key,"");return v.isEmpty()?fallback:Integer.parseInt(v);}
}
