package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.*;
import com.kyanite.deeperdarker.legacy.content.SourceData;
import java.lang.reflect.Method;
import net.minecraft.util.math.MathHelper;
import xy177.farmersfuturedelight.common.world.terrain.*;

/** Upstream Otherside 0..127 noise, translated to Core source -64..63 without scaling. */
final class OthersideNoise {
    static final JsonObject SETTINGS=SourceData.DATA.getAsJsonObject("deeperdarker/worldgen/noise_settings/otherside.json");
    private final FFDModernWorldgenData data;
    private final FFDDensityFunction raw;
    private final double multiplier;
    private final java.util.Map<String,xy177.farmersfuturedelight.common.world.noise.FFDXoroshiroRandom.PositionalFactory> randomFactories=new java.util.HashMap<>();
    OthersideNoise(long seed){
        data=new FFDModernWorldgenData(seed,4096);
        JsonObject finalDensity=SETTINGS.getAsJsonObject("noise_router").getAsJsonObject("final_density");
        if(!finalDensity.get("type").getAsString().equals("minecraft:squeeze"))throw new IllegalStateException("Changed upstream Otherside density");
        JsonObject scale=finalDensity.getAsJsonObject("argument");multiplier=scale.get("argument1").getAsDouble();
        JsonObject interpolation=scale.getAsJsonObject("argument2");
        if(!interpolation.get("type").getAsString().equals("minecraft:interpolated"))throw new IllegalStateException("Changed upstream interpolation");
        try {
            Method parse=FFDModernWorldgenData.class.getDeclaredMethod("parse",JsonElement.class);parse.setAccessible(true);
            raw=(FFDDensityFunction)parse.invoke(data,interpolation.get("argument"));
        }catch(ReflectiveOperationException failure){throw new IllegalStateException("FFD cannot load Otherside density",failure);}
    }
    private final java.util.Map<Long,Grid> grids=new java.util.LinkedHashMap<Long,Grid>(64,.75F,true){
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<Long,Grid> entry){return size()>64;}
    };
    Grid chunk(int chunkX,int chunkZ){return grids.computeIfAbsent(net.minecraft.util.math.ChunkPos.asLong(chunkX,chunkZ),key->new Grid(chunkX,chunkZ));}
    int surfaceDepth(int x,int z){return (int)(data.sampleNoise("minecraft:surface",x,0,z)*2.75+3+data.positionalRandomAt(x,0,z).nextDouble()*.25);}
    float random(String salt,int x,int sourceY,int z){return randomFactories.computeIfAbsent(salt,data::positionalFactory).at(x,sourceY+64,z).nextFloat();}
    final class Grid {
        private final double[] nodes=new double[5*5*17];
        Grid(int cx,int cz){for(int x=0;x<5;x++)for(int z=0;z<5;z++)for(int y=0;y<17;y++)nodes[index(x,y,z)]=raw.sample(cx*16+x*4,y*8,cz*16+z*4);}
        private int index(int x,int y,int z){return (x*5+z)*17+y;}
        double density(int x,int sourceY,int z){
            int y=MathHelper.clamp(sourceY+64,0,127),ix=x/4,iz=z/4,iy=y/8;
            double fx=(x&3)/4D,fz=(z&3)/4D,fy=(y&7)/8D;
            double value=lerp(fz,lerp(fy,lerp(fx,nodes[index(ix,iy,iz)],nodes[index(ix+1,iy,iz)]),lerp(fx,nodes[index(ix,iy+1,iz)],nodes[index(ix+1,iy+1,iz)])),
                    lerp(fy,lerp(fx,nodes[index(ix,iy,iz+1)],nodes[index(ix+1,iy,iz+1)]),lerp(fx,nodes[index(ix,iy+1,iz+1)],nodes[index(ix+1,iy+1,iz+1)])))*multiplier;
            value=MathHelper.clamp(value,-1,1);return value/2-value*value*value/24;
        }
    }
    private static double lerp(double t,double a,double b){return a+(b-a)*t;}
}
