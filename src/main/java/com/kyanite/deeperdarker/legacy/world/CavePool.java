package com.kyanite.deeperdarker.legacy.world;

import com.kyanite.deeperdarker.legacy.content.*;
import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import sculk.core.world.SculkHeight;

/** OthersidePoolFeature: the source's 16 x 8 x 16 union of ellipsoids. */
final class CavePool {
    static void place(CaveFeatures f,CaveFeatures.Context c,int x,int y,int z,Random r){
        if(y<=-60)return;
        int size=5+r.nextInt(5),gx=c.terrain.chunkX*16+x,gz=c.terrain.chunkZ*16+z;
        if(c.structures!=null&&c.structures.excludesPool(new StructureBoundingBox(gx-size/2,SculkHeight.toWorldY(y),gz-size/2,gx+size,SculkHeight.toWorldY(y+4),gz+size)))return;
        y-=4;boolean[] cells=new boolean[2048];
        for(int i=0;i<size;i++){
            double length=r.nextDouble()*6+3,depth=r.nextDouble()*5+2,width=r.nextDouble()*6+3;
            double cx=r.nextDouble()*(14-length)+1+length/2,cy=r.nextDouble()*(4-depth)+2+depth/2,cz=r.nextDouble()*(14-width)+1+width/2;
            for(int dx=1;dx<15;dx++)for(int dz=1;dz<15;dz++)for(int dy=1;dy<7;dy++){
                double ax=(dx-cx)/(length/2),ay=(dy-cy)/(depth/2),az=(dz-cz)/(width/2);
                if(ax*ax+ay*ay+az*az<1)cells[index(dx,dy,dz)]=true;
            }
        }
        for(int dx=0;dx<16;dx++)for(int dz=0;dz<16;dz++)for(int dy=0;dy<8;dy++)if(edge(cells,dx,dy,dz)){
            IBlockState s=c.get(x+dx,y+dy,z+dz);
            if(dy>=4&&s.getMaterial().isLiquid()||dy<4&&!s.getMaterial().blocksMovement()&&s.getBlock()!=Blocks.WATER)return;
        }
        for(int dx=0;dx<16;dx++)for(int dz=0;dz<16;dz++)for(int dy=0;dy<8;dy++)if(cells[index(dx,dy,dz)]){
            int xx=x+dx,yy=y+dy,zz=z+dz;
            if(f.matches(c.get(xx,yy,zz),"minecraft:features_cannot_replace"))continue;
            IBlockState next;
            if(dy<4&&c.get(xx,yy-1,zz).getBlock()==Content.block("sculk_stone")&&r.nextFloat()<.1F)
                next=LegacyBlocks.Stateful.with(Content.block("glowing_grass").getDefaultState(),"waterlogged","true");
            else next=(dy>=4?Blocks.AIR:Blocks.WATER).getDefaultState();
            if (c.set(xx, yy, zz, next) && dy >= 4) c.markAboveForPostProcessing(xx, yy, zz);
        }
        for(int dx=0;dx<16;dx++)for(int dz=0;dz<16;dz++)for(int dy=0;dy<8;dy++)if(edge(cells,dx,dy,dz)&&(dy<4||r.nextInt(2)!=0)){
            int xx=x+dx,yy=y+dy,zz=z+dz;IBlockState old=c.get(xx,yy,zz);
            if(old.getMaterial().blocksMovement()&&!f.matches(old,"minecraft:lava_pool_stone_cannot_replace")
                    && c.set(xx, yy, zz, Content.block(c.air(xx, yy + 1, zz) ? "blooming_sculk_stone" : "sculk_stone").getDefaultState())) {
                c.markAboveForPostProcessing(xx, yy, zz);
            }
        }
    }
    private static int index(int x,int y,int z){return (x*16+z)*8+y;}
    private static boolean edge(boolean[] a,int x,int y,int z){return !a[index(x,y,z)]&&(x<15&&a[index(x+1,y,z)]||x>0&&a[index(x-1,y,z)]||z<15&&a[index(x,y,z+1)]||z>0&&a[index(x,y,z-1)]||y<7&&a[index(x,y+1,z)]||y>0&&a[index(x,y-1,z)]);}
}
