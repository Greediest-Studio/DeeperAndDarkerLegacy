package com.kyanite.deeperdarker.legacy.entity;

import java.util.UUID;
import net.minecraft.entity.*;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.*;
import net.minecraft.util.*;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.*;

/** Telegraphed item use; never spawns real collectible eggs or repair bricks. */
public final class OvercastVesselItem extends Entity {
    private static final DataParameter<ItemStack> ITEM=EntityDataManager.createKey(OvercastVesselItem.class,DataSerializers.ITEM_STACK);
    private UUID owner;private Vec3d target;private int time=30;
    public OvercastVesselItem(World world){super(world);setSize(.25F,.25F);setNoGravity(true);}
    public OvercastVesselItem(World world,ItemStack item,OvercastVessel vessel){this(world);dataManager.set(ITEM,item.copy());owner=vessel.getUniqueID();setPosition(vessel.posX,vessel.posY+vessel.height-height,vessel.posZ);target=new Vec3d(vessel.posX,vessel.posY+vessel.height+.5,vessel.posZ);}
    @Override protected void entityInit(){dataManager.register(ITEM,ItemStack.EMPTY);}
    public ItemStack stack(){return dataManager.get(ITEM);}
    @Override public void onUpdate(){
        super.onUpdate();if(world.isRemote)return;if(stack().isEmpty()){setDead();return;}
        if(target!=null){Vec3d delta=target.subtract(getPositionVector());Vec3d step=delta.normalize().scale(Math.min(.64,delta.length()/8));noClip=true;move(MoverType.SELF,step.x,step.y,step.z);}
        if(--time<=0)use();
    }
    private void use(){
        Entity boss=owner==null?null:((WorldServer)world).getEntityFromUuid(owner);
        if(boss instanceof OvercastVessel&&!boss.isDead){
            String path=stack().getItem().getRegistryName().getPath();
            if(stack().getItem()==Items.BRICK||path.endsWith("_pottery_sherd"))((OvercastVessel)boss).repair();
            else if(stack().getItem()==Items.SPAWN_EGG){
                ResourceLocation mob=net.minecraft.item.ItemMonsterPlacer.getNamedIdFrom(stack());
                Entity spawned=mob==null?null:EntityList.createEntityByIDFromName(mob,world);
                if(spawned instanceof EntityLiving){spawned.setLocationAndAngles(posX,posY,posZ,rand.nextFloat()*360,0);((EntityLiving)spawned).onInitialSpawn(world.getDifficultyForLocation(getPosition()),null);((EntityLiving)spawned).setAttackTarget(((OvercastVessel)boss).getAttackTarget());world.spawnEntity(spawned);}
            }
        }
        ((WorldServer)world).spawnParticle(EnumParticleTypes.SMOKE_LARGE,posX,posY,posZ,5,.3,.2,.3,0);
        ((WorldServer)world).spawnParticle(EnumParticleTypes.ITEM_CRACK,posX,posY,posZ,8,.1,.1,.1,.15,net.minecraft.item.Item.getIdFromItem(stack().getItem()),stack().getMetadata());setDead();
    }
    @Override public boolean attackEntityFrom(DamageSource source,float damage){return false;}
    @Override public Entity changeDimension(int dimension){return this;}
    @Override public Entity changeDimension(int dimension,net.minecraftforge.common.util.ITeleporter teleporter){return this;}
    @Override protected void writeEntityToNBT(NBTTagCompound n){n.setInteger("time_to_use",time);n.setTag("item_stack",stack().writeToNBT(new NBTTagCompound()));if(owner!=null)n.setUniqueId("golem",owner);if(target!=null){n.setDouble("target_x",target.x);n.setDouble("target_y",target.y);n.setDouble("target_z",target.z);}}
    @Override protected void readEntityFromNBT(NBTTagCompound n){time=n.hasKey("time_to_use")?n.getInteger("time_to_use"):30;dataManager.set(ITEM,new ItemStack(n.getCompoundTag("item_stack")));owner=n.hasUniqueId("golem")?n.getUniqueId("golem"):null;target=n.hasKey("target_x")?new Vec3d(n.getDouble("target_x"),n.getDouble("target_y"),n.getDouble("target_z")):null;}
}
