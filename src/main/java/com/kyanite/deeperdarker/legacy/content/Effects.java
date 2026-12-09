package com.kyanite.deeperdarker.legacy.content;

import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.*;
import net.minecraft.potion.*;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.brewing.*;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

@Mod.EventBusSubscriber(modid="deeperdarker")
public final class Effects {
    public static final Potion AFFINITY=new Effect(false,0x00ffd0,"sculk_affinity"),HEMOPHILIA=new Effect(true,0x63030a,"hemophilia");
    public static final Potion CORRUPTION=new Conversion(false),PURITY=new Conversion(true);
    private static final Map<String,PotionType> TYPES=new LinkedHashMap<>();
    @SubscribeEvent public static void effects(RegistryEvent.Register<Potion> e){e.getRegistry().registerAll(AFFINITY,HEMOPHILIA,CORRUPTION,PURITY);}
    @SubscribeEvent public static void potions(RegistryEvent.Register<PotionType> e){
        type(e,"sculk_affinity",new PotionEffect(AFFINITY,3600));type(e,"long_sculk_affinity",new PotionEffect(AFFINITY,9600));type(e,"fizzy");type(e,"corruption",new PotionEffect(CORRUPTION,1));type(e,"purity",new PotionEffect(PURITY,1));
    }
    private static void type(RegistryEvent.Register<PotionType> e,String name,PotionEffect... effects){PotionType type=new PotionType(name,effects).setRegistryName(Content.id(name));TYPES.put(name,type);e.getRegistry().register(type);}
    public static void init(){
        brew(PotionTypes.AWKWARD,Content.item("soul_crystal"),TYPES.get("sculk_affinity"));brew(PotionTypes.INVISIBILITY,Content.item("soul_dust"),TYPES.get("sculk_affinity"));
        brew(TYPES.get("sculk_affinity"),Items.REDSTONE,TYPES.get("long_sculk_affinity"));brew(PotionTypes.LONG_INVISIBILITY,Content.item("soul_dust"),TYPES.get("long_sculk_affinity"));
        brew(PotionTypes.WATER,Content.item("fizz"),TYPES.get("fizzy"));brew(TYPES.get("fizzy"),Content.item("corruption_soul"),TYPES.get("corruption"));brew(TYPES.get("corruption"),Items.FERMENTED_SPIDER_EYE,TYPES.get("purity"));
    }
    private static void brew(PotionType from,Item ingredient,PotionType to){BrewingRecipeRegistry.addRecipe(new IBrewingRecipe(){
        @Override public boolean isInput(ItemStack stack){return !stack.isEmpty()&&stack.getItem() instanceof ItemPotion&&PotionUtils.getPotionFromItem(stack)==from;}
        @Override public boolean isIngredient(ItemStack stack){return !stack.isEmpty()&&stack.getItem()==ingredient;}
        @Override public ItemStack getOutput(ItemStack in,ItemStack reagent){if(!isInput(in)||!isIngredient(reagent))return ItemStack.EMPTY;ItemStack out=in.copy();out.setCount(1);return PotionUtils.addPotionToItemStack(out,to);}
    });}
    /** Hook retains the gamerule and other regeneration sources, including healing potions. */
    public static boolean naturalRegeneration(boolean enabled,EntityPlayer player){return enabled&&!player.isPotionActive(HEMOPHILIA);}
    public static boolean allowsVibration(Entity entity){return !(entity instanceof EntityLivingBase)||!((EntityLivingBase)entity).isPotionActive(AFFINITY);}
    public static boolean isSculk(Entity entity){ResourceLocation id=EntityList.getKey(entity);return id!=null&&id.getNamespace().equals("deeperdarker");}
    private static class Effect extends Potion {
        Effect(boolean bad,int color,String name){super(bad,color);setRegistryName(Content.id(name));setPotionName("effect.deeperdarker."+name);}
    }
    private static final class Conversion extends Effect {
        final boolean purity;
        Conversion(boolean purity){super(!purity,purity?0x42cf67:0x0d031a,purity?"purity":"corruption");this.purity=purity;}
        @Override public boolean isInstant(){return true;}
        @Override public boolean isReady(int ticks,int amplifier){return true;}
        @Override public void performEffect(EntityLivingBase e,int amplifier){convert(e);}
        @Override public void affectEntity(Entity source,Entity indirect,EntityLivingBase e,int amplifier,double health){convert(e);}
        private void convert(EntityLivingBase entity){
            if(entity.world.isRemote)return;
            if(convertMob(entity,purity))return;
            Potion darkness=ForgeRegistries.POTIONS.getValue(new ResourceLocation("farmers_future_delight","darkness"));
            if(purity){
                if(isSculk(entity)){
                    boolean resistant=tagged(entity,"purity_resistant");
                    if(!resistant)entity.addPotionEffect(new PotionEffect(MobEffects.WITHER,100));
                    MobEffects.INSTANT_DAMAGE.affectEntity(null,null,entity,resistant?0:8,1);
                }else{if(darkness!=null)entity.removePotionEffect(darkness);entity.removePotionEffect(MobEffects.WITHER);}
            }else if(isSculk(entity))entity.addPotionEffect(new PotionEffect(MobEffects.REGENERATION,260,1));
            else{if(darkness!=null)entity.addPotionEffect(new PotionEffect(darkness,260));entity.addPotionEffect(new PotionEffect(MobEffects.WITHER,100));}
        }
    }
    public static boolean tagged(Entity entity,String tag){
        ResourceLocation id=EntityList.getKey(entity);com.google.gson.JsonObject data=SourceData.DATA.getAsJsonObject("deeperdarker/tags/entity_types/"+tag+".json");
        if(data==null||id==null)return false;for(com.google.gson.JsonElement v:data.getAsJsonArray("values"))if(v.isJsonPrimitive()&&id.toString().equals(v.getAsString()))return true;return false;
    }
    private static boolean convertMob(EntityLivingBase source,boolean purity){
        ResourceLocation id=EntityList.getKey(source);if(id==null||!(source instanceof EntityLiving))return false;
        if(purity&&source instanceof com.kyanite.deeperdarker.legacy.entity.Overseer){
            com.kyanite.deeperdarker.legacy.entity.Floater head=com.kyanite.deeperdarker.legacy.entity.Floater.generate(source.world,com.kyanite.deeperdarker.legacy.LegacyConfig.millipedeSize,source.posX,source.posY,source.posZ,true);
            if(head!=null){source.setDead();return true;}return false;
        }
        String[] vanilla={"minecraft:zombie","minecraft:slime","minecraft:vex"},sculk={"deeperdarker:shattered","deeperdarker:sludge","deeperdarker:floater"};
        for(int i=0;i<vanilla.length;i++)if(id.toString().equals((purity?sculk:vanilla)[i])){
            Entity result=EntityList.createEntityByIDFromName(new ResourceLocation((purity?vanilla:sculk)[i]),source.world);
            if(!(result instanceof EntityLiving))return false;EntityLiving mob=(EntityLiving)result,old=(EntityLiving)source;
            mob.copyLocationAndAnglesFrom(source);mob.setNoAI(old.isAIDisabled());mob.setCanPickUpLoot(old.canPickUpLoot());mob.setCustomNameTag(old.getCustomNameTag());mob.setAlwaysRenderNameTag(old.getAlwaysRenderNameTag());
            if(old.isNoDespawnRequired())mob.enablePersistence();
            for(EntityEquipmentSlot slot:EntityEquipmentSlot.values())mob.setItemStackToSlot(slot,old.getItemStackFromSlot(slot).copy());
            if(old instanceof net.minecraft.entity.monster.EntitySlime&&mob instanceof net.minecraft.entity.monster.EntitySlime)try{
                java.lang.reflect.Method size=net.minecraftforge.fml.common.ObfuscationReflectionHelper.findMethod(net.minecraft.entity.monster.EntitySlime.class,"func_70799_a",void.class,int.class,boolean.class);
                size.invoke(mob,((net.minecraft.entity.monster.EntitySlime)old).getSlimeSize(),true);
            }catch(ReflectiveOperationException failure){throw new IllegalStateException("Cannot preserve converted slime size",failure);}
            if(!source.world.spawnEntity(mob))return false;
            for(EntityEquipmentSlot slot:EntityEquipmentSlot.values())old.setItemStackToSlot(slot,ItemStack.EMPTY);old.setDead();return true;
        }
        return false;
    }
}
