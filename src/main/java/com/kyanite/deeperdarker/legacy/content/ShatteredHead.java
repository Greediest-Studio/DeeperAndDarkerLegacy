package com.kyanite.deeperdarker.legacy.content;

import java.util.Random;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.*;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

public class ShatteredHead extends BlockContainer {
    public static final PropertyInteger ROTATION=PropertyInteger.create("rotation",0,15);
    public static final PropertyDirection FACING=BlockHorizontal.FACING;
    ShatteredHead(){super(Material.CIRCUITS);}
    @Override protected BlockStateContainer createBlockState(){return new BlockStateContainer(this,ROTATION);}
    @Override public IBlockState getStateFromMeta(int m){return getDefaultState().withProperty(ROTATION,m&15);}
    @Override public int getMetaFromState(IBlockState s){return s.getValue(ROTATION);}
    @Override public int damageDropped(IBlockState s){return 0;}
    @Override public TileEntity createNewTileEntity(World w,int meta){return new HeadTile();}
    @Override public boolean isOpaqueCube(IBlockState s){return false;}
    @Override public boolean isFullCube(IBlockState s){return false;}
    @Override public EnumBlockRenderType getRenderType(IBlockState s){return EnumBlockRenderType.ENTITYBLOCK_ANIMATED;}
    @Override public AxisAlignedBB getBoundingBox(IBlockState s,IBlockAccess w,BlockPos p){return new AxisAlignedBB(.25,0,.25,.75,.5,.75);}
    @Override public Item getItemDropped(IBlockState s,Random r,int fortune){return Content.item("shattered_head");}
    @Override public IBlockState getStateForPlacement(World w,BlockPos p,EnumFacing f,float x,float y,float z,int meta,EntityLivingBase e,EnumHand hand){return getDefaultState().withProperty(ROTATION,MathHelper.floor(e.rotationYaw*16/360F+.5F)&15);}
    @Override public IBlockState withRotation(IBlockState s,Rotation r){return s.withProperty(ROTATION,r.rotate(s.getValue(ROTATION),16));}
    @Override public IBlockState withMirror(IBlockState s,Mirror m){return s.withProperty(ROTATION,m.mirrorRotation(s.getValue(ROTATION),16));}
    public static final class Wall extends ShatteredHead {
        @Override protected BlockStateContainer createBlockState(){return new BlockStateContainer(this,FACING);}
        @Override public IBlockState getStateFromMeta(int m){return getDefaultState().withProperty(FACING,EnumFacing.byHorizontalIndex(m&3));}
        @Override public int getMetaFromState(IBlockState s){return s.getValue(FACING).getHorizontalIndex();}
        @Override public IBlockState getStateForPlacement(World w,BlockPos p,EnumFacing f,float x,float y,float z,int meta,EntityLivingBase e,EnumHand hand){return getDefaultState().withProperty(FACING,f.getAxis().isHorizontal()?f:e.getHorizontalFacing().getOpposite());}
        @Override public IBlockState withRotation(IBlockState s,Rotation r){return s.withProperty(FACING,r.rotate(s.getValue(FACING)));}
        @Override public IBlockState withMirror(IBlockState s,Mirror m){return s.withProperty(FACING,m.mirror(s.getValue(FACING)));}
        @Override public AxisAlignedBB getBoundingBox(IBlockState s,IBlockAccess w,BlockPos p){EnumFacing f=s.getValue(FACING);return new AxisAlignedBB(.25,.25,.25,.75,.75,.75).offset(-f.getXOffset()*.25,0,-f.getZOffset()*.25);}
    }
    public static final class HeadTile extends TileEntity { }
    public static final class HeadItem extends ItemBlock {
        HeadItem(){super(Content.block("shattered_head"));}
        @Override public EnumActionResult onItemUse(EntityPlayer player,World w,BlockPos clicked,EnumHand hand,EnumFacing face,float x,float y,float z){
            if(face==EnumFacing.DOWN)return EnumActionResult.FAIL;
            BlockPos p=w.getBlockState(clicked).getBlock().isReplaceable(w,clicked)?clicked:clicked.offset(face);
            ItemStack stack=player.getHeldItem(hand);Block b=Content.block(face==EnumFacing.UP?"shattered_head":"shattered_wall_head");
            if(!player.canPlayerEdit(p,face,stack)||!w.mayPlace(b,p,false,face,player))return EnumActionResult.FAIL;
            if(!w.isRemote){w.setBlockState(p,b.getStateForPlacement(w,p,face,x,y,z,0,player,hand),3);if(!player.capabilities.isCreativeMode)stack.shrink(1);}return EnumActionResult.SUCCESS;
        }
    }
}
