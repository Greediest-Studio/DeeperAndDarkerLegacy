package com.kyanite.deeperdarker.legacy.content;

import com.google.gson.*;
import java.util.*;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.util.*;
import net.minecraftforge.common.crafting.*;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.*;
import xy177.farmersfuturedelight.api.WorkstationRecipes;
import xy177.farmersfuturedelight.common.FFDConfig;

/** Translate source recipes against enabled FFD providers at registry time. */
@Mod.EventBusSubscriber(modid="deeperdarker")
public final class LegacyRecipes {
    public static final Map<ResourceLocation,JsonObject> DEFERRED=new LinkedHashMap<>();
    public static int craftingCount,processingCount;
    @SubscribeEvent public static void register(RegistryEvent.Register<IRecipe> event){
        for(Map.Entry<String,JsonElement> entry:SourceData.DATA.entrySet()) {
            String path=entry.getKey();if(!path.startsWith("deeperdarker/recipes/"))continue;
            JsonObject recipe=entry.getValue().getAsJsonObject();String type=recipe.get("type").getAsString();
            ResourceLocation id=Content.id(path.substring("deeperdarker/recipes/".length(),path.length()-5));
            if(Content.rawLeadDisabled(id))continue;
            if(path.startsWith("deeperdarker/recipes/create/")||!type.startsWith("minecraft:")&&!type.startsWith("deeperdarker:")){DEFERRED.put(id,recipe);continue;}
            try {
                if(type.startsWith("deeperdarker:crafting_special_")){
                    event.getRegistry().register(new ComponentRecipe(type.substring("deeperdarker:crafting_special_".length())).setRegistryName(id));craftingCount++;continue;
                }
                if(type.equals("minecraft:crafting_shaped")||type.equals("minecraft:crafting_shapeless")) {
                    JsonObject converted=convert(recipe).getAsJsonObject();converted.remove("category");converted.remove("show_notification");
                    IRecipe compiled=CraftingHelper.getRecipe(converted,new JsonContext("deeperdarker"));compiled.setRegistryName(id);event.getRegistry().register(compiled);craftingCount++;
                } else {
                    ItemStack output=stack(recipe.get("result"));
                    if(recipe.has("count"))output.setCount(recipe.get("count").getAsInt());
                    int duration=SourceData.integer(recipe,"cookingtime",200);float xp=SourceData.number(recipe,"experience",0);
                    if(type.equals("minecraft:smelting")||type.equals("minecraft:blasting")&&FFDConfig.blastFurnaceMode==FFDConfig.FeatureMode.DISABLED) {
                        for(ItemStack input:ingredient(recipe.get("ingredient")).getMatchingStacks())GameRegistry.addSmelting(input,output,xp);
                    } else if(type.equals("minecraft:smithing_transform")) {
                        if(FFDConfig.smithingTableMode==FFDConfig.FeatureMode.DISABLED){DEFERRED.put(id,recipe);continue;}
                        List<Ingredient> inputs=Arrays.asList(ingredient(recipe.get("template")),ingredient(recipe.get("base")),ingredient(recipe.get("addition")));
                        WorkstationRecipes.register(WorkstationRecipes.Type.SMITHING,id,inputs,actual->WorkstationRecipes.copySmithingData(actual.get(1),output),1,0);
                    } else {
                        if(type.equals("minecraft:stonecutting")&&FFDConfig.stonecutterMode==FFDConfig.FeatureMode.DISABLED){DEFERRED.put(id,recipe);continue;}
                        WorkstationRecipes.register(WorkstationRecipes.Type.valueOf(type.substring(10).toUpperCase(Locale.ROOT)),id,Collections.singletonList(ingredient(recipe.get("ingredient"))),output,duration,xp);
                    }
                    processingCount++;
                }
            } catch(MissingIngredient missing){
                DEFERRED.put(id,recipe);
                org.apache.logging.log4j.LogManager.getLogger("Deeper And Darker Legacy").warn("Recipe {} unavailable with current modules: {}",id,missing.getMessage());
            }
        }
    }
    public static ItemStack stack(JsonElement json){
        JsonObject o=json.isJsonObject()?json.getAsJsonObject():null;
        String name=o==null?json.getAsString():o.get("item").getAsString();
        ItemStack s=ModernRegistry.stack(name,o==null?1:SourceData.integer(o,"count",1));
        if(s.isEmpty())throw new MissingIngredient(name);return s;
    }
    public static Ingredient ingredient(JsonElement json){
        if(json.isJsonArray()) {List<ItemStack> all=new ArrayList<>();for(JsonElement e:json.getAsJsonArray())all.addAll(Arrays.asList(ingredient(e).getMatchingStacks()));return Ingredient.fromStacks(all.toArray(new ItemStack[0]));}
        JsonObject d=json.getAsJsonObject();
        if(d.has("tag")){
            String tag=d.get("tag").getAsString();
            if(tag.equals("minecraft:logs"))return new OreIngredient("logWood");
            List<ItemStack> values=tag(tag,new HashSet<>());if(values.isEmpty())throw new MissingIngredient("#"+tag);
            return Ingredient.fromStacks(values.toArray(new ItemStack[0]));
        }
        ItemStack input=stack(json);if(input.isItemStackDamageable())input.setItemDamage(OreDictionary.WILDCARD_VALUE);return Ingredient.fromStacks(input);
    }
    public static boolean isInTag(ItemStack stack,String name) {
        if(stack.isEmpty())return false;
        for(ItemStack member:tag(name,new HashSet<>()))if(member.getItem()==stack.getItem()&&(member.getMetadata()==stack.getMetadata()||!member.getHasSubtypes()))return true;
        return false;
    }
    private static List<ItemStack> tag(String name,Set<String> active){
        if(!active.add(name))throw new IllegalStateException("Cyclic item tag "+name);
        ResourceLocation id=new ResourceLocation(name);JsonObject tag=SourceData.DATA.getAsJsonObject(id.getNamespace()+"/tags/items/"+id.getPath()+".json");
        List<ItemStack> result=new ArrayList<>();
        if(tag!=null)for(JsonElement e:tag.getAsJsonArray("values")){
            String value=e.isJsonObject()?e.getAsJsonObject().get("id").getAsString():e.getAsString();
            if(value.startsWith("#"))result.addAll(tag(value.substring(1),active));else {ItemStack stack=ModernRegistry.stack(value,1);if(!stack.isEmpty())result.add(stack);}
        }
        active.remove(name);return result;
    }
    private static JsonElement convert(JsonElement json){
        if(json.isJsonArray()){JsonArray result=new JsonArray();for(JsonElement e:json.getAsJsonArray())result.add(convert(e));return result;}
        if(!json.isJsonObject())return json;
        JsonObject o=json.getAsJsonObject();
        if(o.has("tag")){
            String name=o.get("tag").getAsString();
            if(name.equals("minecraft:logs")){JsonObject ore=new JsonObject();ore.addProperty("type","forge:ore_dict");ore.addProperty("ore","logWood");return ore;}
            List<ItemStack> values=tag(name,new HashSet<>());if(values.isEmpty())throw new MissingIngredient("#"+name);
            JsonArray result=new JsonArray();for(ItemStack stack:values)result.add(encoded(stack));return result;
        }
        if(o.has("item"))return encoded(stack(o));
        JsonObject result=new JsonObject();for(Map.Entry<String,JsonElement> e:o.entrySet())result.add(e.getKey(),convert(e.getValue()));return result;
    }
    private static JsonObject encoded(ItemStack stack){JsonObject o=new JsonObject();o.addProperty("item",stack.getItem().getRegistryName().toString());o.addProperty("data",stack.getMetadata());o.addProperty("count",stack.getCount());return o;}
    private static final class MissingIngredient extends RuntimeException { MissingIngredient(String item){super(item);} }
}
