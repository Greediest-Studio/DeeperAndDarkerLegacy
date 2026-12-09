package com.kyanite.deeperdarker.legacy.entity;

import java.util.*;
import com.kyanite.deeperdarker.legacy.content.*;
import net.minecraft.enchantment.*;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

public final class SculkSnapper extends EntityTameable implements AnimatedCreature {
    private int attackTick=Integer.MIN_VALUE,droppedBooks;
    public SculkSnapper(World world){super(world);setSize(.65F,.65F);}
    @Override protected void initEntityAI(){
        aiSit=new EntityAISit(this);
        tasks.addTask(0,new EntityAISwimming(this));tasks.addTask(1,aiSit);
        tasks.addTask(2,new EntityAIAttackMelee(this,1.1,true));
        tasks.addTask(3,new EntityAIFollowOwner(this,.9,8,2));
        tasks.addTask(4,new EntityAIWanderAvoidWater(this,1));tasks.addTask(5,new EntityAIWander(this,.5));
        tasks.addTask(6,new EntityAIWatchClosest(this,EntityPlayer.class,7));tasks.addTask(7,new EntityAILookIdle(this));
        targetTasks.addTask(1,new EntityAIOwnerHurtByTarget(this));targetTasks.addTask(2,new EntityAIOwnerHurtTarget(this));
        targetTasks.addTask(3,new EntityAIHurtByTarget(this,true));
        targetTasks.addTask(4,new EntityAINearestAttackableTarget<EntityPlayer>(this,EntityPlayer.class,10,true,false,p->!isTamed()));
    }
    @Override protected void applyEntityAttributes(){
        super.applyEntityAttributes();getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(3);
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(12);getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(.3);
    }
    @Override public boolean attackEntityAsMob(Entity target){
        world.setEntityState(this,(byte)4);SoundEvent sound=Content.SOUNDS.get("entity.snapper.bite");if(sound!=null)playSound(sound,1,1);
        boolean hit=target.attackEntityFrom(DamageSource.causeMobDamage(this),(float)getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue());
        if(hit)applyEnchantments(this,target);return hit;
    }
    @Override public boolean attackEntityFrom(DamageSource source,float amount){
        if(isEntityInvulnerable(source))return false;if(!world.isRemote){aiSit.setSitting(false);setSitting(false);}return super.attackEntityFrom(source,amount);
    }
    @Override public void setTamed(boolean value){super.setTamed(value);getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(value?16:12);if(value)setHealth(16);}
    @Override public boolean isBreedingItem(ItemStack stack){ItemStack netherite=ModernRegistry.stack("minecraft:netherite_chestplate",1);return !stack.isEmpty()&&!netherite.isEmpty()&&stack.getItem()==netherite.getItem()&&stack.isItemEnchanted();}
    @Override public EntityAgeable createChild(EntityAgeable other){return null;}
    @Override public boolean processInteract(EntityPlayer player,EnumHand hand){
        ItemStack held=player.getHeldItem(hand);
        if(!isTamed()&&isBreedingItem(held)){
            if(!world.isRemote){if(!player.capabilities.isCreativeMode)held.shrink(1);setTamedBy(player);setAttackTarget(null);world.setEntityState(this,(byte)7);}return true;
        }
        if(isTamed()){
            if(held.isItemEnchanted()&&getHealth()<getMaxHealth()){
                if(!world.isRemote){if(!player.capabilities.isCreativeMode)held.shrink(1);heal(getMaxHealth());}return true;
            }
            if(isOwner(player)){
                if(!world.isRemote){boolean sit=!isSitting();aiSit.setSitting(sit);setSitting(sit);isJumping=false;getNavigator().clearPath();setAttackTarget(null);}return true;
            }
        }
        return false;
    }
    @Override public void onLivingUpdate(){
        super.onLivingUpdate();
        int limit=com.kyanite.deeperdarker.legacy.LegacyConfig.snapperDropLimit;
        if(world.isRemote||!isTamed()||getOwner()==null||getDistanceSq(getOwner())>=25||limit>=0&&droppedBooks>=limit||rand.nextFloat()>=.0003F)return;
        List<Enchantment> candidates=new ArrayList<>();for(Enchantment enchant:ForgeRegistries.ENCHANTMENTS)if(!enchant.isCurse())candidates.add(enchant);
        if(candidates.isEmpty())return;
        Enchantment first=candidates.remove(rand.nextInt(candidates.size()));
        ItemStack book=ItemEnchantedBook.getEnchantedItemStack(new EnchantmentData(first,1+rand.nextInt(first.getMaxLevel())));
        if(!candidates.isEmpty()&&rand.nextFloat()<.2F){Enchantment second=candidates.get(rand.nextInt(candidates.size()));ItemEnchantedBook.addEnchantment(book,new EnchantmentData(second,1+rand.nextInt(1+rand.nextInt(second.getMaxLevel()))));}
        entityDropItem(book,0);droppedBooks++;
    }
    @Override protected SoundEvent getAmbientSound(){return Content.SOUNDS.get("entity.snapper.ambient");}
    @Override protected SoundEvent getHurtSound(DamageSource source){return Content.SOUNDS.get("entity.snapper.hurt");}
    @Override protected ResourceLocation getLootTable(){return Content.id("entities/sculk_snapper");}
    @Override public void handleStatusUpdate(byte status){if(status==4)attackTick=ticksExisted;else super.handleStatusUpdate(status);}
    @Override public float attackAge(float age){return attackTick==Integer.MIN_VALUE?Float.POSITIVE_INFINITY:(age-attackTick)/20F;}
    @Override public void writeEntityToNBT(NBTTagCompound nbt){super.writeEntityToNBT(nbt);nbt.setInteger("DroppedBooks",droppedBooks);}
    @Override public void readEntityFromNBT(NBTTagCompound nbt){super.readEntityFromNBT(nbt);setGrowingAge(Math.max(0,getGrowingAge()));droppedBooks=Math.max(0,nbt.getInteger("DroppedBooks"));}
}
