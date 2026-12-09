package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.*;
import com.kyanite.deeperdarker.legacy.content.*;
import java.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import sculk.core.world.*;
import xy177.farmersfuturedelight.common.worldgen.FFDStructureBeard;

/** Deterministic random-spread starts; plans are bounded, chunks contain the final result. */
public final class OthersideStructures {
    private final WorldServer world;
    private final List<Definition> definitions=new ArrayList<>();
    private final List<List<Definition>> groups=new ArrayList<>();
    private final java.util.function.Function<BlockPos,net.minecraft.block.state.IBlockState> naturalTerrain;
    private final Map<String,Optional<BufferedStructure>> cache=new LinkedHashMap<String,Optional<BufferedStructure>>(32,.75F,true){
        @Override protected boolean removeEldestEntry(Map.Entry<String,Optional<BufferedStructure>> entry){return size()>64;}
    };
    private final ThreadLocal<List<BufferedStructure>> current=ThreadLocal.withInitial(ArrayList::new);
    private final ThreadLocal<FFDStructureBeard> beard=ThreadLocal.withInitial(()->FFDStructureBeard.EMPTY);
    public OthersideStructures(WorldServer world,java.util.function.Function<BlockPos,net.minecraft.block.state.IBlockState> naturalTerrain){
        this.world=world;this.naturalTerrain=naturalTerrain;
        for(Map.Entry<String,JsonElement> entry:SourceData.DATA.entrySet())if(entry.getKey().startsWith("deeperdarker/worldgen/structure_set/")){
            JsonObject set=entry.getValue().getAsJsonObject();
            List<Definition> group=new ArrayList<>();
            groups.add(group);
            for(JsonElement member:set.getAsJsonArray("structures")){
                String id=member.getAsJsonObject().get("structure").getAsString();
                JsonObject source=SourceData.DATA.getAsJsonObject("deeperdarker/worldgen/structure/"+Content.id(id).getPath()+".json");
                Definition definition=new Definition(id,source,set.getAsJsonObject("placement"),member.getAsJsonObject().get("weight").getAsInt(),group);
                definitions.add(definition);
                group.add(definition);
            }
        }
    }
    public void prepare(int cx,int cz){
        List<BufferedStructure> active=new ArrayList<>();
        if(world.getWorldInfo().isMapFeaturesEnabled())for(List<Definition> group:groups){
            Definition definition=group.get(0);
            for(int rx=Math.floorDiv(cx-12,definition.spacing);rx<=Math.floorDiv(cx+12,definition.spacing);rx++)
                for(int rz=Math.floorDiv(cz-12,definition.spacing);rz<=Math.floorDiv(cz+12,definition.spacing);rz++){
                    BlockPos start=definition.start(rx,rz,world.getSeed());
                    if(Math.abs((start.getX()>>4)-cx)>12||Math.abs((start.getZ()>>4)-cz)>12)continue;
                    BufferedStructure structure=select(group,start.getX()>>4,start.getZ()>>4,null);
                    if(structure!=null&&structure.bounds.intersectsWith((cx<<4)-12,(cz<<4)-12,(cx<<4)+27,(cz<<4)+27))active.add(structure);
                }
        }
        current.set(active);beard.set(BufferedStructure.beard(active,cx,cz));
    }
    private BufferedStructure select(List<Definition> group,int chunkX,int chunkZ,Definition requested){
        if(!world.getWorldInfo().isMapFeaturesEnabled())return null;
        if(group.size()==1){
            Definition definition=group.get(0);
            BlockPos start=definition.at(chunkX,chunkZ,world.getSeed());
            return definition.biome(world,start)?plan(definition,start):null;
        }
        Random random=largeFeature(world.getSeed(),chunkX,chunkZ);
        List<Definition> remaining=new ArrayList<>(group);
        int total=remaining.stream().mapToInt(definition->definition.weight).sum();
        while(!remaining.isEmpty()){
            int draw=random.nextInt(total),index=0;
            while(draw>=remaining.get(index).weight)draw-=remaining.get(index++).weight;
            Definition definition=remaining.remove(index);
            BlockPos start=definition.at(chunkX,chunkZ,world.getSeed());
            BufferedStructure structure=definition.biome(world,start)?plan(definition,start):null;
            if(structure!=null)return requested==null||requested==definition?structure:null;
            total-=definition.weight;
        }
        return null;
    }
    private synchronized BufferedStructure plan(Definition definition,BlockPos start){
        String key=definition.id+"/"+start.toLong();Optional<BufferedStructure> cached=cache.get(key);if(cached!=null)return cached.orElse(null);
        long seed=world.getSeed();
        BufferedStructure original=create(definition,start,seed),selected=null;
        for(int distance=0;distance<=64&&selected==null;distance++)for(int sign:distance==0?new int[]{1}:new int[]{-1,1}){
            int shift=distance*sign;BlockPos adjusted=start.add(0,shift,0);
            if(!definition.biome(world,adjusted)||!original.supported(naturalTerrain,shift,12))continue;
            selected=shift==0?original:create(definition,adjusted,seed);break;
        }
        cache.put(key,Optional.ofNullable(selected));return selected;
    }
    private BufferedStructure create(Definition definition,BlockPos start,long seed){
        Random random=largeFeature(seed,start.getX()>>4,start.getZ()>>4);
        definition.height(random); // JigsawStructure samples start_height before planning.
        BufferedStructure result=definition.source.has("maze_settings")?new MazeStructure(definition.source.getAsJsonObject("maze_settings"),start,random):BufferedStructure.plan(world,definition.source,start,random);
        if(result instanceof MazeStructure)((MazeStructure)result).structureIndex=definition.id.endsWith("gloomaze")?1:0;
        return result;
    }
    private static Random largeFeature(long seed,int x,int z){Random r=new Random(seed);long a=r.nextLong(),b=r.nextLong();r.setSeed(x*a^z*b^seed);return r;}
    public double density(int x,int physicalY,int z){return beard.get().sample(x,physicalY,z);}
    public void place(SculkTerrainBuffer buffer){for(BufferedStructure structure:current.get()){structure.foundations(buffer);structure.place(world,buffer);}}
    public BlockPos nearest(String name,BlockPos position,boolean unexplored){
        Definition selected=null;for(Definition definition:definitions)if(name.equals(definition.id)||name.equals(Content.id(definition.id).getPath()))selected=definition;
        if(selected==null)return null;
        int regionX=Math.floorDiv(position.getX()>>4,selected.spacing),regionZ=Math.floorDiv(position.getZ()>>4,selected.spacing);
        BlockPos nearest=null;double best=Double.POSITIVE_INFINITY;
        for(int radius=0;radius<=32;radius++){
            for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++){
                if(Math.abs(dx)!=radius&&Math.abs(dz)!=radius)continue;
                BlockPos start=selected.start(regionX+dx,regionZ+dz,world.getSeed());
                if(unexplored&&world.getChunkProvider().isChunkGeneratedAt(start.getX()>>4,start.getZ()>>4))continue;
                BufferedStructure structure=select(selected.group,start.getX()>>4,start.getZ()>>4,selected);if(structure==null)continue;
                double distance=position.distanceSq(structure.start);if(distance<best){nearest=structure.start;best=distance;}
            }
            if(nearest!=null&&radius>1&&best<Math.pow((radius-1)*selected.spacing*16,2))break;
        }
        return nearest;
    }
    public boolean inside(String name,BlockPos pos){
        for(Definition d:definitions)if(name.equals(d.id)||name.equals(Content.id(d.id).getPath())){
            for(int rx=Math.floorDiv((pos.getX()>>4)-12,d.spacing);rx<=Math.floorDiv((pos.getX()>>4)+12,d.spacing);rx++)
                for(int rz=Math.floorDiv((pos.getZ()>>4)-12,d.spacing);rz<=Math.floorDiv((pos.getZ()>>4)+12,d.spacing);rz++){
                    BlockPos start=d.start(rx,rz,world.getSeed());
                    BufferedStructure structure=select(d.group,start.getX()>>4,start.getZ()>>4,d);
                    if(structure!=null&&structure.bounds.isVecInside(pos))return true;
                }
        }
        return false;
    }
    public boolean excludesPool(net.minecraft.world.gen.structure.StructureBoundingBox area){
        JsonObject tag=SourceData.DATA.getAsJsonObject("deeperdarker/tags/worldgen/structure/no_blooming_pool_generation.json");
        if(tag==null)throw new IllegalStateException("Missing DAD pool exclusion tag");
        Set<String> excluded=new HashSet<>();for(JsonElement e:tag.getAsJsonArray("values"))excluded.add(e.getAsString());
        for(Definition d:definitions)if(excluded.contains(d.id)){
            for(int rx=Math.floorDiv((area.minX>>4)-12,d.spacing);rx<=Math.floorDiv((area.maxX>>4)+12,d.spacing);rx++)
                for(int rz=Math.floorDiv((area.minZ>>4)-12,d.spacing);rz<=Math.floorDiv((area.maxZ>>4)+12,d.spacing);rz++){
                    BlockPos start=d.start(rx,rz,world.getSeed());
                    BufferedStructure structure=select(d.group,start.getX()>>4,start.getZ()>>4,d);
                    if(structure!=null&&structure.bounds.intersectsWith(area))return true;
                }
        }
        return false;
    }
    private static final class Definition{
        final String id;final JsonObject source;final int spacing,separation,salt,weight;final Set<String> biomes=new HashSet<>();
        final List<Definition> group;
        Definition(String id,JsonObject source,JsonObject placement,int weight,List<Definition> group){
            this.id=id;this.source=source;spacing=placement.get("spacing").getAsInt();separation=placement.get("separation").getAsInt();salt=placement.get("salt").getAsInt();
            this.weight=weight;this.group=group;
            String tag=source.get("biomes").getAsString();
            if(tag.startsWith("#"))for(JsonElement value:SourceData.DATA.getAsJsonObject("deeperdarker/tags/worldgen/biome/"+Content.id(tag.substring(1)).getPath()+".json").getAsJsonArray("values"))biomes.add(value.getAsString());else biomes.add(tag);
        }
        BlockPos start(int regionX,int regionZ,long seed){
            Random random=new Random(regionX*341873128712L+regionZ*132897987541L+seed+salt);
            int cx=regionX*spacing+random.nextInt(spacing-separation),cz=regionZ*spacing+random.nextInt(spacing-separation);
            return at(cx,cz,seed);
        }
        BlockPos at(int cx,int cz,long seed){
            int y=height(largeFeature(seed,cx,cz));
            return new BlockPos(cx<<4,SculkHeight.toWorldY(y-64),cz<<4);
        }
        int height(Random random){
            JsonObject height=source.getAsJsonObject("start_height");int y;
            if(height==null)return 60;
            if(height.has("min_inclusive")){int min=anchor(height.getAsJsonObject("min_inclusive")),max=anchor(height.getAsJsonObject("max_inclusive"));y=min+random.nextInt(max-min+1);}else y=anchor(height);
            return y;
        }
        private static int anchor(JsonObject d){return d.has("above_bottom")?d.get("above_bottom").getAsInt():d.has("below_top")?127-d.get("below_top").getAsInt():d.get("absolute").getAsInt();}
        boolean biome(WorldServer world,BlockPos pos){return biomes.contains(String.valueOf(((SculkBiomeProvider)world.getBiomeProvider()).undergroundBiome(pos.getX(),SculkHeight.toSourceY(pos.getY()),pos.getZ()).getRegistryName()));}
    }
}
