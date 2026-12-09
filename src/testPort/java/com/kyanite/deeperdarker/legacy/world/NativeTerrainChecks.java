package com.kyanite.deeperdarker.legacy.world;

import java.util.function.BiConsumer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import sculk.core.world.*;
import xy177.farmersfuturedelight.common.world.biome.*;

final class NativeTerrainChecks {
    static void run(WorldServer world,BiConsumer<Boolean,String> check){
        SculkBiomeProvider provider=(SculkBiomeProvider)world.getBiomeProvider();
        SculkChunkGenerator generator=(SculkChunkGenerator)world.getChunkProvider().chunkGenerator;
        OthersideTerrain contribution=new OthersideTerrain(world,generator);OthersideNoise nativeNoise=new OthersideNoise(world.getSeed());
        int interiors=0,other=0,edges=0;
        for(int x=-768;x<=768;x+=32)for(int z=-768;z<=768;z+=32){
            int y=-16;double weight=provider.undergroundCoverage(x,y,z,"deeperdarker");
            if(weight==1){
                double expected=nativeNoise.chunk(x>>4,z>>4).density(x&15,y,z&15);
                check.accept(Math.abs(generator.undergroundDensity(x,y,z)-expected)<1E-12,"Core terrain uses native DAD density in region interior");
                check.accept(Math.abs(contribution.undergroundDensity(x,y,z,-.75)-expected)<1E-12,"native DAD density independent of generic cavern input");interiors++;
            }else if(weight==0){check.accept(contribution.undergroundDensity(x,y,z,.123)==.123,"DAD leaves other underground terrain unchanged");}
            else edges++;
            String namespace=provider.undergroundBiome(x,y,z).getRegistryName().getNamespace();
            check.accept(!namespace.equals("farmers_future_delight"),"FFD cave biomes are not imported into Sculk World");
            if(!namespace.equals("deeperdarker"))other++;
        }
        check.accept(interiors>100,"native DAD regions retain upstream noise");
        if(net.minecraftforge.fml.common.Loader.isModLoaded("sculks_of_arda"))check.accept(other>50&&edges>50,"ASL caves coexist with DAD at blended borders");
        System.out.println("Native DAD interior samples="+interiors+", other addon cave samples="+other+", blended border samples="+edges);
    }
}
