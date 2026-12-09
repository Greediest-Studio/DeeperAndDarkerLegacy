package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.*;
import com.kyanite.deeperdarker.legacy.content.*;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.*;
import net.minecraft.world.biome.Biome;
import sculk.core.world.*;

/** 1.20.1 CaveWorldCarver and DDNoodleCarver, in translated Otherside coordinates.
 * Plans preserve source-chunk order and the first-writer carving mask. They do
 * not query/generate world chunks and are shared by structure/feature planning. */
final class OthersideCarvers {
    private final long seed;
    private final SculkBiomeProvider biomes;
    private final Set<Block> replaceable=new HashSet<>();
    private final Map<String,Config> configs=new HashMap<>();
    private final Map<Long,List<Shape>> sources=new LinkedHashMap<Long,List<Shape>>(512,.75F,true){
        @Override protected boolean removeEldestEntry(Map.Entry<Long,List<Shape>> e){return size()>512;}
    };
    private final Map<Long,byte[]> masks=new LinkedHashMap<Long,byte[]>(64,.75F,true){
        @Override protected boolean removeEldestEntry(Map.Entry<Long,byte[]> e){return size()>64;}
    };
    OthersideCarvers(long seed,SculkBiomeProvider biomes){
        this.seed=seed;this.biomes=biomes;
        for(JsonElement e:SourceData.DATA.getAsJsonObject("deeperdarker/tags/blocks/otherside_carver_replaceables.json").getAsJsonArray("values"))
            replaceable.add(ModernRegistry.state(e.getAsString()).getBlock());
        for(Map.Entry<String,JsonElement> e:SourceData.DATA.entrySet())if(e.getKey().startsWith("deeperdarker/worldgen/configured_carver/")){
            String name=e.getKey().substring("deeperdarker/worldgen/configured_carver/".length()).replace(".json","");
            configs.put("deeperdarker:"+name,new Config(e.getValue().getAsJsonObject()));
        }
    }
    void column(int x,int z,IBlockState[] states){
        byte[] mask=mask(x>>4,z>>4);
        for(int y=-63;y<64;y++){
            if(!SculkHeight.caveSurfaceAllowed(y)||!(biomes.undergroundMaterialBiome(x,y,z) instanceof OthersideBiomes.CaveBiome))continue;
            int action=mask[index(x&15,y,z&15)];IBlockState old=states[y+64];
            if(action==0||old==null)continue;
            if(!replaceable.contains(old.getBlock())&&!(action==2&&old.getBlock()==Blocks.AIR))continue;
            states[y+64]=action==2?Content.block("sculk_tissue").getDefaultState():action==3?Blocks.LAVA.getDefaultState()
                    :y< -47?Content.block("sculk_grime").getDefaultState():Blocks.AIR.getDefaultState();
        }
    }
    byte[] mask(int cx,int cz){
        long key=ChunkPos.asLong(cx,cz);byte[] result=masks.get(key);if(result!=null)return result;
        result=new byte[16*16*128];
        for(int sx=cx-8;sx<=cx+8;sx++)for(int sz=cz-8;sz<=cz+8;sz++){
            Set<Tunnel> stopped=Collections.newSetFromMap(new IdentityHashMap<>());
            for(Shape shape:source(sx,sz))shape.apply(result,cx,cz,stopped);
        }
        masks.put(key,result);return result;
    }
    private List<Shape> source(int cx,int cz){
        long key=ChunkPos.asLong(cx,cz);List<Shape> cached=sources.get(key);if(cached!=null)return cached;
        List<Shape> result=new ArrayList<>();Biome biome=biomes.undergroundBiome(cx*16,-64,cz*16);
        if(biome instanceof OthersideBiomes.CaveBiome){
            JsonElement list=((OthersideBiomes.CaveBiome)biome).source.getAsJsonObject("carvers").get("air");
            List<String> ids=new ArrayList<>();if(list!=null){if(list.isJsonArray())for(JsonElement e:list.getAsJsonArray())ids.add(e.getAsString());else ids.add(list.getAsString());}
            for(int i=0;i<ids.size();i++){
                Config config=configs.get(ids.get(i));if(config==null)throw new IllegalStateException("Unmapped DAD carver "+ids.get(i));
                Random random=largeFeature(seed+i,cx,cz);
                if(random.nextFloat()<=config.probability)plan(result,config,cx,cz,random);
            }
        }
        sources.put(key,result);return result;
    }
    private static Random largeFeature(long seed,int x,int z){Random r=new Random(seed);long a=r.nextLong(),b=r.nextLong();r.setSeed(x*a^z*b^seed);return r;}
    private static void plan(List<Shape> shapes,Config c,int cx,int cz,Random r){
        int count=r.nextInt(r.nextInt(r.nextInt(15)+1)+1);
        for(int cave=0;cave<count;cave++){
            double x=cx*16+r.nextInt(16),y=c.minY+r.nextInt(c.maxY-c.minY+1),z=cz*16+r.nextInt(16);
            double horizontal=sample(c.horizontal,r),vertical=sample(c.vertical,r),floor=sample(c.floor,r);
            int tunnels=1;
            if(r.nextInt(4)==0){double scale=sample(c.scale,r);float width=1+r.nextFloat()*6;double radius=1.5+(double)(MathHelper.sin((float)(Math.PI/2))*width);
                shapes.add(new Shape(c,x+1,y,z,radius,radius*scale,floor,-1,0,0,null));tunnels+=r.nextInt(4);}
            for(int t=0;t<tunnels;t++){
                float yaw=r.nextFloat()*(float)(Math.PI*2),pitch=(r.nextFloat()-.5F)/4,width=r.nextFloat()*2+r.nextFloat();
                if(r.nextInt(10)==0)width*=r.nextFloat()*r.nextFloat()*3+1;
                int distance=112-r.nextInt(28);
                tunnel(shapes,c,r.nextLong(),x,y,z,horizontal,vertical,width,yaw,pitch,0,distance,floor,new Tunnel(null));
            }
        }
    }
    private static void tunnel(List<Shape> shapes,Config c,long seed,double x,double y,double z,double horizontal,double vertical,float width,float yaw,float pitch,int from,int end,double floor,Tunnel path){
        Random r=new Random(seed);int split=r.nextInt(end/2)+end/4;boolean steep=r.nextInt(6)==0;float dyaw=0,dpitch=0;
        for(int step=from;step<end;step++){
            double radius=1.5+(double)(MathHelper.sin((float)Math.PI*step/end)*width);
            float cos=MathHelper.cos(pitch);x+=MathHelper.cos(yaw)*cos;y+=MathHelper.sin(pitch);z+=MathHelper.sin(yaw)*cos;
            pitch*=steep?.92F:.7F;pitch+=dpitch*.1F;yaw+=dyaw*.1F;dpitch*=.9F;dyaw*=.75F;
            dpitch+=(r.nextFloat()-r.nextFloat())*r.nextFloat()*2;dyaw+=(r.nextFloat()-r.nextFloat())*r.nextFloat()*4;
            if(step==split&&width>1){
                tunnel(shapes,c,r.nextLong(),x,y,z,horizontal,vertical,r.nextFloat()*.5F+.5F,yaw-(float)(Math.PI/2),pitch/3,step,end,floor,new Tunnel(path));
                tunnel(shapes,c,r.nextLong(),x,y,z,horizontal,vertical,r.nextFloat()*.5F+.5F,yaw+(float)(Math.PI/2),pitch/3,step,end,floor,new Tunnel(path));return;
            }
            if(r.nextInt(4)!=0)shapes.add(new Shape(c,x,y,z,radius*horizontal,radius*vertical,floor,step,end,width,path));
        }
    }
    private static float sample(JsonElement e,Random r){if(e.isJsonPrimitive())return e.getAsFloat();JsonObject v=e.getAsJsonObject();if(v.has("value"))v=v.getAsJsonObject("value");float min=v.get("min_inclusive").getAsFloat();return min+r.nextFloat()*(v.get("max_exclusive").getAsFloat()-min);}
    private static int anchor(JsonObject a){return a.has("above_bottom")?a.get("above_bottom").getAsInt()-64:a.has("below_top")?63-a.get("below_top").getAsInt():a.get("absolute").getAsInt()-64;}
    private static int index(int x,int y,int z){return x|z<<4|(y+64)<<8;}
    private static final class Config{
        final float probability;final int minY,maxY,lava;final boolean noodles;final JsonElement horizontal,vertical,floor,scale;
        Config(JsonObject root){noodles=root.get("type").getAsString().equals("deeperdarker:noodles");JsonObject c=root.getAsJsonObject("config"),y=c.getAsJsonObject("y");probability=c.get("probability").getAsFloat();minY=anchor(y.getAsJsonObject("min_inclusive"));maxY=anchor(y.getAsJsonObject("max_inclusive"));lava=anchor(c.getAsJsonObject("lava_level"));horizontal=c.get("horizontal_radius_multiplier");vertical=c.get("vertical_radius_multiplier");floor=c.get("floor_level");scale=c.get("yScale");}
    }
    private static final class Tunnel{
        final Tunnel parent;Tunnel(Tunnel parent){this.parent=parent;}
    }
    private static final class Shape{
        final Config config;final double x,y,z,rx,ry,floor;final int step,end;final float width;
        final Tunnel path;
        Shape(Config c,double x,double y,double z,double rx,double ry,double floor,int step,int end,float width,Tunnel path){config=c;this.x=x;this.y=y;this.z=z;this.rx=rx;this.ry=ry;this.floor=floor;this.step=step;this.end=end;this.width=width;this.path=path;}
        void apply(byte[] mask,int cx,int cz,Set<Tunnel> stopped){
            for(Tunnel cursor=path;cursor!=null;cursor=cursor.parent)if(stopped.contains(cursor))return;
            double dx=x-(cx*16+8),dz=z-(cz*16+8);
            double reach=width+2F+16F;
            if(step>=0&&dx*dx+dz*dz-(double)(end-step)*(end-step)>reach*reach){stopped.add(path);return;}
            if(Math.abs(dx)>16+rx*2||Math.abs(dz)>16+rx*2)return;
            int minX=Math.max(MathHelper.floor(x-rx)-cx*16-1,0),maxX=Math.min(MathHelper.floor(x+rx)-cx*16,15);
            int minZ=Math.max(MathHelper.floor(z-rx)-cz*16-1,0),maxZ=Math.min(MathHelper.floor(z+rx)-cz*16,15);
            int minY=Math.max(MathHelper.floor(y-ry)-1,-63),maxY=Math.min(MathHelper.floor(y+ry)+1,56);
            for(int xx=minX;xx<=maxX;xx++)for(int zz=minZ;zz<=maxZ;zz++){
                double nx=(cx*16+xx+.5-x)/rx,nz=(cz*16+zz+.5-z)/rx;if(nx*nx+nz*nz>=1)continue;
                for(int yy=maxY;yy>minY;yy--){double ny=(yy-.5-y)/ry;int i=index(xx,yy,zz);
                    if(ny>floor&&nx*nx+ny*ny+nz*nz<1&&mask[i]==0)mask[i]=(byte)(config.noodles?2:yy<=config.lava?3:1);
                }
            }
        }
    }
}
