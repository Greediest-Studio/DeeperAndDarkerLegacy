package com.kyanite.deeperdarker.legacy.entity;

import java.util.UUID;
import com.kyanite.deeperdarker.legacy.content.Effects;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

public class OvercastPot extends DadCreature {
    private UUID owner;
    public OvercastPot(World w){super(w);setSize(.85F,1.2F);}
    @Override protected void initEntityAI(){
        tasks.addTask(0,new EntityAISwimming(this));tasks.addTask(1,new EntityAILeapAtTarget(this,.4F));tasks.addTask(2,new EntityAIAttackMelee(this,1.1,true));
        tasks.addTask(3,new EntityAIWanderAvoidWater(this,.9));tasks.addTask(4,new EntityAIWander(this,.7));tasks.addTask(5,new EntityAIWatchClosest(this,EntityPlayer.class,5));tasks.addTask(6,new EntityAILookIdle(this));
        targetTasks.addTask(1,new EntityAINearestAttackableTarget<>(this,EntityPlayer.class,true));targetTasks.addTask(2,new EntityAIHurtByTarget(this,false));
    }
    @Override protected void applyEntityAttributes(){super.applyEntityAttributes();attributes(this instanceof Potty?190:this instanceof Potter?210:200,22,.3);}
    @Override public boolean attackEntityAsMob(Entity e){boolean hit=super.attackEntityAsMob(e);if(hit&&e instanceof EntityLivingBase)((EntityLivingBase)e).addPotionEffect(new PotionEffect(Effects.HEMOPHILIA,200));return hit;}
    @Override public boolean attackEntityFrom(DamageSource source,float amount){Entity attacker=source.getTrueSource();if(attacker instanceof EntityLivingBase&&((EntityLivingBase)attacker).getHeldItemMainhand().getItem() instanceof ItemPickaxe)amount*=2.5F;return super.attackEntityFrom(source,amount);}
    public void setOwner(UUID id){owner=id;}
    public UUID getOwner(){return owner;}
    @Override public Entity changeDimension(int dimension,net.minecraftforge.common.util.ITeleporter teleporter){return owner==null?super.changeDimension(dimension,teleporter):this;}
    @Override public void writeEntityToNBT(NBTTagCompound n){super.writeEntityToNBT(n);if(owner!=null)n.setUniqueId("owner",owner);}
    @Override public void readEntityFromNBT(NBTTagCompound n){super.readEntityFromNBT(n);owner=n.hasUniqueId("owner")?n.getUniqueId("owner"):null;}
    public static final class Potty extends OvercastPot {public Potty(World w){super(w);setSize(.85F,1.875F);}}
    public static final class Potter extends OvercastPot {public Potter(World w){super(w);setSize(1.3F,1.2F);}}
}
