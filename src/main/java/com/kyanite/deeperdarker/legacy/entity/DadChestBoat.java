package com.kyanite.deeperdarker.legacy.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.items.*;
import net.minecraftforge.items.wrapper.InvWrapper;

public final class DadChestBoat extends DadBoat implements IInventory {
    private final NonNullList<ItemStack> cargo=NonNullList.withSize(27,ItemStack.EMPTY);
    private final IItemHandler handler=new InvWrapper(this);
    private boolean transferring;
    public DadChestBoat(World world){super(world);}
    @Override public boolean hasChest(){return true;}
    @Override protected boolean canFitPassenger(Entity passenger){return getPassengers().isEmpty();}
    @Override public boolean processInitialInteract(EntityPlayer player,EnumHand hand){
        if(player.isSneaking()||!canFitPassenger(player)){if(!world.isRemote&&isUsableByPlayer(player))player.displayGUIChest(this);return true;}return super.processInitialInteract(player,hand);
    }
    @Override public void setDead(){if(!world.isRemote&&!isDead&&!transferring&&cargo!=null){InventoryHelper.dropInventoryItems(world,this,this);cargo.clear();}super.setDead();}
    @Override public Entity changeDimension(int dimension,ITeleporter teleporter){transferring=true;try{return super.changeDimension(dimension,teleporter);}finally{transferring=false;}}
    @Override protected void writeEntityToNBT(NBTTagCompound n){super.writeEntityToNBT(n);ItemStackHelper.saveAllItems(n,cargo);}
    @Override protected void readEntityFromNBT(NBTTagCompound n){super.readEntityFromNBT(n);cargo.clear();ItemStackHelper.loadAllItems(n,cargo);}
    @Override public int getSizeInventory(){return cargo.size();}
    @Override public boolean isEmpty(){for(ItemStack item:cargo)if(!item.isEmpty())return false;return true;}
    @Override public ItemStack getStackInSlot(int slot){return cargo.get(slot);}
    @Override public ItemStack decrStackSize(int slot,int amount){return ItemStackHelper.getAndSplit(cargo,slot,amount);}
    @Override public ItemStack removeStackFromSlot(int slot){return ItemStackHelper.getAndRemove(cargo,slot);}
    @Override public void setInventorySlotContents(int slot,ItemStack stack){cargo.set(slot,stack);if(stack.getCount()>64)stack.setCount(64);}
    @Override public int getInventoryStackLimit(){return 64;}
    @Override public boolean isUsableByPlayer(EntityPlayer player){return !isDead&&player.world==world&&player.getDistanceSq(this)<=64;}
    @Override public boolean isItemValidForSlot(int slot,ItemStack stack){return true;}
    @Override public void clear(){cargo.clear();}
    @Override public void markDirty(){}
    @Override public void openInventory(EntityPlayer player){}
    @Override public void closeInventory(EntityPlayer player){}
    @Override public int getField(int id){return 0;}
    @Override public void setField(int id,int value){}
    @Override public int getFieldCount(){return 0;}
    @Override public boolean hasCapability(Capability<?> cap,EnumFacing side){return cap==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY||super.hasCapability(cap,side);}
    @Override public <T>T getCapability(Capability<T> cap,EnumFacing side){return cap==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY?CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(handler):super.getCapability(cap,side);}
}
