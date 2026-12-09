package com.kyanite.deeperdarker.legacy.entity;

import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.*;
import net.minecraft.world.*;

/** UUID persistence and network entity ID are separate, allowing late owner chunk loads. */
public abstract class OverseerAttachment extends Entity {
    private static final DataParameter<Integer> OWNER=EntityDataManager.createKey(OverseerAttachment.class,DataSerializers.VARINT);
    protected UUID ownerUUID;private int missingTicks;
    protected OverseerAttachment(World world){super(world);setNoGravity(true);}
    @Override protected void entityInit(){dataManager.register(OWNER,-1);}
    public void setOwner(Overseer owner){ownerUUID=owner.getUniqueID();dataManager.set(OWNER,owner.getEntityId());}
    public Overseer owner(){
        Entity e=world.isRemote?world.getEntityByID(dataManager.get(OWNER)):ownerUUID==null?null:((WorldServer)world).getEntityFromUuid(ownerUUID);
        if(e instanceof Overseer){if(!world.isRemote)dataManager.set(OWNER,e.getEntityId());return (Overseer)e;}return null;
    }
    @Override public void onUpdate(){super.onUpdate();if(!world.isRemote&&ownerUUID!=null){Overseer o=owner();if(o==null){if(++missingTicks>200)setDead();}else{missingTicks=0;if(o.isDead)setDead();}}}
    @Override public Entity changeDimension(int dimension){return this;}
    @Override public Entity changeDimension(int dimension,net.minecraftforge.common.util.ITeleporter teleporter){return this;}
    @Override protected void writeEntityToNBT(NBTTagCompound n){if(ownerUUID!=null)n.setUniqueId("owner",ownerUUID);}
    @Override protected void readEntityFromNBT(NBTTagCompound n){ownerUUID=n.hasUniqueId("owner")?n.getUniqueId("owner"):null;}
}
