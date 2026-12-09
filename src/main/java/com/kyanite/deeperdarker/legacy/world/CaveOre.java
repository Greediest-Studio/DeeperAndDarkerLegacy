package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.*;
import java.util.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.MathHelper;
import com.kyanite.deeperdarker.legacy.content.*;

/** Vanilla 1.20.1 ore chain of overlapping ellipsoids; not a random walk. */
final class CaveOre {
    static void place(CaveFeatures f,CaveFeatures.Context c,JsonObject p,int x,int y,int z,Random r){
        int size=p.get("size").getAsInt();float angle=r.nextFloat()*(float)Math.PI,extent=size/8F;
        int padding=MathHelper.ceil((size/16F*2+1)/2),span=2*(MathHelper.ceil(extent)+padding),height=2*(2+padding);
        double ax=x+Math.sin(angle)*extent,bx=x-Math.sin(angle)*extent,az=z+Math.cos(angle)*extent,bz=z-Math.cos(angle)*extent;
        double ay=y+r.nextInt(3)-2,by=y+r.nextInt(3)-2;
        int minX=x-MathHelper.ceil(extent)-padding,minY=y-2-padding,minZ=z-MathHelper.ceil(extent)-padding;
        boolean belowSurface=false;
        for(int xx=minX;xx<=minX+span&&!belowSurface;xx++)for(int zz=minZ;zz<=minZ+span;zz++)if(minY<=c.height(xx,zz,false)){belowSurface=true;break;}
        if(!belowSurface)return;
        double[] spheres=new double[size*4];
        for(int i=0;i<size;i++){
            float t=i/(float)size;double thickness=r.nextDouble()*size/16D;
            double radius=((MathHelper.sin((float)Math.PI*t)+1F)*thickness+1)/2;
            spheres[i*4]=ax+(bx-ax)*t;spheres[i*4+1]=ay+(by-ay)*t;spheres[i*4+2]=az+(bz-az)*t;spheres[i*4+3]=radius;
        }
        for(int a=0;a<size-1;a++)if(spheres[a*4+3]>0)for(int b=a+1;b<size;b++)if(spheres[b*4+3]>0){
            double dx=spheres[a*4]-spheres[b*4],dy=spheres[a*4+1]-spheres[b*4+1],dz=spheres[a*4+2]-spheres[b*4+2],dr=spheres[a*4+3]-spheres[b*4+3];
            if(dr*dr>dx*dx+dy*dy+dz*dz)spheres[(dr>0?b:a)*4+3]=-1;
        }
        BitSet visited=new BitSet(span*height*span);float discard=p.get("discard_chance_on_air_exposure").getAsFloat();
        for(int i=0;i<size;i++){
            double radius=spheres[i*4+3];if(radius<0)continue;double sx=spheres[i*4],sy=spheres[i*4+1],sz=spheres[i*4+2];
            int lx=Math.max(MathHelper.floor(sx-radius),minX),ly=Math.max(MathHelper.floor(sy-radius),minY),lz=Math.max(MathHelper.floor(sz-radius),minZ);
            int hx=Math.max(MathHelper.floor(sx+radius),lx),hy=Math.max(MathHelper.floor(sy+radius),ly),hz=Math.max(MathHelper.floor(sz+radius),lz);
            for(int xx=lx;xx<=hx;xx++){double dx=(xx+.5-sx)/radius;if(dx*dx>=1)continue;
                for(int yy=ly;yy<=hy;yy++){double dy=(yy+.5-sy)/radius;if(dx*dx+dy*dy>=1)continue;
                    for(int zz=lz;zz<=hz;zz++){double dz=(zz+.5-sz)/radius;if(dx*dx+dy*dy+dz*dz>=1||!c.inside(xx,yy,zz))continue;
                        int key=xx-minX+(yy-minY)*span+(zz-minZ)*span*height;if(visited.get(key))continue;visited.set(key);
                        IBlockState old=c.get(xx,yy,zz);
                        for(JsonElement e:p.getAsJsonArray("targets")){
                            JsonObject target=e.getAsJsonObject(),rule=target.getAsJsonObject("target");
                            boolean matches=rule.has("block")?old.getBlock()==ModernRegistry.state(rule.get("block").getAsString()).getBlock():f.matches(old,rule.get("tag").getAsString());
                            if(!matches)continue;
                            boolean skip=discard<=0||discard<1&&r.nextFloat()>=discard;
                            if(skip||!(c.air(xx+1,yy,zz)||c.air(xx-1,yy,zz)||c.air(xx,yy+1,zz)||c.air(xx,yy-1,zz)||c.air(xx,yy,zz+1)||c.air(xx,yy,zz-1))){c.set(xx,yy,zz,f.state(target.getAsJsonObject("state")));break;}
                        }
                    }
                }
            }
        }
    }
}
