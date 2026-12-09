package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.*;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import com.kyanite.deeperdarker.legacy.content.LegacyBlocks;

/** Vanilla vegetation/waterlogged patches, disks and deltas. */
final class CavePatches {
    static void vegetation(CaveFeatures f,CaveFeatures.Context c,JsonObject p,int x,int y,int z,Random r,int depth,boolean water){
        int rx=CaveFeatures.number(p.get("xz_radius"),r)+1,rz=CaveFeatures.number(p.get("xz_radius"),r)+1;
        int direction=p.get("surface").getAsString().equals("floor")?-1:1,range=p.get("vertical_range").getAsInt();
        float edge=p.get("extra_edge_column_chance").getAsFloat(),bottom=p.get("extra_bottom_block_chance").getAsFloat();
        Set<BlockPos> ground=new HashSet<>();
        for(int dx=-rx;dx<=rx;dx++)for(int dz=-rz;dz<=rz;dz++){
            boolean ex=Math.abs(dx)==rx,ez=Math.abs(dz)==rz;if(ex&&ez||(ex||ez)&&(edge==0||r.nextFloat()>edge))continue;
            int xx=x+dx,yy=y,zz=z+dz;
            for(int i=0;c.air(xx,yy,zz)&&i<range;i++)yy+=direction;
            for(int i=0;!c.air(xx,yy,zz)&&i<range;i++)yy-=direction;
            if(!c.air(xx,yy,zz)||!c.sturdy(xx,yy+direction,zz, direction<0?EnumFacing.UP:EnumFacing.DOWN))continue;
            yy+=direction;BlockPos start=new BlockPos(xx,yy,zz);
            int amount=CaveFeatures.number(p.get("depth"),r)+(bottom>0&&r.nextFloat()<bottom?1:0);boolean placed=true;
            for(int i=0;i<amount;i++){
                IBlockState next=f.provider(p.getAsJsonObject("ground_state"),r),old=c.get(xx,yy,zz);
                if(next.getBlock()==old.getBlock())continue;
                if(!f.matches(old,p.get("replaceable").getAsString())){placed=i!=0;break;}
                c.set(xx,yy,zz,next);yy+=direction;
            }
            if(placed)ground.add(start);
        }
        if(water){
            ground.removeIf(pos->{for(EnumFacing side:new EnumFacing[]{EnumFacing.NORTH,EnumFacing.EAST,EnumFacing.SOUTH,EnumFacing.WEST,EnumFacing.DOWN}){
                BlockPos n=pos.offset(side);if(!c.sturdy(n.getX(),n.getY(),n.getZ(),side.getOpposite()))return true;
            }return false;});
            for(BlockPos pos:ground)c.set(pos.getX(),pos.getY(),pos.getZ(),Blocks.WATER.getDefaultState());
        }
        float chance=p.get("vegetation_chance").getAsFloat();
        for(BlockPos pos:ground)if(chance>0&&r.nextFloat()<chance){
            int yy=water?pos.getY()-1-direction:pos.getY()-direction;
            f.nested(c,p.get("vegetation_feature"),pos.getX(),yy,pos.getZ(),r,depth);
            if(water){IBlockState state=c.get(pos.getX(),pos.getY(),pos.getZ());c.set(pos.getX(),pos.getY(),pos.getZ(),LegacyBlocks.Stateful.with(state,"waterlogged","true"));}
        }
    }
    static void disk(CaveFeatures f,CaveFeatures.Context c,JsonObject p,int x,int y,int z,Random r){
        int radius=CaveFeatures.number(p.get("radius"),r),half=p.get("half_height").getAsInt();
        for(int dz=-radius;dz<=radius;dz++)for(int dx=-radius;dx<=radius;dx++)if(dx*dx+dz*dz<=radius*radius)
            for(int yy=y+half;yy>=y-half;yy--)if(f.predicate(c,x+dx,yy,z+dz,p.getAsJsonObject("target"))) {
                if (c.set(x+dx, yy, z+dz, f.ruleProvider(c,p.getAsJsonObject("state_provider"),r,x+dx,yy,z+dz))) {
                    c.markAboveForPostProcessing(x+dx, yy, z+dz);
                }
            }
    }
    static void delta(CaveFeatures f,CaveFeatures.Context c,JsonObject p,int x,int y,int z,Random r){
        boolean rim=r.nextDouble()<.9;int dx=rim?CaveFeatures.number(p.get("rim_size"),r):0,dz=rim?CaveFeatures.number(p.get("rim_size"),r):0;
        boolean hasRim=rim&&dx!=0&&dz!=0;int rx=CaveFeatures.number(p.get("size"),r),rz=CaveFeatures.number(p.get("size"),r),max=Math.max(rx,rz);
        IBlockState contents=f.state(p.getAsJsonObject("contents")),border=f.state(p.getAsJsonObject("rim"));
        // BlockPos.withinManhattan for a horizontal plane: increasing distance,
        // then X and positive/negative Z, including the origin.
        for(int distance=0;distance<=max;distance++)for(int xx=-Math.min(rx,distance);xx<=Math.min(rx,distance);xx++){
            int zz=distance-Math.abs(xx);if(zz>rz)continue;
            for(int sign=0;sign<(zz==0?1:2);sign++){
                int px=x+xx,pz=z+(sign==0?zz:-zz);
                if(!clear(c,px,y,pz,contents.getBlock()))continue;
                if(hasRim)c.set(px,y,pz,border);
                if(clear(c,px+dx,y,pz+dz,contents.getBlock()))c.set(px+dx,y,pz+dz,contents);
            }
        }
    }
    private static boolean clear(CaveFeatures.Context c,int x,int y,int z,Block contents){
        Block block=c.get(x,y,z).getBlock();if(block==contents||block==Blocks.BEDROCK||block==Blocks.NETHER_BRICK||block==Blocks.NETHER_BRICK_FENCE||block==Blocks.NETHER_BRICK_STAIRS||block==Blocks.NETHER_WART||block==Blocks.CHEST||block==Blocks.MOB_SPAWNER)return false;
        for(EnumFacing side:EnumFacing.values())if(c.air(x+side.getXOffset(),y+side.getYOffset(),z+side.getZOffset())!=(side==EnumFacing.UP))return false;
        return true;
    }
}
