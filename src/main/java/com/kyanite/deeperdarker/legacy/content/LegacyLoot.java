package com.kyanite.deeperdarker.legacy.content;

import com.google.gson.*;
import java.util.*;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.*;
import net.minecraft.entity.*;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.potion.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.*;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

/** Runtime ID resolution retains FFD AUTO providers and optional-material fallbacks. */
@Mod.EventBusSubscriber(modid="deeperdarker")
public final class LegacyLoot {
    private static final Map<ResourceLocation,JsonObject> TABLES=new LinkedHashMap<>();
    public static void init(){
        for(Map.Entry<String,JsonElement> e:SourceData.DATA.entrySet())if(e.getKey().startsWith("deeperdarker/loot_tables/")){
            ResourceLocation id=Content.id(e.getKey().substring("deeperdarker/loot_tables/".length(),e.getKey().length()-5));TABLES.put(id,e.getValue().getAsJsonObject());LootTableList.register(id);
        }
    }
    @SubscribeEvent public static void load(LootTableLoadEvent event){
        JsonObject table=TABLES.get(event.getName());if(table==null)return;
        event.setTable(new LootTable(new LootPool[0]){
            @Override public List<ItemStack> generateLootForPools(Random random,LootContext loot){
                Context c=new Context(random);c.entity=loot.getLootedEntity();c.looting=loot.getLootingModifier();return evaluate(table,c);
            }
        });
    }
    @SubscribeEvent public static void harvest(BlockEvent.HarvestDropsEvent event){
        ResourceLocation block=event.getState().getBlock().getRegistryName();if(block==null||!block.getNamespace().equals("deeperdarker"))return;
        JsonObject table=TABLES.get(Content.id("blocks/"+block.getPath()));if(table==null)return;
        Context c=new Context(event.getWorld().rand);c.state=event.getState();c.fortune=event.getFortuneLevel();c.silk=event.isSilkTouching();c.survival=event.getDropChance();
        c.tool=event.getHarvester()==null?ItemStack.EMPTY:event.getHarvester().getHeldItemMainhand();
        event.getDrops().clear();event.getDrops().addAll(evaluate(table,c));event.setDropChance(1);
    }
    public static List<ItemStack> evaluate(JsonObject table,Context c){
        List<ItemStack> out=new ArrayList<>();if(!table.has("pools"))return out;
        for(JsonElement value:table.getAsJsonArray("pools")){
            JsonObject pool=value.getAsJsonObject();if(!conditions(pool,c))continue;
            int rolls=(int)sample(pool.get("rolls"),c.random,1);
            for(int i=0;i<rolls;i++){
                List<JsonObject> entries=new ArrayList<>();int total=0;
                for(JsonElement entry:pool.getAsJsonArray("entries")){JsonObject chosen=expand(entry.getAsJsonObject(),c);if(chosen!=null){entries.add(chosen);total+=SourceData.integer(chosen,"weight",1);}}
                if(total<=0)continue;int pick=c.random.nextInt(total);
                for(JsonObject chosen:entries){pick-=SourceData.integer(chosen,"weight",1);if(pick>=0)continue;
                    if(!SourceData.text(chosen,"type","").equals("minecraft:item"))break;
                    String itemId=chosen.get("name").getAsString();
                    ItemStack stack=ModernRegistry.stack(itemId,1);
                    // A disabled modern raw-metal feature restores vanilla ore drops.
                    boolean oreFallback=stack.isEmpty()&&c.state!=null
                            &&(itemId.startsWith("minecraft:raw_")||itemId.equals("deeperdarker:raw_lead"));
                    if(oreFallback)stack=new ItemStack(c.state.getBlock());
                    if(stack.isEmpty())break;
                    if(!oreFallback)stack=functions(chosen,stack,c);
                    else if(c.random.nextFloat()>c.survival)stack=ItemStack.EMPTY;
                    stack=functions(pool,stack,c);stack=functions(table,stack,c);
                    while(!stack.isEmpty()){int n=Math.min(stack.getCount(),stack.getMaxStackSize());ItemStack part=stack.copy();part.setCount(n);out.add(part);stack.shrink(n);}break;
                }
            }
        }return out;
    }
    private static JsonObject expand(JsonObject e,Context c){
        if(!conditions(e,c))return null;
        if(SourceData.text(e,"type","").equals("minecraft:alternatives")){for(JsonElement child:e.getAsJsonArray("children")){JsonObject result=expand(child.getAsJsonObject(),c);if(result!=null)return result;}return null;}
        return e;
    }
    private static boolean conditions(JsonObject e,Context c){if(e.has("conditions"))for(JsonElement v:e.getAsJsonArray("conditions"))if(!condition(v.getAsJsonObject(),c))return false;return true;}
    private static boolean condition(JsonObject p,Context c){
        switch(p.get("condition").getAsString()){
            case "minecraft:survives_explosion":return c.random.nextFloat()<=c.survival;
            case "minecraft:inverted":return !condition(p.getAsJsonObject("term"),c);
            case "minecraft:any_of":for(JsonElement e:p.getAsJsonArray("terms"))if(condition(e.getAsJsonObject(),c))return true;return false;
            case "minecraft:match_tool":{
                JsonObject predicate=p.getAsJsonObject("predicate");
                if(predicate.has("items")){boolean match=false;for(JsonElement item:predicate.getAsJsonArray("items")){ItemStack candidate=ModernRegistry.stack(item.getAsString(),1);match|=!candidate.isEmpty()&&candidate.getItem()==c.tool.getItem();}if(!match)return false;}
                if(predicate.has("enchantments"))for(JsonElement e:predicate.getAsJsonArray("enchantments")){
                    JsonObject enchant=e.getAsJsonObject();String name=enchant.get("enchantment").getAsString();
                    Enchantment type=ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation(name));int level=type==Enchantments.SILK_TOUCH&&c.silk?1:type==null?0:EnchantmentHelper.getEnchantmentLevel(type,c.tool);
                    if(level<SourceData.integer(enchant.getAsJsonObject("levels"),"min",0))return false;
                }return true;
            }
            case "minecraft:block_state_property":{
                if(c.state==null||!c.state.getBlock().getRegistryName().toString().equals(p.get("block").getAsString()))return false;
                for(Map.Entry<String,JsonElement> e:p.getAsJsonObject("properties").entrySet()){
                    boolean found=false;for(IProperty<?> property:c.state.getPropertyKeys())if(property.getName().equals(e.getKey())){found=property(c.state,property).equals(e.getValue().getAsString());break;}if(!found)return false;
                }return true;
            }
            case "minecraft:table_bonus":{JsonArray a=p.getAsJsonArray("chances");return c.random.nextFloat()<a.get(Math.min(c.fortune,a.size()-1)).getAsFloat();}
            case "minecraft:random_chance_with_looting":return c.random.nextFloat()<p.get("chance").getAsFloat()+c.looting*p.get("looting_multiplier").getAsFloat();
            case "minecraft:entity_properties":{
                JsonObject predicate=p.getAsJsonObject("predicate");if(predicate.has("type_specific")){JsonObject t=predicate.getAsJsonObject("type_specific");if(SourceData.text(t,"type","").equals("slime"))return c.entity instanceof EntitySlime&&((EntitySlime)c.entity).getSlimeSize()==t.get("size").getAsInt();}return true;
            }
            case "minecraft:location_check":return false; // Modern waterlogged checks have no corresponding persisted state in 1.12.
            case "fabric:all_mods_loaded":for(JsonElement mod:p.getAsJsonArray("values"))if(!net.minecraftforge.fml.common.Loader.isModLoaded(mod.getAsString()))return false;return true;
            default:throw new IllegalStateException("Unsupported source loot condition "+p);
        }
    }
    private static <T extends Comparable<T>> String property(IBlockState s,IProperty<T> p){return p.getName(s.getValue(p));}
    private static ItemStack functions(JsonObject owner,ItemStack stack,Context c){
        if(!owner.has("functions"))return stack;
        for(JsonElement value:owner.getAsJsonArray("functions")){
            JsonObject f=value.getAsJsonObject();if(!conditions(f,c))continue;
            switch(f.get("function").getAsString()){
                case "minecraft:set_count":stack.setCount((SourceData.flag(f,"add")?stack.getCount():0)+(int)sample(f.get("count"),c.random,1));break;
                case "minecraft:explosion_decay":{int count=0;for(int i=0;i<stack.getCount();i++)if(c.random.nextFloat()<=c.survival)count++;stack.setCount(count);break;}
                case "minecraft:looting_enchant":stack.grow(Math.round(sample(f.get("count"),c.random,0)*c.looting));break;
                case "minecraft:apply_bonus":{
                    String formula=f.get("formula").getAsString();
                    if(formula.equals("minecraft:ore_drops")){if(c.fortune>0)stack.setCount(stack.getCount()*(Math.max(0,c.random.nextInt(c.fortune+2)-1)+1));}
                    else if(formula.equals("minecraft:uniform_bonus_count"))stack.grow(c.random.nextInt(c.fortune*f.getAsJsonObject("parameters").get("bonusMultiplier").getAsInt()+1));
                    else{JsonObject p=f.getAsJsonObject("parameters");for(int i=0;i<c.fortune+SourceData.integer(p,"extra",0);i++)if(c.random.nextFloat()<SourceData.number(p,"probability",0))stack.grow(1);}break;
                }
                case "minecraft:set_damage":stack.setItemDamage((int)((1-sample(f.get("damage"),c.random,1))*stack.getMaxDamage()));break;
                case "minecraft:enchant_with_levels":stack=EnchantmentHelper.addRandomEnchantment(c.random,stack,(int)sample(f.get("levels"),c.random,1),SourceData.flag(f,"treasure"));break;
                case "minecraft:enchant_randomly":{
                    List<Enchantment> choices=new ArrayList<>();
                    if(f.has("enchantments"))for(JsonElement id:f.getAsJsonArray("enchantments")){Enchantment e=ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation(id.getAsString()));if(e!=null)choices.add(e);}
                    else for(Enchantment e:ForgeRegistries.ENCHANTMENTS.getValuesCollection())if(stack.getItem()==Items.BOOK||e.canApply(stack))choices.add(e);
                    if(!choices.isEmpty()){Enchantment e=choices.get(c.random.nextInt(choices.size()));int level=e.getMinLevel()+c.random.nextInt(e.getMaxLevel()-e.getMinLevel()+1);if(stack.getItem()==Items.BOOK)stack=ItemEnchantedBook.getEnchantedItemStack(new EnchantmentData(e,level));else stack.addEnchantment(e,level);}break;
                }
                case "minecraft:set_nbt":try{NBTTagCompound n=JsonToNBT.getTagFromJson(f.get("tag").getAsString());if(stack.hasTagCompound())stack.getTagCompound().merge(n);else stack.setTagCompound(n);}catch(NBTException e){throw new IllegalStateException(e);}break;
                case "minecraft:set_potion":{PotionType potion=ForgeRegistries.POTION_TYPES.getValue(new ResourceLocation(f.get("id").getAsString()));if(potion!=null)PotionUtils.addPotionToItemStack(stack,potion);break;}
                case "minecraft:copy_nbt":case "deeperdarker:set_painting_variant":break;
                default:throw new IllegalStateException("Unsupported source loot function "+f);
            }
        }return stack;
    }
    private static float sample(JsonElement e,Random r,float fallback){if(e==null)return fallback;if(e.isJsonPrimitive())return e.getAsFloat();JsonObject p=e.getAsJsonObject();float min=SourceData.number(p,"min",fallback),max=SourceData.number(p,"max",min);return min+r.nextInt(Math.max(1,(int)(max-min+1)));}
    public static final class Context {
        public final Random random;public IBlockState state;public ItemStack tool=ItemStack.EMPTY;public Entity entity;public int fortune,looting;public boolean silk;public float survival=1;
        public Context(Random random){this.random=random;}
    }
}
