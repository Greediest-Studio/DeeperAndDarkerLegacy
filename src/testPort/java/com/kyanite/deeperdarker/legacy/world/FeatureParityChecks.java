package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.*;
import com.kyanite.deeperdarker.legacy.content.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import sculk.core.world.*;

/** Focused behavioural checks: source features must retain their actual geometry. */
public final class FeatureParityChecks {
    public static void run(WorldServer world,BiConsumer<Boolean,String> check)throws Exception{
        CaveFeatures f=new CaveFeatures();SculkBiomeProvider biomes=only(world,"blooming_caverns");
        for(int seed=0;seed<12;seed++){
            CaveFeatures.Context ore=context(biomes,(x,y,z)->Content.block("sculk_stone").getDefaultState());
            JsonObject config=feature("ore_sculk_coal");CaveOre.place(f,ore,config,15,-20,15,new FeatureRandom(seed));
            check.accept(!ore.writes.isEmpty(),"source ellipsoid ore is populated");
            check.accept(ore.writes.keySet().stream().anyMatch(p->p.getX()>15||p.getZ()>15),"ore spans source chunk edges");
            for(BlockPos p:ore.writes.keySet())check.accept(Math.abs(p.getX()-15)<13&&Math.abs(p.getZ()-15)<13,"source ore extent remains bounded");
        }
        CaveFeatures.Context pool=context(biomes,(x,y,z)->y<=0?Content.block("sculk_stone").getDefaultState():Blocks.AIR.getDefaultState());
        CavePool.place(f,pool,15,1,15,new FeatureRandom(3));
        check.accept(pool.writes.values().stream().anyMatch(s->s.getBlock()==Blocks.WATER),"ellipsoid pool contains water");
        check.accept(pool.writes.keySet().stream().anyMatch(p->p.getX()>20&&p.getZ()>20),"pool retains 16-block footprint beyond origin chunk");
        check.accept(pool.writes.keySet().stream().anyMatch(p->p.getY()<0),"pool excavates beneath original surface");
        CaveFeatures.Context post = context(biomes, (x,y,z) -> y == 1 || y == 2
                ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
        post.markAboveForPostProcessing(0, 0, 0);
        post.markAboveForPostProcessing(1, -1, 0);
        check.accept(post.postProcessing.equals(new HashSet<>(Arrays.asList(new BlockPos(0, 1, 0), new BlockPos(0, 2, 0)))),
                "postprocessing marks up to two blocks and stops at the first air block");
        JsonObject vanilla=SourceData.read("vanilla-worldgen.json");
        for(String variant:new String[]{"coal","diamonds"}){
            JsonObject fossil=vanilla.getAsJsonObject("minecraft/worldgen/configured_feature/fossil_"+variant+".json").getAsJsonObject("config");
            CaveFeatures.Context bed=context(biomes,(x,y,z)->Content.block("sculk_stone").getDefaultState());
            CaveFossils.place(f,bed,fossil,15,-20,15,new FeatureRandom(17));
            check.accept(bed.writes.values().stream().anyMatch(s->s.getBlock()==Blocks.BONE_BLOCK),"fossil skeleton placed in rock: "+variant);
            net.minecraft.block.Block ore=variant.equals("coal")?Blocks.COAL_ORE:ModernRegistry.state("minecraft:deepslate_diamond_ore").getBlock();
            check.accept(bed.writes.values().stream().anyMatch(s->s.getBlock()==ore),"fossil uses source overlay processor: "+variant);
            check.accept(bed.writes.keySet().stream().anyMatch(p->p.getX()>15||p.getZ()>15),"fossil extends across a chunk edge: "+variant);
        }
        for(String name:new String[]{"tree_echo","tree_sculk_spruce"}){
            CaveFeatures.Context tree=context(biomes,(x,y,z)->y<0?Content.block("echo_soil").getDefaultState():Blocks.AIR.getDefaultState());
            CaveTrees.place(tree,feature(name),15,0,15,new FeatureRandom(25),f);
            long logs=tree.writes.values().stream().filter(s->s.getBlock() instanceof LegacyBlocks.Log).count(),leaves=tree.writes.values().stream().filter(s->s.getBlock() instanceof LegacyBlocks.Leaves).count();
            check.accept(logs>=5&&leaves>25,name+" contains a complete trunk and crown");
            check.accept(tree.writes.keySet().stream().anyMatch(p->p.getX()>15||p.getZ()>15),name+" crown crosses chunk boundary");
            check.accept(tree.writes.values().stream().anyMatch(s -> s.getBlock() instanceof LegacyBlocks.Leaves
                    && s.getValue(LegacyBlocks.Leaves.DISTANCE) > 1 && s.getValue(LegacyBlocks.Leaves.DISTANCE) < 7),
                    name+" stores propagated leaf support distance");
        }
        CaveFeatureOrder order=new CaveFeatureOrder();Map<String,Integer> positions=new HashMap<>();
        for(int i=0;i<order.ordered.size();i++)positions.put(order.ordered.get(i).id,i);
        for(OthersideBiomes.CaveBiome biome:OthersideBiomes.BIOMES.values()){
            int previous=-1;for(JsonElement step:biome.source.getAsJsonArray("features"))for(JsonElement e:step.getAsJsonArray()){
                int next=positions.get(e.getAsString());check.accept(next>previous,"feature order respects "+biome.getRegistryName());previous=next;
            }
        }
        OthersideCarvers carvers=new OthersideCarvers(world.getSeed(),only(world,"darklands"));int tissue=0,air=0;
        for(int cx=-2;cx<=2;cx++)for(int cz=-2;cz<=2;cz++){
            byte[] before=carvers.mask(cx,cz).clone();for(byte action:before){if(action==2)tissue++;else if(action==1)air++;}
            check.accept(Arrays.equals(before,carvers.mask(cx,cz)),"carving masks deterministic and cached");
            for(int x=0;x<16;x++)for(int z=0;z<16;z++)check.accept(before[x|(z<<4)]==0,"carvers preserve bottom boundary");
        }
        check.accept(tissue>0,"DAD noodle carver produces tissue masks");
        OthersideCarvers caves=new OthersideCarvers(world.getSeed(),only(world,"deeplands"));
        for(int cx=-2;cx<=2;cx++)for(int cz=-2;cz<=2;cz++)for(byte action:caves.mask(cx,cz))if(action==1)air++;
        check.accept(air>0,"DAD cave carvers excavate air");
        // Exercise the live adapter with a fully loaded support area. Any
        // accidental world-generation recursion changes the loaded chunk count.
        int cx=800,cz=800;
        for(int dx=-1;dx<=2;dx++)for(int dz=-1;dz<=2;dz++)world.getChunkProvider().provideChunk(cx+dx,cz+dz);
        int loaded=world.getChunkProvider().getLoadedChunkCount();
        checkLeafUpdates(world, new BlockPos(cx * 16 + 8, SculkHeight.toWorldY(-16), cz * 16 + 8), check);
        Method ready=SculkPopulation.class.getDeclaredMethod("ready",WorldServer.class,int.class,int.class);ready.setAccessible(true);
        Field current=SculkPopulation.class.getDeclaredField("ACTIVE");current.setAccessible(true);
        @SuppressWarnings("unchecked") ThreadLocal<Object> active=(ThreadLocal<Object>)current.get(null);Object previous=active.get();active.set(ready.invoke(null,world,cx,cz));
        try{for(String name:OthersideBiomes.BIOMES.keySet()){
            long start=System.nanoTime();f.generate(world,cx,cz,only(world,name),null);
            check.accept(world.getChunkProvider().getLoadedChunkCount()==loaded,"live "+name+" does not generate neighbours");
            System.out.println("LIVE_FEATURE_PARITY "+name+" ms="+(System.nanoTime()-start)/1e6);
        }}finally{if(previous==null)active.remove();else active.set(previous);}
    }
    private static void checkLeafUpdates(WorldServer world, BlockPos log, BiConsumer<Boolean,String> check) {
        LegacyBlocks.Leaves leaves = (LegacyBlocks.Leaves) Content.block("echo_leaves");
        IBlockState natural = leaves.getDefaultState();
        for (int distance = 1; distance <= 7; distance++) for (boolean persistent : new boolean[]{false, true}) {
            IBlockState state = natural.withProperty(LegacyBlocks.Leaves.DISTANCE, distance)
                    .withProperty(LegacyBlocks.Leaves.PERSISTENT, persistent);
            check.accept(leaves.getStateFromMeta(leaves.getMetaFromState(state)) == state, "leaf metadata round trip");
        }
        check.accept(leaves.getStateFromMeta(0) == natural && leaves.getStateFromMeta(8) == natural,
                "old natural leaves decode for support recheck");
        check.accept(leaves.getStateFromMeta(4).getValue(LegacyBlocks.Leaves.PERSISTENT)
                && leaves.getStateFromMeta(12).getValue(LegacyBlocks.Leaves.PERSISTENT), "old player leaves remain persistent");

        BlockPos near = log.east(), far = near.east();
        world.setBlockState(log, Content.block("echo_log").getDefaultState(), 18);
        world.setBlockState(near, natural, 18);
        world.setBlockState(far, natural.withProperty(LegacyBlocks.Leaves.PERSISTENT, true), 18);
        leaves.updateTick(world, far, world.getBlockState(far), world.rand);
        leaves.randomTick(world, near, world.getBlockState(near), world.rand);
        check.accept(world.getBlockState(far).getValue(LegacyBlocks.Leaves.DISTANCE) == 2
                && world.getBlockState(near).getValue(LegacyBlocks.Leaves.DISTANCE) == 1, "leaf support recovers in any tick order");
        world.setBlockToAir(log);
        leaves.updateTick(world, near, world.getBlockState(near), world.rand);
        leaves.updateTick(world, far, world.getBlockState(far), world.rand);
        leaves.randomTick(world, near, world.getBlockState(near), world.rand);
        leaves.randomTick(world, far, world.getBlockState(far), world.rand);
        check.accept(world.isAirBlock(near) && world.getBlockState(far).getBlock() == leaves
                && world.getBlockState(far).getValue(LegacyBlocks.Leaves.DISTANCE) == 7,
                "after log removal natural leaves decay and persistent leaves survive");
        world.setBlockToAir(far);
    }
    private interface Sample{IBlockState get(int x,int y,int z);}
    private static CaveFeatures.Context context(SculkBiomeProvider biomes,Sample sample){
        java.util.function.BiFunction<Integer,Integer,CaveBase> base=(cx,cz)->new CaveBase(cx,cz){@Override IBlockState get(int x,int y,int z){return sample.get(cx*16+x,y,cz*16+z);}};
        return new CaveFeatures.Context(base.apply(0,0),biomes,base);
    }
    private static JsonObject feature(String name){return SourceData.DATA.getAsJsonObject("deeperdarker/worldgen/configured_feature/"+name+".json").getAsJsonObject("config");}
    private static SculkBiomeProvider only(WorldServer world,String name)throws Exception{
        SculkBiomeProvider result=new SculkBiomeProvider(world.getSeed());Field field=SculkBiomeProvider.class.getDeclaredField("underground");field.setAccessible(true);
        List<?> entries=(List<?>)field.get(result);Field biome=entries.get(0).getClass().getDeclaredField("biome");biome.setAccessible(true);
        entries.removeIf(entry->{try{return biome.get(entry)!=OthersideBiomes.BIOMES.get(name);}catch(IllegalAccessException e){throw new RuntimeException(e);}});
        return result;
    }
}
