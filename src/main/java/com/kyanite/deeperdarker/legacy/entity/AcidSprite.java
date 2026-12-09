package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.*;
import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.village.*;
import net.minecraft.world.World;

/** Source merchant: only a fully protected player can trade; offers persist per entity. */
public final class AcidSprite extends DadCreature implements IMerchant {
    private EntityPlayer customer;
    private MerchantRecipeList offers;
    public AcidSprite(World world){super(world);setSize(.5F,.6F);}
    @Override protected void applyEntityAttributes(){super.applyEntityAttributes();attributes(5,1,.5);}
    public boolean friendly(EntityPlayer player){
        if(player.capabilities.isCreativeMode)return true;
        for(ItemStack armor:player.getArmorInventoryList())if(!LegacyRecipes.isInTag(armor,"deeperdarker:allows_acid_sprite_trades"))return false;
        return true;
    }
    @Override protected void initEntityAI(){
        tasks.addTask(0,new EntityAISwimming(this));
        tasks.addTask(1,new EntityAIBase(){
            {setMutexBits(7);}
            @Override public boolean shouldExecute(){return customer!=null&&customer.isEntityAlive()&&getDistanceSq(customer)<16&&customer.openContainer instanceof net.minecraft.inventory.ContainerMerchant;}
            @Override public void startExecuting(){getNavigator().clearPath();}
            @Override public void updateTask(){getLookHelper().setLookPositionWithEntity(customer,30,30);}
            @Override public void resetTask(){customer=null;}
        });
        tasks.addTask(2,new EntityAILeapAtTarget(this,.5F));tasks.addTask(3,new EntityAIAttackMelee(this,1.2,true));
        tasks.addTask(4,new EntityAIWanderAvoidWater(this,.9));tasks.addTask(5,new EntityAIWatchClosest(this,EntityPlayer.class,5));tasks.addTask(6,new EntityAILookIdle(this));
        targetTasks.addTask(1,new EntityAINearestAttackableTarget<EntityPlayer>(this,EntityPlayer.class,10,true,false,p->p!=null&&!friendly(p)));
        targetTasks.addTask(2,new EntityAIHurtByTarget(this,false));
    }
    @Override public void onLivingUpdate(){
        super.onLivingUpdate();if(world.isRemote)return;
        if(isWet())attackEntityFrom(DamageSource.DROWN,1);
        if(!hasCustomName()&&world.getBlockState(getPosition()).getBlock()==Content.block("acid")){
            Bubblox bubble=new Bubblox(world);bubble.copyLocationAndAnglesFrom(this);bubble.setBubbleSize(rand.nextInt(3));
            if(world.spawnEntity(bubble))setDead();
        }
        if(getAttackTarget() instanceof EntityPlayer&&friendly((EntityPlayer)getAttackTarget()))setAttackTarget(null);
    }
    @Override public boolean processInteract(EntityPlayer player,EnumHand hand){
        if(isEntityAlive()&&customer==null&&friendly(player)&&!(player.getHeldItem(hand).getItem() instanceof SpawnEgg)){
            if(!world.isRemote){customer=player;player.displayVillagerTradeGui(this);}return true;
        }return super.processInteract(player,hand);
    }
    @Override public void setCustomer(EntityPlayer player){customer=player==null||friendly(player)?player:null;}
    @Override public EntityPlayer getCustomer(){return customer;}
    @Override public MerchantRecipeList getRecipes(EntityPlayer player){
        if(offers==null){
            offers=new MerchantRecipeList();List<MerchantRecipe> common=new ArrayList<>();
            common.add(trade(new ItemStack(Items.QUARTZ,8),ItemStack.EMPTY,new ItemStack(Content.item("fizz")),5));
            common.add(trade(new ItemStack(Items.SHULKER_SHELL,4),ItemStack.EMPTY,new ItemStack(Content.item("shadow_crystal")),5));
            common.add(trade(new ItemStack(Items.BONE,6),ItemStack.EMPTY,new ItemStack(Content.item("sculk_bone")),3));
            ItemStack echo=ModernRegistry.stack("minecraft:echo_shard",1);
            if(!echo.isEmpty())common.add(trade(new ItemStack(Content.item("radioactive_ingot"),2),ItemStack.EMPTY,echo,3));
            Collections.shuffle(common,rand);offers.addAll(common.subList(0,Math.min(2,common.size())));
            for(String soul:new String[]{"patience_soul","fortitude_soul","corruption_soul"})offers.add(trade(new ItemStack(Content.item(soul)),new ItemStack(Content.item("soul_crystal"),2),new ItemStack(Content.item("shield_augment")),5));
        }return offers;
    }
    private static MerchantRecipe trade(ItemStack a,ItemStack b,ItemStack out,int limit){return new MerchantRecipe(a,b,out,0,limit);}
    @Override public void setRecipes(MerchantRecipeList recipes){offers=recipes;}
    @Override public void useRecipe(MerchantRecipe recipe){recipe.incrementToolUses();}
    @Override public void verifySellingItem(ItemStack stack){}
    @Override public World getWorld(){return world;}
    @Override public BlockPos getPos(){return getPosition();}
    @Override public void setDead(){customer=null;super.setDead();}
    @Override protected SoundEvent getAmbientSound(){return Content.SOUNDS.get("entity.acid_sprite.ambient");}
    @Override public void writeEntityToNBT(NBTTagCompound tag){super.writeEntityToNBT(tag);tag.setTag("Offers",getRecipes(null).getRecipiesAsTags());}
    @Override public void readEntityFromNBT(NBTTagCompound tag){super.readEntityFromNBT(tag);if(tag.hasKey("Offers",10))offers=new MerchantRecipeList(tag.getCompoundTag("Offers"));}
}
