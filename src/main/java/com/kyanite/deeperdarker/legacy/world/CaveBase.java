package com.kyanite.deeperdarker.legacy.world;

import net.minecraft.block.state.IBlockState;
import sculk.core.world.SculkTerrainBuffer;

/** Read-only natural terrain for decoration planning, never a loaded world chunk. */
abstract class CaveBase {
    final int chunkX,chunkZ;
    CaveBase(int x,int z){chunkX=x;chunkZ=z;}
    abstract IBlockState get(int x,int sourceY,int z);
    static CaveBase wrap(SculkTerrainBuffer buffer){
        return new CaveBase(buffer.chunkX,buffer.chunkZ){
            @Override IBlockState get(int x,int y,int z){return buffer.get(x,y,z);}
        };
    }
}
