package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.JsonObject;
import java.util.Random;
import java.util.function.BiPredicate;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

/** DAD OthersideColumnFeature: irregular bases, tapered arms and optional broken centre. */
final class CaveColumns {
    static void place(CaveFeatures.Context c,JsonObject config,int x,int y,int z,Random r,IBlockState block,IBlockState middle,BiPredicate<IBlockState,String> matches){
        if(!c.air(x,y,z))return;
        int floor=y,ceiling=y;
        while(floor>y-64&&c.air(x,floor,z))floor--;
        while(ceiling<y+64&&c.air(x,ceiling,z))ceiling++;
        int height=ceiling-floor-1;
        String base=config.get("columnBase").getAsString(),replace=config.get("baseReplaceable").getAsString();
        if(height<7||!matches.test(c.get(x,floor,z),base)||!matches.test(c.get(x,ceiling,z),base))return;
        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++)if(dx!=0||dz!=0){
            if(uneven(c,x+dx,floor,z+dz,false,base,matches)||uneven(c,x+dx,ceiling,z+dz,true,base,matches))return;
        }
        boolean broken=r.nextFloat()<config.get("incompleteChance").getAsFloat(),hasMiddle=!broken&&r.nextFloat()<.5F;
        for(int yy=floor+1;yy<ceiling;yy++){
            if(broken&&yy-floor>height*2/5D+2&&yy-floor<height*3/5D-2)continue;
            IBlockState next=hasMiddle&&yy-floor>=height/3D&&yy-floor<=height*2/3D+1?middle:block;
            if(next==middle&&next.getBlock() instanceof com.kyanite.deeperdarker.legacy.content.Amber&&r.nextFloat()<.4F)
                next=com.kyanite.deeperdarker.legacy.content.LegacyBlocks.Stateful.with(next,"fossilized","true");
            c.set(x,yy,z,next);
        }
        double scale=height<20?1.2:1;
        for(EnumFacing face:CaveDetails.HORIZONTAL)for(boolean upper:new boolean[]{false,true}){
            int h1=between(r,(int)(height/3D*scale),(int)(height/2.5*scale));
            int h2=between(r,(int)(.62*h1),(int)(.69*h1)),h3=between(r,(int)(.41*h1),(int)(.48*h1)),h4=between(r,(int)(.1*h1),(int)(.22*h1));
            for(int n=0;n<h1;n++){
                int i=upper?h1-n:n+1;BlockPos p=new BlockPos(x,upper?ceiling-i:floor+i,z).offset(face);
                set(c,p,block);if(i>h2)continue;set(c,p.offset(face.rotateY()),block);if(i>h3)continue;
                if(i==1){stretch(c,p,upper,replace,matches,block);stretch(c,p.offset(face.rotateY()),upper,replace,matches,block);}
                p=p.offset(face);
                if(i==1){stretch(c,p,upper,replace,matches,block);stretch(c,p.offset(face.rotateY()),upper,replace,matches,block);stretch(c,p.offset(face.rotateYCCW()),upper,replace,matches,block);}
                set(c,p,block);if(i<=h4){set(c,p.offset(face.rotateY()),block);set(c,p.offset(face.rotateYCCW()),block);}
            }
        }
    }
    private static boolean uneven(CaveFeatures.Context c,int x,int y,int z,boolean ceiling,String base,BiPredicate<IBlockState,String> matches){
        boolean air=c.air(x,y,z);int direction=(air==ceiling)?1:-1,count=0;
        while(c.air(x,air?y:y+direction,z)==air){y+=direction;if(++count>4)return true;}
        return !matches.test(c.get(x,y,z),base);
    }
    private static void stretch(CaveFeatures.Context c,BlockPos p,boolean upper,String replace,BiPredicate<IBlockState,String> matches,IBlockState state){
        int dy=upper?1:-1;
        for(p=p.add(0,dy,0);c.inside(p.getX(),p.getY(),p.getZ());p=p.add(0,dy,0)){
            IBlockState old=c.get(p.getX(),p.getY(),p.getZ());boolean replaceable=matches.test(old,replace);
            if(!c.air(p.getX(),p.getY(),p.getZ())&&!replaceable)break;
            set(c,p,state);if(replaceable)break;
        }
    }
    private static void set(CaveFeatures.Context c,BlockPos p,IBlockState state){c.set(p.getX(),p.getY(),p.getZ(),state);}
    private static int between(Random r,int min,int max){return min+r.nextInt(max-min+1);}
}
