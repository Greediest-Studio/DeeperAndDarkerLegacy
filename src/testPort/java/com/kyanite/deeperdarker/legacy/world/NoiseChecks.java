package com.kyanite.deeperdarker.legacy.world;

import java.lang.reflect.Method;
import java.util.function.BiConsumer;
import com.google.gson.JsonElement;
import xy177.farmersfuturedelight.common.world.terrain.*;

public final class NoiseChecks {
    public static void run(BiConsumer<Boolean,String> check)throws Exception {
        long seed=371748245L;OthersideNoise graph=new OthersideNoise(seed);
        FFDModernWorldgenData data=new FFDModernWorldgenData(seed);
        Method parse=FFDModernWorldgenData.class.getDeclaredMethod("parse",JsonElement.class);parse.setAccessible(true);
        FFDDensityFunction original=(FFDDensityFunction)parse.invoke(data,OthersideNoise.SETTINGS.getAsJsonObject("noise_router").get("final_density"));
        for(int cx:new int[]{-3,0,8}){
            int cz=-cx-1;OthersideNoise.Grid grid=graph.chunk(cx,cz);
            for(int x=0;x<16;x+=3)for(int z=0;z<16;z+=3)for(int sourceY=-64;sourceY<64;sourceY+=3){
                double expected=original.sample(cx*16+x,sourceY+64,cz*16+z);
                check.accept(Math.abs(expected-grid.density(x,sourceY,z))<1E-12,"Otherside noise is translated without deformation");
            }
        }
    }
}
