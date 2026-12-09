package com.kyanite.deeperdarker.legacy.content;

import java.util.*;
import javax.annotation.Nullable;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

/** Derived connections do not consume metadata. Only growing stems need persistent age data. */
public final class BloomingStem extends Block implements IGrowable {
    public static final PropertyInteger AGE=PropertyInteger.create("age",0,25);
    private static final PropertyBool[] SIDES={PropertyBool.create("down"),PropertyBool.create("up"),PropertyBool.create("north"),PropertyBool.create("south"),PropertyBool.create("west"),PropertyBool.create("east")};
    private final boolean stripped;
    BloomingStem(boolean stripped){super(Material.WOOD);this.stripped=stripped;setTickRandomly(!stripped);IBlockState state=blockState.getBaseState().withProperty(AGE,0);for(PropertyBool side:SIDES)state=state.withProperty(side,false);setDefaultState(state);}
    @Override protected BlockStateContainer createBlockState(){return new BlockStateContainer(this,AGE,SIDES[0],SIDES[1],SIDES[2],SIDES[3],SIDES[4],SIDES[5]);}
    @Override public int getMetaFromState(IBlockState s){return s.getValue(AGE)==25?15:Math.min(14,s.getValue(AGE));}
    @Override public IBlockState getStateFromMeta(int m){return getDefaultState().withProperty(AGE,(m&15)==15?25:m&15);}
    @Override public int damageDropped(IBlockState s){return 0;}
    @Override public boolean isFullCube(IBlockState s){return false;}
    @Override public boolean isOpaqueCube(IBlockState s){return false;}
    private boolean stem(IBlockState s){return s.getBlock() instanceof BloomingStem;}
    private boolean base(IBlockState s){return stem(s)||s.getBlock()==Content.block("blooming_sculk_stone");}
    @Override public IBlockState getActualState(IBlockState s,IBlockAccess w,BlockPos p){for(EnumFacing f:EnumFacing.values())s=s.withProperty(SIDES[f.getIndex()],f==EnumFacing.DOWN?base(w.getBlockState(p.down())):stem(w.getBlockState(p.offset(f))));return s;}
    @Override public boolean hasTileEntity(IBlockState s){return !stripped&&s.getValue(AGE)<25;}
    @Override public TileEntity createTileEntity(World w,IBlockState s){Growth growth=new Growth();growth.age=s.getValue(AGE);return growth;}
    private int age(World w,BlockPos p,IBlockState s){TileEntity tile=w.getTileEntity(p);return tile instanceof Growth?((Growth)tile).age:s.getValue(AGE);}
    private void place(World w,BlockPos p,int age){IBlockState state=getDefaultState().withProperty(AGE,Math.min(25,age));w.setBlockState(p,state,3);if(age>=25){w.removeTileEntity(p);return;}TileEntity tile=w.getTileEntity(p);if(tile instanceof Growth){((Growth)tile).age=age;tile.markDirty();}}
    @Override public IBlockState getStateForPlacement(World w,BlockPos p,EnumFacing f,float x,float y,float z,int m,EntityLivingBase e,EnumHand hand){return getDefaultState();}
    private boolean supported(World w,BlockPos p){if(base(w.getBlockState(p.down())))return true;for(EnumFacing f:EnumFacing.HORIZONTALS)if(stem(w.getBlockState(p.offset(f)))&&base(w.getBlockState(p.offset(f).down())))return true;return false;}
    @Override public void neighborChanged(IBlockState s,World w,BlockPos p,Block b,BlockPos from){if(!w.isRemote&&!supported(w,p))w.scheduleUpdate(p,this,1);}
    @Override public void updateTick(World w,BlockPos p,IBlockState s,Random r){
        if(!supported(w,p)){w.destroyBlock(p,true);return;}
        int old=age(w,p,s);if(stripped||old>=25)return;int next=Math.min(25,old+1+r.nextInt(3));place(w,p,next);
        if(!w.isAirBlock(p.up()))return;IBlockState actual=getActualState(s,w,p);int connections=0;for(PropertyBool side:SIDES)if(actual.getValue(side))connections++;
        if(connections!=1||r.nextFloat()<.05F)return;
        if(actual.getValue(SIDES[0])&&r.nextFloat()<.3F){
            EnumFacing turn=EnumFacing.HORIZONTALS[r.nextInt(4)];
            if(r.nextFloat()<.4F){EnumFacing branch=r.nextFloat()<.5F?EnumFacing.UP:EnumFacing.HORIZONTALS[r.nextInt(4)];if(branch!=turn&&w.isAirBlock(p.offset(branch)))place(w,p.offset(branch),next);}
            if(w.isAirBlock(p.offset(turn))){place(w,p.offset(turn),next);return;}
        }
        place(w,p.up(),next);
    }
    @Override public boolean canGrow(World w,BlockPos p,IBlockState s,boolean client){if(stripped)return false;if(w.isAirBlock(p.up()))return true;if(!base(w.getBlockState(p.down())))return false;for(EnumFacing f:EnumFacing.HORIZONTALS)if(w.isAirBlock(p.offset(f)))return true;return false;}
    @Override public boolean canUseBonemeal(World w,Random r,BlockPos p,IBlockState s){return true;}
    @Override public void grow(World w,Random r,BlockPos p,IBlockState s){int age=age(w,p,s);if(w.isAirBlock(p.up())){place(w,p.up(),age);return;}for(EnumFacing f:EnumFacing.HORIZONTALS)if(w.isAirBlock(p.offset(f))){place(w,p.offset(f),age);return;}}
    @Override public AxisAlignedBB getBoundingBox(IBlockState s,IBlockAccess w,BlockPos p){s=getActualState(s,w,p);return new AxisAlignedBB(s.getValue(SIDES[4])?0:5/16D,s.getValue(SIDES[0])?0:5/16D,s.getValue(SIDES[2])?0:5/16D,s.getValue(SIDES[5])?1:11/16D,s.getValue(SIDES[1])?1:11/16D,s.getValue(SIDES[3])?1:11/16D);}
    @Override public void addCollisionBoxToList(IBlockState s,World w,BlockPos p,AxisAlignedBB box,List<AxisAlignedBB> out,@Nullable Entity e,boolean actual){
        s=getActualState(s,w,p);addCollisionBoxToList(p,box,out,new AxisAlignedBB(5/16D,5/16D,5/16D,11/16D,11/16D,11/16D));
        for(EnumFacing f:EnumFacing.values())if(s.getValue(SIDES[f.getIndex()])){
            double[] min={5/16D,5/16D,5/16D},max={11/16D,11/16D,11/16D};int axis=f.getAxis()==EnumFacing.Axis.X?0:f.getAxis()==EnumFacing.Axis.Y?1:2;
            if(f.getAxisDirection()==EnumFacing.AxisDirection.NEGATIVE)min[axis]=0;else max[axis]=1;
            addCollisionBoxToList(p,box,out,new AxisAlignedBB(min[0],min[1],min[2],max[0],max[1],max[2]));
        }
    }
    public static final class Growth extends TileEntity {
        int age;
        @Override public NBTTagCompound writeToNBT(NBTTagCompound n){super.writeToNBT(n);n.setInteger("Age",age);return n;}
        @Override public void readFromNBT(NBTTagCompound n){super.readFromNBT(n);age=MathHelper.clamp(n.getInteger("Age"),0,25);}
    }
}
