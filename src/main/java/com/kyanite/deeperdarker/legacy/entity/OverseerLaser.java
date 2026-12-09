package com.kyanite.deeperdarker.legacy.entity;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.*;
import net.minecraft.util.*;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;

/** Vertical dark fountain rotates at the source's 10 degrees per game tick. */
public final class OverseerLaser extends OverseerAttachment {
    private static final DataParameter<Integer> COUNT=EntityDataManager.createKey(OverseerLaser.class,DataSerializers.VARINT),INDEX=EntityDataManager.createKey(OverseerLaser.class,DataSerializers.VARINT),FADE=EntityDataManager.createKey(OverseerLaser.class,DataSerializers.VARINT);
    private boolean fading;
    public OverseerLaser(World world){super(world);setSize(0,0);ignoreFrustumCheck=true;}
    @Override protected void entityInit(){super.entityInit();dataManager.register(COUNT,1);dataManager.register(INDEX,0);dataManager.register(FADE,20);}
    public void configure(Overseer o,int count,int index){setOwner(o);dataManager.set(COUNT,Math.max(1,count));dataManager.set(INDEX,index);}
    public void fade(){fading=true;}
    public float scale(){return dataManager.get(FADE)/20F;}
    @Override public void onUpdate(){
        super.onUpdate();Overseer o=owner();
        if(!world.isRemote&&o!=null&&!o.ownsLaser(getUniqueID()))fading=true;
        if(!fading&&o!=null){double angle=Math.toRadians(360.0/dataManager.get(COUNT)*dataManager.get(INDEX)+(world.getTotalWorldTime()*10)%360);setPosition(o.posX-Math.sin(angle)*3,o.posY,o.posZ+Math.cos(angle)*3);}
        if(world.isRemote||isDead)return;
        if(fading){dataManager.set(FADE,dataManager.get(FADE)-1);if(dataManager.get(FADE)<=0){setDead();return;}}
        for(Entity e:world.getEntitiesWithinAABBExcludingEntity(this,new AxisAlignedBB(posX-.5,posY-128,posZ-.5,posX+.5,posY+129,posZ+.5)))if(e!=o&&!(e instanceof OverseerAttachment)&&e.isEntityAlive())e.attackEntityFrom(new EntityDamageSourceIndirect("deeperdarker.dark_fountain",this,o).setMagicDamage(),10);
    }
    @Override protected void writeEntityToNBT(NBTTagCompound n){super.writeEntityToNBT(n);n.setInteger("lasers",dataManager.get(COUNT));n.setInteger("laser_index",dataManager.get(INDEX));n.setInteger("despawn_time",dataManager.get(FADE));n.setBoolean("is_despawning",fading);}
    @Override protected void readEntityFromNBT(NBTTagCompound n){super.readEntityFromNBT(n);dataManager.set(COUNT,Math.max(1,n.getInteger("lasers")));dataManager.set(INDEX,n.getInteger("laser_index"));dataManager.set(FADE,n.hasKey("despawn_time")?n.getInteger("despawn_time"):20);fading=n.getBoolean("is_despawning");}
}
