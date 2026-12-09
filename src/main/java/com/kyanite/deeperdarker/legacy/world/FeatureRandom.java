package com.kyanite.deeperdarker.legacy.world;

import java.util.Random;
import xy177.farmersfuturedelight.common.world.noise.FFDXoroshiroRandom;

/** Modern WorldgenRandom's Xoroshiro source and feature-step seed. */
final class FeatureRandom extends Random {
    private FFDXoroshiroRandom source;
    FeatureRandom(long seed){super(seed);}
    @Override public synchronized void setSeed(long seed){source=new FFDXoroshiroRandom(seed);}
    @Override protected int next(int bits){return (int)(source.nextLong()>>>(64-bits));}
    // WorldgenRandom wraps Xoroshiro with the legacy bit-based sampling methods.
    // java.util.Random uses the same algorithms through our next(int) override.
    static Random forFeature(long seed,int cx,int cz,int index,int step){
        Random random=new FeatureRandom(seed);
        long a=random.nextLong()|1,b=random.nextLong()|1;
        long decoration=(cx*16L*a+cz*16L*b)^seed;
        return new FeatureRandom(decoration+index+10000L*step);
    }
}
