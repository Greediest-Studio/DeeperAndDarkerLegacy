package com.kyanite.deeperdarker.legacy.content;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.*;
import net.minecraft.entity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

public final class ToxicAir extends Block {
    public static final PropertyBool PERSISTENT=PropertyBool.create("persistent");
    ToxicAir(){super(Material.AIR);setTickRandomly(true);setDefaultState(blockState.getBaseState().withProperty(PERSISTENT,true));}
    @Override protected BlockStateContainer createBlockState(){return new BlockStateContainer(this,PERSISTENT);}
    @Override public IBlockState getStateFromMeta(int meta){return getDefaultState().withProperty(PERSISTENT,(meta&1)==0);}
    @Override public int getMetaFromState(IBlockState state){return state.getValue(PERSISTENT)?0:1;}
    @Override public void updateTick(World w,BlockPos p,IBlockState s,Random r){if(s.getValue(PERSISTENT))w.setBlockToAir(p);}
    @Override public void onEntityCollision(World w,BlockPos p,IBlockState s,Entity e){
        if(w.isRemote||!(e instanceof EntityLivingBase))return;
        ResourceLocation id=EntityList.getKey(e);
        com.google.gson.JsonObject tag=SourceData.DATA.getAsJsonObject("deeperdarker/tags/entity_types/toxic_air_immune.json");
        if(tag!=null&&id!=null)for(com.google.gson.JsonElement value:tag.getAsJsonArray("values"))if(value.getAsString().equals(id.toString()))return;
        e.attackEntityFrom(DamageSource.MAGIC,4);
    }
    @Override public boolean isFullCube(IBlockState s){return false;}
    @Override public boolean isOpaqueCube(IBlockState s){return false;}
    @Override public boolean isReplaceable(IBlockAccess w,BlockPos p){return true;}
    @Override public AxisAlignedBB getCollisionBoundingBox(IBlockState s,IBlockAccess w,BlockPos p){return NULL_AABB;}
    @Override public AxisAlignedBB getBoundingBox(IBlockState s,IBlockAccess w,BlockPos p){return NULL_AABB;}
    @Override public boolean canCollideCheck(IBlockState s,boolean liquid){return false;}
    @Override public EnumBlockRenderType getRenderType(IBlockState s){return EnumBlockRenderType.INVISIBLE;}
    @Override public int quantityDropped(Random r){return 0;}
    @Override public void randomDisplayTick(IBlockState s,World w,BlockPos p,Random r){for(int i=0;i<3;i++)w.spawnParticle(EnumParticleTypes.REDSTONE,p.getX()+r.nextDouble(),p.getY()+r.nextDouble(),p.getZ()+r.nextDouble(),.1,.8,0);}
}
