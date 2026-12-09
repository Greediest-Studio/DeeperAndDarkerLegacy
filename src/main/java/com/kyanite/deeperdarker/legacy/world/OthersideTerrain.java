package com.kyanite.deeperdarker.legacy.world;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import sculk.core.api.WorldgenContribution;
import sculk.core.world.*;
import com.kyanite.deeperdarker.legacy.content.Content;

/** D&D owns its cave palette, never the shared dimension or surface layer. */
public final class OthersideTerrain implements WorldgenContribution {
    private final World world;
    private final SculkChunkGenerator generator;
    private final ThreadLocal<OthersideNoise> sourceNoise;
    private final OthersideSurface surface=new OthersideSurface();
    private final IBlockState stone=Content.block("sculk_stone").getDefaultState();
    private final IBlockState grime=Content.block("sculk_grime").getDefaultState();
    private final IBlockState substrate=CoreWorldData.state("minecraft:deepslate");
    private final ThreadLocal<CaveFeatures> features=ThreadLocal.withInitial(CaveFeatures::new);
    private final ThreadLocal<OthersideCarvers> carvers;
    private final OthersideStructures structures;
    private final ThreadLocal<java.util.Map<Long,CaveBase>> featureBases=ThreadLocal.withInitial(()->new java.util.LinkedHashMap<Long,CaveBase>(64,.75F,true){
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<Long,CaveBase> e){return size()>64;}
    });
    public OthersideTerrain(World world,SculkChunkGenerator generator){this.world=world;this.generator=generator;sourceNoise=ThreadLocal.withInitial(()->new OthersideNoise(world.getSeed()));carvers=ThreadLocal.withInitial(()->new OthersideCarvers(world.getSeed(),(SculkBiomeProvider)world.getBiomeProvider()));structures=new OthersideStructures((net.minecraft.world.WorldServer)world,this::planningState);}
    private IBlockState planningState(net.minecraft.util.math.BlockPos physical){return featureBase(physical.getX()>>4,physical.getZ()>>4).get(physical.getX()&15,SculkHeight.toSourceY(physical.getY()),physical.getZ()&15);}
    @Override public void prepare(int x,int z){structures.prepare(x,z);}
    @Override public double nativeUndergroundDensity(int x,int y,int z){
        if(y< -64||y>=64||((SculkBiomeProvider)world.getBiomeProvider()).undergroundCoverage(x,y,z,"deeperdarker")!=1)return Double.NaN;
        return sourceNoise.get().chunk(x>>4,z>>4).density(x&15,y,z&15);
    }
    @Override public double undergroundDensity(int x,int y,int z,double incoming){
        if(y< -64||y>=64)return incoming;
        double weight=((SculkBiomeProvider)world.getBiomeProvider()).undergroundCoverage(x,y,z,"deeperdarker");
        if(weight==0)return incoming;
        double nativeDensity=sourceNoise.get().chunk(x>>4,z>>4).density(x&15,y,z&15);
        return incoming+(nativeDensity-incoming)*weight;
    }
    @Override public net.minecraft.util.math.BlockPos nearest(World w,String name,net.minecraft.util.math.BlockPos pos,boolean unexplored){return structures.nearest(name,pos,unexplored);}
    @Override public boolean inside(World w,String name,net.minecraft.util.math.BlockPos pos){return structures.inside(name,pos);}
    @Override public void underground(SculkTerrainBuffer terrain,SculkModernNoise noise){
        SculkBiomeProvider provider=(SculkBiomeProvider)world.getBiomeProvider();
        paint(terrain,provider);
        structures.place(terrain);
    }
    @Override public void decorate(int x,int z,java.util.Random ignored){
        features.get().generate(world,x,z,(SculkBiomeProvider)world.getBiomeProvider(),structures);
    }
    /** Native DAD density in its regions; only region edges blend with other addons. */
    void paint(SculkTerrainBuffer terrain,SculkBiomeProvider provider){
        paint(terrain,provider,true,true);
    }
    void paintSurfaceOnly(SculkTerrainBuffer terrain,SculkBiomeProvider provider){paint(terrain,provider,false,false);}
    private CaveBase featureBase(int x,int z){
        return featureBases.get().computeIfAbsent(net.minecraft.util.math.ChunkPos.asLong(x,z),key->{
            return new CaveBase(x,z){
                final IBlockState[][] columns=new IBlockState[256][];
                @Override IBlockState get(int dx,int y,int dz){
                    if(y< -64||y>64)return Blocks.AIR.getDefaultState();
                    int index=dx*16+dz;
                    if(columns[index]==null){columns[index]=paintColumn(x*16+dx,z*16+dz,(SculkBiomeProvider)world.getBiomeProvider(),false,true);carvers.get().column(x*16+dx,z*16+dz,columns[index]);}
                    return columns[index][y+64];
                }
            };
        });
    }
    private void paint(SculkTerrainBuffer terrain,SculkBiomeProvider provider,boolean structureTerrain,boolean carve){
        for(int x=0;x<16;x++)for(int z=0;z<16;z++){
            IBlockState[] column=paintColumn(terrain.chunkX*16+x,terrain.chunkZ*16+z,provider,structureTerrain,false);
            if (column[0].getBlock() == Blocks.AIR && terrain.get(x, SculkHeight.SOURCE_MIN_Y, z).getBlock() == Blocks.BEDROCK)
                terrain.set(x, SculkHeight.SOURCE_MIN_Y, z, column[0]);
            if(carve)carvers.get().column(terrain.chunkX*16+x,terrain.chunkZ*16+z,column);
            for(int y=-63;y<=64;y++)if(column[y+64]!=null)terrain.set(x,y,z,column[y+64]);
        }
    }
    private IBlockState[] paintColumn(int gx,int gz,SculkBiomeProvider provider,boolean structureTerrain,boolean natural){
        OthersideNoise noiseGraph=sourceNoise.get();
        IBlockState air=Blocks.AIR.getDefaultState();
        IBlockState[] result=new IBlockState[129];
        result[0] = provider.undergroundMaterialBiome(gx, SculkHeight.SOURCE_MIN_Y, gz) == OthersideBiomes.BIOMES.get("darklands")
                ? air : Blocks.BEDROCK.getDefaultState();
        OthersideSurface.Context context=new OthersideSurface.Context();context.noise=noiseGraph;
        boolean mixed=!sculk.core.api.SculkWorldgenRegistry.undergroundOnly();
        context.x=gx;context.z=gz;context.surfaceDepth=noiseGraph.surfaceDepth(gx,gz);context.depth=0;
        net.minecraft.world.biome.Biome lastBiome=null;
        for(int y=64;y>-64;y--){
            double raw=generator.undergroundDensity(gx,y,gz);
            double density=raw+(structureTerrain?structures.density(gx,SculkHeight.toWorldY(y),gz):0);
            // SurfaceSystem counts the original solid run, independently of
            // biome ownership and whether a surface rule may write at this Y.
            // A height cap or addon boundary must not create another floor.
            if(density>0)context.depth++;else context.depth=0;
            net.minecraft.world.biome.Biome biome=mixed&&!SculkHeight.caveSurfaceAllowed(y)?null:provider.undergroundMaterialBiome(gx,y,gz);
            if(!(biome instanceof OthersideBiomes.CaveBiome)){
                if(natural)result[y+64]=raw>0?substrate:air;
                continue;
            }
            IBlockState state=density>0?stone:y+64<17?grime:air;
            if(state==stone){
                if(lastBiome!=biome){context.biome=biome.getRegistryName().toString();lastBiome=biome;}
                context.y=y;
                IBlockState coating=SculkHeight.caveSurfaceAllowed(y)?surface.apply(context):null;
                if(coating!=null)state=coating;
            }
            result[y+64]=state;
        }
        return result;
    }
}
