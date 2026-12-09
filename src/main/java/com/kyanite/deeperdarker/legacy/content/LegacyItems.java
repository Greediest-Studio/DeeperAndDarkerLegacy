package com.kyanite.deeperdarker.legacy.content;

import com.google.gson.JsonObject;
import com.google.common.collect.*;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.EnumHelper;

public final class LegacyItems {
    private static final Map<String,Item.ToolMaterial> TOOLS=new HashMap<>();
    private static final Map<String,ItemArmor.ArmorMaterial> ARMOR=new HashMap<>();
    static {
        tool("lead",2,250,6,2,14);tool("radioactive",3,1661,8,4,11);tool("resonarium",3,1193,8,3,15);tool("warden",5,2519,10,5,18);tool("guardian",6,11508,11,7,22);
        armor("lead",15,new int[]{2,5,6,2},9,0);armor("radioactive",36,new int[]{3,6,8,3},11,2);
        armor("resonarium",30,new int[]{2,6,7,3},10,1);armor("warden",40,new int[]{4,7,9,4},18,4);armor("guardian",100,new int[]{4,7,9,4},22,6);
    }
    private static void tool(String n,int l,int d,float s,float a,int e){TOOLS.put(n,EnumHelper.addToolMaterial("DADL_"+n,l,d,s,a,e));}
    private static void armor(String n,int d,int[] p,int e,float t){ARMOR.put(n,EnumHelper.addArmorMaterial("DADL_"+n,"deeperdarker:"+n,d,p,e,SoundEvents.ITEM_ARMOR_EQUIP_IRON,t));}
    private LegacyItems() { }
    public static Item create(JsonObject d) {
        String name=d.get("id").getAsString(),base=d.get("base").getAsString(),tier=name.split("_")[0];
        Item.ToolMaterial material=TOOLS.get(tier);Item item;
        switch(base) {
            case "DDBoatItem":item=new BoatItem(name);break;
            case "SculkTransmitterItem":item=new SculkTransmitter();break;
            case "BucketItem":item=new ItemBucket(Content.block("acid")).setContainerItem(Items.BUCKET);break;
            case "SonorousStaffItem":item=new SonorousStaff();break;
            case "PatienceSoulItem":case "FortitudeSoulItem":case "CorruptionSoulItem":case "PuritySoulItem":case "VirtueSoulItem":item=new SoulItem(Content.block(name+"_fire"));break;
            case "SpawnEggItem":item=new SpawnEgg(d);break;
            case "SwordItem":item=new ItemSword(material);break;
            case "PickaxeItem":item=new Pickaxe(material);break;
            case "ShovelItem":item=new ItemSpade(material);break;
            case "AxeItem":item=new Axe(material,tier);break;
            case "HoeItem":item=new ItemHoe(material);break;
            case "ArmorItem":case "WardenArmorItem":case "ResonariumArmorItem":item=new Armor(ARMOR.get(tier),slot(name),tier);break;
            case "SoulElytraItem":item=new SoulElytra();break;
            case "OthersideFireStrikerItem":item=new Striker();break;
            case "StandingAndWallBlockItem":item=name.equals("shattered_head")?new ShatteredHead.HeadItem():new UtilityBlocks.TorchItem();break;
            case "SignItem":case "HangingSignItem":item=new ItemBlock(Content.block(name));break;
            case "IceLilyItem":case "LilyFlowerItem":item=new ItemBlock(Content.block(name));break;
            case "ItemNameBlockItem":item=new ItemSeeds(Content.block(name.equals("bloom_berries")?"glowing_vines":"sculk_berry"),Content.block("echo_farmland"));break;
            default:
                item=SourceData.integer(d,"nutrition",0)>0?new ItemFood(SourceData.integer(d,"nutrition",0),SourceData.number(d,"saturation",.6F),false):new Simple(d);
        }
        if(d.has("stack"))item.setMaxStackSize(SourceData.integer(d,"stack",64));
        if(d.has("durability")) { item.setMaxDamage(SourceData.integer(d,"durability",0));item.setMaxStackSize(1); }
        return item;
    }
    private static EntityEquipmentSlot slot(String name) { return name.endsWith("helmet")?EntityEquipmentSlot.HEAD:name.endsWith("chestplate")?EntityEquipmentSlot.CHEST:name.endsWith("leggings")?EntityEquipmentSlot.LEGS:EntityEquipmentSlot.FEET; }
    static class Pickaxe extends ItemPickaxe { Pickaxe(ToolMaterial m){super(m);} }
    static class SoulItem extends ItemBlock {
        SoulItem(Block block){super(block);}
        @Override public String getTranslationKey(){return "item.deeperdarker."+getRegistryName().getPath();}
        @Override public String getTranslationKey(ItemStack stack){return getTranslationKey();}
    }
    static class Axe extends ItemAxe { Axe(ToolMaterial m,String tier){super(m,tier.equals("lead")?6:5,tier.equals("lead")?-3.1F:-3F);attackDamage=m.getAttackDamage()+(tier.equals("lead")?6:5);} }
    static class Simple extends Item {
        final JsonObject definition;
        Simple(JsonObject d){definition=d;}
        @Override public EnumRarity getRarity(ItemStack stack){return EnumRarity.valueOf(SourceData.text(definition,"rarity","COMMON"));}
    }
    static class Armor extends ItemArmor {
        final String tier;
        Armor(ArmorMaterial material,EntityEquipmentSlot slot,String tier){super(material,0,slot);this.tier=tier;}
        @Override public String getArmorTexture(ItemStack stack,Entity entity,EntityEquipmentSlot slot,String type){return "deeperdarker:textures/models/armor/"+tier+"_layer_"+(slot==EntityEquipmentSlot.LEGS?2:1)+".png";}
        @Override public void onArmorTick(World world,EntityPlayer player,ItemStack stack){
            if(!world.isRemote&&armorType==EntityEquipmentSlot.HEAD&&(tier.equals("warden")||tier.equals("guardian"))) {
                player.removePotionEffect(MobEffects.BLINDNESS);
                net.minecraft.potion.Potion dark=net.minecraftforge.fml.common.registry.ForgeRegistries.POTIONS.getValue(new ResourceLocation("farmers_future_delight","darkness"));
                if(dark!=null)player.removePotionEffect(dark);
            }
        }
        @Override public Multimap<String,AttributeModifier> getItemAttributeModifiers(EntityEquipmentSlot slot){
            Multimap<String,AttributeModifier> result=HashMultimap.create(super.getItemAttributeModifiers(slot));
            if(slot==armorType){
                float resistance=tier.equals("radioactive")?1F:tier.equals("warden")?.1F:tier.equals("guardian")?.2F:0;
                if(resistance>0)result.put(SharedMonsterAttributes.KNOCKBACK_RESISTANCE.getName(),new AttributeModifier(UUID.nameUUIDFromBytes(("dadl.resistance."+slot).getBytes(java.nio.charset.StandardCharsets.UTF_8)),"DAD armor resistance",resistance,0));
                if(slot==EntityEquipmentSlot.LEGS&&(tier.equals("warden")||tier.equals("guardian")))result.put(SharedMonsterAttributes.MOVEMENT_SPEED.getName(),new AttributeModifier(UUID.fromString("7320e922-1bd6-4626-857d-d2f210c6c01f"),"DAD leggings speed",.02,0));
            }
            return result;
        }
    }
    static class Striker extends ItemFlintAndSteel {
        @Override public EnumActionResult onItemUse(EntityPlayer player,World world,BlockPos pos,EnumHand hand,EnumFacing face,float x,float y,float z){
            BlockPos target=pos.offset(face);ItemStack stack=player.getHeldItem(hand);
            if(!player.canPlayerEdit(target,face,stack))return EnumActionResult.FAIL;
            if(sculk.core.api.SculkPortalActivators.activate(world,target,player,stack))return EnumActionResult.SUCCESS;
            if(!world.isAirBlock(target))return EnumActionResult.FAIL;
            if(!world.isRemote){world.setBlockState(target,Content.block("sculk_fire").getDefaultState(),3);if(!player.capabilities.isCreativeMode)stack.damageItem(1,player);}
            world.playSound(player,target,SoundEvents.ITEM_FLINTANDSTEEL_USE,SoundCategory.BLOCKS,1,world.rand.nextFloat()*.4F+.8F);
            return EnumActionResult.SUCCESS;
        }
    }
}
