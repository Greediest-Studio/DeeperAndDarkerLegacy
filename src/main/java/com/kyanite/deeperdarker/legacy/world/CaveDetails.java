package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.*;
import com.kyanite.deeperdarker.legacy.content.*;
import java.util.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

/** Direct ports of DAD FloesFeature/SimpleWorleyNoise, IcicleFeature and BloomingStemFeature. */
final class CaveDetails {
    static final EnumFacing[] HORIZONTAL={EnumFacing.NORTH,EnumFacing.EAST,EnumFacing.SOUTH,EnumFacing.WEST};
    static void floes(CaveFeatures f,CaveFeatures.Context c,JsonObject p,int x,int z,long seed){
        Random random=new Random(seed);long positionalSeed=random.nextLong();
        int floe=p.get("max_floe_height").getAsInt()-64,seam=p.get("max_seam_height").getAsInt()-64;
        String tag=p.get("allowed_biomes").getAsString();JsonArray allowed=SourceData.DATA.getAsJsonObject("deeperdarker/tags/worldgen/biome/"+tag.substring(tag.indexOf(':')+1)+".json").getAsJsonArray("values");
        Set<String> ids=new HashSet<>();for(JsonElement e:allowed)ids.add(e.getAsString());
        for(int dz=0;dz<48;dz++)for(int dx=0;dx<48;dx++){
            int xx=x-16+dx,zz=z-16+dz,gx=c.terrain.chunkX*16+xx,gz=c.terrain.chunkZ*16+zz;
            if(!ids.contains(c.provider.undergroundBiome(gx,Math.max(floe,seam),gz).getRegistryName().toString()))continue;
            boolean solid=worley(gx,gz,positionalSeed)>p.get("threshold").getAsFloat();
            for(int y=-64;y<(solid?floe:seam);y++)if(c.air(xx,y,zz)){
                JsonObject provider=p.getAsJsonObject(solid?"floe_block_state":"seam_block_state");
                if(provider!=null)c.set(xx,y,zz,f.ruleProvider(c,provider,random,xx,y,zz));
            }
        }
    }
    static float worley(int x,int z,long positionalSeed){
        float max=(float)Math.sqrt(450),first=max,second=max;
        for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++){
            int cx=(x>>4)+dx,cz=(z>>4)+dz;long hash=(long)(cx*3129871)^(long)cz*116129781L;hash=hash*hash*42317861L+hash*11L;
            Random r=new Random(positionalSeed^(hash>>16));float px=cx*16+r.nextInt(16),pz=cz*16+r.nextInt(16);
            float ax=x-px,az=z-pz,distance=(float)Math.sqrt(ax*ax+az*az);
            if(first>distance){second=first;first=distance;}
        }
        return Math.abs(second-first)/max;
    }
    static void icicle(CaveFeatures f,CaveFeatures.Context c,JsonObject p,int x,int y,int z,Random r){
        Random directionRandom=c.world==null?r:c.world.rand;EnumFacing direction=directionRandom.nextBoolean()?EnumFacing.UP:EnumFacing.DOWN;
        int dy=direction.getYOffset();String base=p.get("base").getAsString(),replace=p.get("replaceable").getAsString();
        IBlockState anchor=c.get(x,y-dy,z);if(!(f.matches(anchor,base)||f.matches(anchor,replace))||!c.air(x,y,z))return;
        BlockPos origin=new BlockPos(x,y,z),support=origin.offset(direction.getOpposite());
        ice(f,c,p,r,support,replace,support);
        for(EnumFacing side:HORIZONTAL){
            if(r.nextFloat()>p.get("chance_of_directional_spread").getAsFloat())continue;
            BlockPos first=support.offset(side);ice(f,c,p,r,first,replace,support);
            if(r.nextFloat()>p.get("chance_of_spread_radius2").getAsFloat())continue;
            BlockPos second=first.offset(EnumFacing.values()[r.nextInt(6)]);ice(f,c,p,r,second,replace,support);
            if(r.nextFloat()>p.get("chance_of_spread_radius3").getAsFloat())continue;
            ice(f,c,p,r,second.offset(EnumFacing.values()[r.nextInt(6)]),replace,support);
        }
        int size=1,max=CaveFeatures.number(p.get("height_provider"),r);
        while(size<max&&emptyOrWater(c.get(x,y+dy*size,z)))size++;
        IBlockState state=f.provider(p.getAsJsonObject("icicle_state_provider"),r);
        anchor=c.get(x,y-dy,z);if(!(f.matches(anchor,base)||f.matches(anchor,replace)))return;
        for(int i=0;i<size;i++){
            String thickness=i==size-1?"tip":i==size-2?"frustum":i==0?"base":"middle";
            IBlockState next=LegacyBlocks.Stateful.with(LegacyBlocks.Stateful.with(state,"thickness",thickness),"vertical_direction",direction.getName());
            next=LegacyBlocks.Stateful.with(next,"waterlogged",Boolean.toString(c.get(x,y+dy*i,z).getMaterial()==net.minecraft.block.material.Material.WATER));
            c.set(x,y+dy*i,z,next);
        }
    }
    private static boolean emptyOrWater(IBlockState s){return s.getBlock()==Blocks.AIR||s.getBlock()==Blocks.WATER;}
    private static void ice(CaveFeatures f,CaveFeatures.Context c,JsonObject p,Random r,BlockPos pos,String replace,BlockPos providerPos){
        IBlockState next=f.provider(p.getAsJsonObject("ice_state_provider"),r);
        if(f.matches(c.get(pos.getX(),pos.getY(),pos.getZ()),replace))c.set(pos.getX(),pos.getY(),pos.getZ(),next);
    }
    static void stem(CaveFeatures.Context c,int x,int y,int z,Random r){
        if(c.get(x,y-1,z).getBlock()!=Content.block("blooming_sculk_stone"))return;
        int branches=1+r.nextInt(2),length=6+r.nextInt(15);double probability=branches/(double)length;
        EnumFacing direction=EnumFacing.UP;BlockPos pos=new BlockPos(x,y,z);
        if(!placeStem(c,pos,direction))return;
        for(int i=0;i<length;i++){
            pos=pos.offset(direction);BlockPos ahead=pos.offset(direction);if(!c.air(ahead.getX(),ahead.getY(),ahead.getZ()))return;
            placeStem(c,pos,direction);
            if(r.nextDouble()<probability){EnumFacing branch=EnumFacing.values()[2+r.nextInt(4)];if(branch!=direction&&placeStem(c,pos.offset(branch),branch))probability/=2;}
            if(direction.getAxis().isHorizontal())direction=EnumFacing.UP;
            else{float pick=r.nextFloat();direction=EnumFacing.values()[pick<.5F?1:pick<.625F?2:pick<.75F?3:pick<.875F?4:5];}
        }
    }
    private static boolean placeStem(CaveFeatures.Context c,BlockPos pos,EnumFacing side){
        int x=pos.getX(),y=pos.getY(),z=pos.getZ();if(!c.air(x,y,z))return false;
        IBlockState below=c.get(x,y-1,z);boolean base=below.getBlock()==Content.block("blooming_sculk_stone")||below.getBlock() instanceof BloomingStem;
        if(side!=EnumFacing.UP&&base)return false;
        BlockPos previous=pos.offset(side.getOpposite());IBlockState old=c.get(previous.getX(),previous.getY(),previous.getZ());
        IBlockState previousBase=c.get(previous.getX(),previous.getY()-1,previous.getZ());
        boolean supported=side==EnumFacing.UP&&base||side.getAxis().isHorizontal()&&old.getBlock() instanceof BloomingStem&&(previousBase.getBlock() instanceof BloomingStem||previousBase.getBlock()==Content.block("blooming_sculk_stone"));
        if(!supported)return false;
        IBlockState next=Content.block("blooming_stem").getDefaultState().withProperty(BloomingStem.AGE,25);
        next=LegacyBlocks.Stateful.with(next,side.getOpposite().getName(),"true");c.set(x,y,z,next);
        if(old.getBlock()==next.getBlock())c.set(previous.getX(),previous.getY(),previous.getZ(),LegacyBlocks.Stateful.with(old,side.getName(),"true"));
        return true;
    }
}
