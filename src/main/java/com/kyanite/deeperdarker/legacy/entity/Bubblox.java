package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.Content;
import net.minecraft.entity.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.*;
import net.minecraft.util.*;
import net.minecraft.world.World;

public final class Bubblox extends Entity {
    private static final DataParameter<Byte> SIZE=EntityDataManager.createKey(Bubblox.class,DataSerializers.BYTE);
    public Bubblox(World world){super(world);setNoGravity(true);refreshSize();}
    @Override protected void entityInit(){dataManager.register(SIZE,(byte)0);}
    public int getBubbleSize(){return dataManager.get(SIZE);}
    public void setBubbleSize(int size){dataManager.set(SIZE,(byte)Math.floorMod(size,3));refreshSize();}
    private void refreshSize(){float edge=(getBubbleSize()==0?5:getBubbleSize()==1?8:12)/16F;setSize(edge,edge);}
    @Override public void notifyDataManagerChange(DataParameter<?> key){super.notifyDataManagerChange(key);if(SIZE.equals(key))refreshSize();}
    @Override public void onUpdate(){super.onUpdate();motionX=motionZ=0;motionY=.04;move(MoverType.SELF,0,.04,0);if(collidedVertically&&!world.isRemote)pop();}
    private void pop(){if(isDead)return;SoundEvent sound=Content.SOUNDS.get("entity.bubblox.pop");if(sound!=null)playSound(sound,.65F+.35F*getBubbleSize(),1+(rand.nextFloat()-.5F)*.05F);setDead();}
    @Override public boolean canBeCollidedWith(){return !isDead;}
    @Override public boolean attackEntityFrom(DamageSource source,float amount){if(isEntityInvulnerable(source))return false;if(!world.isRemote)pop();return true;}
    @Override protected void writeEntityToNBT(NBTTagCompound nbt){nbt.setByte("size",(byte)getBubbleSize());}
    @Override protected void readEntityFromNBT(NBTTagCompound nbt){setBubbleSize(nbt.getByte("size"));}
}
