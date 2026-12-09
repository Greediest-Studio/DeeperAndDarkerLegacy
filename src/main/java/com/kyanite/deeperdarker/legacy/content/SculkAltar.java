package com.kyanite.deeperdarker.legacy.content;

import com.kyanite.deeperdarker.legacy.entity.Overseer;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

/** Ten single-item offerings, synchronized without trusting client inventory packets. */
public final class SculkAltar extends Block {
    public static final PropertyBool HAS_ITEMS=PropertyBool.create("has_items"),CAN_SPAWN=PropertyBool.create("can_spawn_boss"),LOCKED=PropertyBool.create("boss_locked");
    public SculkAltar(){super(Material.ROCK);setDefaultState(blockState.getBaseState().withProperty(HAS_ITEMS,false).withProperty(CAN_SPAWN,true).withProperty(LOCKED,false));}
    @Override protected BlockStateContainer createBlockState(){return new BlockStateContainer(this,HAS_ITEMS,CAN_SPAWN,LOCKED);}
    @Override public int getMetaFromState(IBlockState s){return(s.getValue(HAS_ITEMS)?1:0)|(s.getValue(CAN_SPAWN)?2:0)|(s.getValue(LOCKED)?4:0);}
    @Override public IBlockState getStateFromMeta(int m){return getDefaultState().withProperty(HAS_ITEMS,(m&1)!=0).withProperty(CAN_SPAWN,(m&2)!=0).withProperty(LOCKED,(m&4)!=0);}
    @Override public boolean isFullCube(IBlockState s){return false;}
    @Override public boolean isOpaqueCube(IBlockState s){return false;}
    @Override public AxisAlignedBB getBoundingBox(IBlockState s,IBlockAccess w,BlockPos p){return new AxisAlignedBB(0,0,0,1,s.getValue(HAS_ITEMS)?1:.75,1);}
    @Override public AxisAlignedBB getCollisionBoundingBox(IBlockState s,IBlockAccess w,BlockPos p){return new AxisAlignedBB(0,0,0,1,.75,1);}
    @Override public boolean hasTileEntity(IBlockState s){return true;}
    @Override public TileEntity createTileEntity(World w,IBlockState s){return new Storage();}
    @Override public boolean onBlockActivated(World w,BlockPos p,IBlockState s,EntityPlayer player,EnumHand hand,EnumFacing side,float x,float y,float z){
        if(!(w.getTileEntity(p) instanceof Storage))return false;if(w.isRemote)return true;
        Storage tile=(Storage)w.getTileEntity(p);ItemStack held=player.getHeldItem(hand);
        if(held.isEmpty()){
            float angle=(float)Math.toDegrees(Math.atan2(z-.5,.5-x))+540-(w.getTotalWorldTime()%360);
            int slot=Math.floorMod((int)(angle/360*10),10);ItemStack removed=tile.items.set(slot,ItemStack.EMPTY);
            if(!removed.isEmpty()&&!player.inventory.addItemStackToInventory(removed))player.dropItem(removed,false);
        }else{
            for(int i=0;i<tile.items.size();i++)if(tile.items.get(i).isEmpty()){
                ItemStack copy=held.copy();copy.setCount(1);tile.items.set(i,copy);if(!player.capabilities.isCreativeMode)held.shrink(1);break;
            }
        }
        tile.timer=0;tile.changed();return true;
    }
    @Override public void breakBlock(World w,BlockPos p,IBlockState s){TileEntity t=w.getTileEntity(p);if(t instanceof Storage&&!w.isRemote)for(ItemStack item:((Storage)t).items)spawnAsEntity(w,p,item);super.breakBlock(w,p,s);w.removeTileEntity(p);}
    public static final class Storage extends TileEntity implements ITickable {
        public final NonNullList<ItemStack> items=NonNullList.withSize(10,ItemStack.EMPTY);
        private int timer;
        @Override public void update(){
            if(world.isRemote||++timer%60!=0)return;IBlockState state=world.getBlockState(pos);
            if(state.getBlock() instanceof SculkAltar&&state.getValue(CAN_SPAWN)&&!state.getValue(LOCKED))trySummon();
        }
        public boolean trySummon(){
            if(world.isRemote||!(world.getBlockState(pos).getBlock() instanceof SculkAltar)||world.getBlockState(pos).getValue(LOCKED)||!world.getBlockState(pos).getValue(CAN_SPAWN))return false;
            boolean patience=false,fortitude=false;
            for(ItemStack item:items){
                if(item.isEmpty())return false;
                if(item.getItem()==Content.item("patience_soul")){if(patience)return false;patience=true;}
                else if(item.getItem()==Content.item("fortitude_soul")){if(fortitude)return false;fortitude=true;}
                else if(item.getItem()!=Content.item("shadow_crystal"))return false;
            }
            Overseer boss=new Overseer(world);boss.setPosition(pos.getX()+.5,pos.getY()+3,pos.getZ()+.5);
            if(!world.spawnEntity(boss))return false;
            boss.setAltar(pos);
            for(int i=0;i<items.size();i++)if(items.get(i).getItem()==Content.item("shadow_crystal"))items.set(i,ItemStack.EMPTY);
            changed();world.newExplosion(boss,boss.posX,boss.posY+boss.getEyeHeight(),boss.posZ,7,false,net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(world,boss));return true;
        }
        public void changed(){
            markDirty();IBlockState s=world.getBlockState(pos);boolean has=false;for(ItemStack i:items)has|=!i.isEmpty();
            if(s.getBlock() instanceof SculkAltar){IBlockState next=s.withProperty(HAS_ITEMS,has);world.setBlockState(pos,next,3);world.notifyBlockUpdate(pos,s,next,3);}
        }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound n){super.writeToNBT(n);ItemStackHelper.saveAllItems(n,items);return n;}
        @Override public void readFromNBT(NBTTagCompound n){super.readFromNBT(n);items.clear();ItemStackHelper.loadAllItems(n,items);}
        @Override public NBTTagCompound getUpdateTag(){return writeToNBT(new NBTTagCompound());}
        @Override public SPacketUpdateTileEntity getUpdatePacket(){return new SPacketUpdateTileEntity(pos,0,getUpdateTag());}
        @Override public void onDataPacket(NetworkManager manager,SPacketUpdateTileEntity packet){readFromNBT(packet.getNbtCompound());}
        @Override public boolean shouldRefresh(World w,BlockPos p,IBlockState old,IBlockState next){return old.getBlock()!=next.getBlock();}
    }
}
