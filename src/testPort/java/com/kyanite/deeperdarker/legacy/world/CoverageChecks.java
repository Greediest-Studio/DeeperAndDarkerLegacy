package com.kyanite.deeperdarker.legacy.world;

import java.util.Random;
import java.util.function.BiConsumer;
import sculk.core.world.SculkBiomeProvider;

/** Compare optimized coverage against direct mathematical sampling, including
 * negative coordinates, tile boundaries and cache eviction. */
public final class CoverageChecks {
    public static void run(BiConsumer<Boolean,String> check){
        for(long seed:new long[]{8675309L,-7270053402646259892L}){
            SculkBiomeProvider p=new SculkBiomeProvider(seed);Random r=new Random(seed);
            int edges=0;
            for(int i=0;i<1600;i++){
                int x=r.nextInt(4096)-2048,z=r.nextInt(4096)-2048,y=r.nextInt(129)-64;
                double expected=reference(p,x,y,z,"deeperdarker");
                check.accept(Double.doubleToLongBits(expected)==Double.doubleToLongBits(p.undergroundCoverage(x,y,z,"deeperdarker")),"coverage retains exact interpolation at negative/positive tile boundaries");
                if(expected>0&&expected<1)edges++;
                check.accept(p.undergroundCoverage(x,y,z,"missing_namespace")==0,"unregistered contributor owns no cave density");
            }
            if(net.minecraftforge.fml.common.Loader.isModLoaded("sculks_of_arda"))check.accept(edges>20,"coverage regression includes mixed-addon ecotones");
        }
    }
    private static double reference(SculkBiomeProvider p,int x,int y,int z,String namespace){
        int qx=x>>2,qy=y>>2,qz=z>>2;
        double fx=(x&3)/4D,fy=(y&3)/4D,fz=(z&3)/4D,result=0;
        for(int dx=0;dx<2;dx++)for(int dy=0;dy<2;dy++)for(int dz=0;dz<2;dz++){
            int count=0;
            for(int ox=-1;ox<=1;ox++)for(int oy=-1;oy<=1;oy++)for(int oz=-1;oz<=1;oz++)
                if(p.undergroundBiome((qx+dx)*4+ox*8,(qy+dy)*4+oy*8,(qz+dz)*4+oz*8).getRegistryName().getNamespace().equals(namespace))
                    count+=(ox==0?2:1)*(oy==0?2:1)*(oz==0?2:1);
            result+=count/64D*(dx==0?1-fx:fx)*(dy==0?1-fy:fy)*(dz==0?1-fz:fz);
        }
        return result;
    }
}
