package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.*;
import com.kyanite.deeperdarker.legacy.content.*;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import sculk.core.world.*;
import xy177.farmersfuturedelight.common.block.BlockSculkVein;

/** Source feature stages on Core's loaded population region; never generates neighbours. */
final class CaveFeatures {
    private static final JsonObject VANILLA_TAGS=SourceData.read("vanilla-worldgen-tags.json");
    private static final JsonObject VANILLA_FEATURES=SourceData.read("vanilla-worldgen.json");
    private final Map<JsonObject,IBlockState> states=new IdentityHashMap<>();
    private final Map<String,Set<Block>> tags=new HashMap<>();
    private final CaveFeatureOrder order=new CaveFeatureOrder();
    CaveFeatures() { }
    void generate(SculkTerrainBuffer terrain,SculkBiomeProvider biomes,long seed){
        Context c=new Context(terrain,biomes);
        generate(c,seed);
        c.apply(terrain);
    }
    void generate(net.minecraft.world.World world,int cx,int cz,SculkBiomeProvider biomes,OthersideStructures structures){
        Context c=new Context(world,cx,cz,biomes,structures);
        generate(c,world.getSeed());
        c.finishPostProcessing();
    }
    private void generate(Context c,long seed){
        c.seed=seed;CaveBase terrain=c.terrain;
        Set<net.minecraft.world.biome.Biome> present=new HashSet<>();
        for(int x=-16;x<32;x+=4)for(int z=-16;z<32;z+=4)for(int y=-64;y<64;y+=4)present.add(c.featureBiome(x,y,z));
        for(CaveFeatureOrder.Node node:order.ordered){
            if(Collections.disjoint(present,node.owners))continue;
            if(node.id.equals("minecraft:freeze_top_layer")){freeze(c);continue;}
            JsonObject placed=data("placed_feature",node.id);
            if(placed==null)throw new IllegalStateException("Missing placed cave feature "+node.id);
            Random random=FeatureRandom.forFeature(seed,terrain.chunkX,terrain.chunkZ,node.index,node.step);
            placed(c,placed,0,-64,0,random,0,node.owners);
        }
    }
    private void freeze(Context c){
        for(int x=0;x<16;x++)for(int z=0;z<16;z++){
            int y=c.height(x,z,true);net.minecraft.world.biome.Biome biome=c.featureBiome(x,y,z);
            if(!(biome instanceof OthersideBiomes.CaveBiome)||biome.getDefaultTemperature()>=.15F)continue;
            int light=c.world==null?0:c.world.getLightFor(net.minecraft.world.EnumSkyBlock.BLOCK,new BlockPos(c.terrain.chunkX*16+x,SculkHeight.toWorldY(y-1),c.terrain.chunkZ*16+z));
            if(y-1>=-64&&y-1<64&&light<10&&c.get(x,y-1,z).getBlock()==Blocks.WATER)c.set(x,y-1,z,Blocks.ICE.getDefaultState());
            light=c.world==null?0:c.world.getLightFor(net.minecraft.world.EnumSkyBlock.BLOCK,new BlockPos(c.terrain.chunkX*16+x,SculkHeight.toWorldY(y),c.terrain.chunkZ*16+z));
            if(y>=-64&&y<64&&light<10&&c.air(x,y,z)&&snowSurvives(c,x,y,z)){
                c.set(x,y,z,Blocks.SNOW_LAYER.getDefaultState());c.set(x,y-1,z,LegacyBlocks.Stateful.with(c.get(x,y-1,z),"snowy","true"));
            }
        }
    }
    private boolean snowSurvives(Context c,int x,int y,int z){
        IBlockState below=c.get(x,y-1,z);
        if(matches(below,"minecraft:snow_layer_cannot_survive_on"))return false;
        if(matches(below,"minecraft:snow_layer_can_survive_on"))return true;
        return c.sturdy(x,y-1,z,net.minecraft.util.EnumFacing.UP)||below.getBlock()==Blocks.SNOW_LAYER&&below.getValue(net.minecraft.block.BlockSnow.LAYERS)==8;
    }
    private void placed(Context c,JsonObject placed,int x,int y,int z,Random r,int depth,Set<OthersideBiomes.CaveBiome> allowed){
        modifiers(c,placed,placed.getAsJsonArray("placement"),0,x,y,z,r,depth,allowed);
    }
    private void modifiers(Context c,JsonObject placed,JsonArray list,int at,int x,int y,int z,Random r,int depth,Set<OthersideBiomes.CaveBiome> allowed){
        if(at==list.size()){
            JsonElement feature=placed.get("feature");place(c,feature.isJsonPrimitive()?data("configured_feature",feature.getAsString()):feature.getAsJsonObject(),x,y,z,r,depth);return;
        }
        JsonObject p=list.get(at).getAsJsonObject();String type=p.get("type").getAsString();
        switch(type){
            case "minecraft:count":
                for(int i=0,n=number(p.get("count"),r);i<n;i++)modifiers(c,placed,list,at+1,x,y,z,r,depth,allowed);return;
            case "minecraft:count_on_every_layer":{
                List<BlockPos> positions=new ArrayList<>();
                for(int layer=0;;layer++){
                    boolean found=false;
                    for(int i=0;i<number(p.get("count"),r);i++){
                        int xx=x+r.nextInt(16),zz=z+r.nextInt(16),floor=nthFloor(c,xx,zz,layer);
                        if(floor!=Integer.MAX_VALUE){found=true;positions.add(new BlockPos(xx,floor,zz));}
                    }
                    if(!found)break;
                }
                for(BlockPos pos:positions)modifiers(c,placed,list,at+1,pos.getX(),pos.getY(),pos.getZ(),r,depth,allowed);
                return;
            }
            case "minecraft:in_square":x+=r.nextInt(16);z+=r.nextInt(16);break;
            case "minecraft:rarity_filter":if(r.nextFloat()>=1F/p.get("chance").getAsInt())return;break;
            case "minecraft:biome":if(allowed!=null&&!allowed.contains(c.featureBiome(x,y,z)))return;break;
            case "minecraft:block_predicate_filter":if(!predicate(c,x,y,z,p.getAsJsonObject("predicate")))return;break;
            case "minecraft:height_range":{
                JsonObject height=p.getAsJsonObject("height");int low=anchor(height.getAsJsonObject("min_inclusive")),high=anchor(height.getAsJsonObject("max_inclusive"));
                if(high<low)return;
                if(height.get("type").getAsString().endsWith("trapezoid")){
                    int plateau=SourceData.integer(height,"plateau",0),span=high-low;
                    if(plateau>=span)y=low+r.nextInt(span+1);else {int slope=(span-plateau)/2;y=low+r.nextInt(span-slope+1)+r.nextInt(slope+1);}
                }else y=low+r.nextInt(high-low+1);break;
            }
            case "minecraft:random_offset":x+=number(p.get("xz_spread"),r);y+=number(p.get("y_spread"),r);z+=number(p.get("xz_spread"),r);break;
            case "minecraft:environment_scan":{
                int dy=p.get("direction_of_search").getAsString().equals("up")?1:-1;
                JsonObject target=p.getAsJsonObject("target_condition"),allowedScan=p.getAsJsonObject("allowed_search_condition");
                if(allowedScan!=null&&!predicate(c,x,y,z,allowedScan))return;
                int steps=0,max=p.get("max_steps").getAsInt();
                while(!predicate(c,x,y,z,target)&&steps++<max){y+=dy;if(y< -64||y>=64)return;if(allowedScan!=null&&!predicate(c,x,y,z,allowedScan))break;}
                if(!predicate(c,x,y,z,target))return;break;
            }
            default:throw new IllegalStateException("Unsupported DAD placement modifier "+type);
        }
        modifiers(c,placed,list,at+1,x,y,z,r,depth,allowed);
    }
    private int nthFloor(Context c,int x,int z,int layer){
        int index=0,top=c.height(x,z,true);IBlockState above=c.get(x,top,z);
        for(int y=top;y>=-63;y--){
            IBlockState below=c.get(x,y-1,z);
            if(!layerEmpty(below)&&layerEmpty(above)&&below.getBlock()!=Blocks.BEDROCK&&index++==layer)return y;
            above=below;
        }
        return Integer.MAX_VALUE;
    }
    private static boolean layerEmpty(IBlockState s){return s.getBlock()==Blocks.AIR||s.getBlock()==Blocks.WATER||s.getBlock()==Blocks.LAVA;}
    private void place(Context c,JsonObject f,int x,int y,int z,Random r,int nesting){
        if(f==null)throw new IllegalStateException("Missing configured feature");
        if(nesting>32)throw new IllegalStateException("Cyclic nested features");
        String type=f.get("type").getAsString();JsonObject p=f.getAsJsonObject("config");
        switch(type){
            case "minecraft:ore":CaveOre.place(this,c,p,x,y,z,r);break;
            case "minecraft:fossil":CaveFossils.place(this,c,p,x,y,z,r);break;
            case "minecraft:simple_block":plant(c,x,y,z,provider(p.getAsJsonObject("to_place"),r));break;
            case "minecraft:vegetation_patch":case "minecraft:waterlogged_vegetation_patch":
                CavePatches.vegetation(this,c,p,x,y,z,r,nesting,type.contains("waterlogged"));break;
            case "minecraft:tree":tree(c,p,x,y,z,r);break;
            case "deeperdarker:vine":{
                if(!c.air(x,y,z)||!matches(c.get(x,y+1,z),p.get("placeable").getAsString()))break;
                for(int i=0;i<100;i++){
                    int xx=x+r.nextInt(8)-r.nextInt(8),yy=y+r.nextInt(2)-r.nextInt(7),zz=z+r.nextInt(8)-r.nextInt(8);
                    if(!c.air(xx,yy,zz)||!matches(c.get(xx,yy+1,zz),p.get("placeable").getAsString()))continue;
                    int length=number(p.get("maxFloeHeight"),r);
                    if(r.nextFloat()<p.get("doubleHeight").getAsFloat())length*=2;
                    if(r.nextFloat()<p.get("reducedHeight").getAsFloat())length=1;
                    for(int h=0;h<=length;h++,yy--){
                        if(!c.air(xx,yy,zz))continue;
                        if(h==length||!c.air(xx,yy-1,zz)){c.set(xx,yy,zz,LegacyBlocks.Stateful.with(state(p.getAsJsonObject("vine")),"age",String.valueOf(17+r.nextInt(9))));break;}
                        IBlockState plant=state(p.getAsJsonObject("plant"));
                        if(plant.getBlock()==Content.block("glowing_vines_plant")&&r.nextFloat()<.25F)plant=LegacyBlocks.Stateful.with(plant,"berries","true");
                        c.set(xx,yy,zz,plant);
                    }
                }
                break;
            }
            case "minecraft:random_patch":{
                int tries=p.get("tries").getAsInt(),xz=p.get("xz_spread").getAsInt(),dy=p.get("y_spread").getAsInt();
                for(int i=0;i<tries;i++)nested(c,p.get("feature"),x+r.nextInt(xz+1)-r.nextInt(xz+1),y+r.nextInt(dy+1)-r.nextInt(dy+1),z+r.nextInt(xz+1)-r.nextInt(xz+1),r,nesting);
                break;
            }
            case "deeperdarker:sculk_tendrils":case "deeperdarker:glowing_roots":{
                boolean roots=type.endsWith("glowing_roots");int width=roots?5:8,dy=roots?3:4;
                Block base=roots?Content.block("blooming_sculk_stone"):ModernRegistry.state("minecraft:sculk").getBlock();
                if(c.get(x,y-1,z).getBlock()!=base)break;
                for(int i=0;i<width*width;i++){
                    int xx=x+r.nextInt(width*2+1)-width,yy=y+r.nextInt(dy*2+1)-dy,zz=z+r.nextInt(width*2+1)-width;
                    do{yy--;}while(yy>-64&&c.air(xx,yy,zz));yy++;
                    if(c.get(xx,yy-1,zz).getBlock()!=base)continue;
                    int length=1+r.nextInt(roots?5:8);if(r.nextInt(roots?12:6)==0)length*=2;if(r.nextInt(roots?6:5)==0)length=1;
                    for(int h=1;h<=length;h++,yy++)if(c.air(xx,yy,zz)){
                        String name=roots?"glowing_roots":"sculk_tendrils";
                        if(h==length||!c.air(xx,yy+1,zz)){c.set(xx,yy,zz,LegacyBlocks.Stateful.with(Content.block(name).getDefaultState(),"age",String.valueOf(17+r.nextInt(9))));break;}
                        c.set(xx,yy,zz,Content.block(name+"_plant").getDefaultState());
                    }
                }break;
            }
            case "deeperdarker:sculk_gleam_blob":{
                Block above=c.get(x,y+1,z).getBlock();if(!c.air(x,y,z)||(above!=Content.block("sculk_stone")&&above!=ModernRegistry.state("minecraft:sculk").getBlock()))break;
                IBlockState gleam=Content.block("sculk_gleam").getDefaultState();c.set(x,y,z,gleam);
                for(int i=0;i<1500;i++){
                    int xx=x+r.nextInt(8)-r.nextInt(8),yy=y-r.nextInt(12),zz=z+r.nextInt(8)-r.nextInt(8);if(!c.air(xx,yy,zz))continue;
                    int adjacent=0;for(net.minecraft.util.EnumFacing face:net.minecraft.util.EnumFacing.values()){
                        if(c.get(xx+face.getXOffset(),yy+face.getYOffset(),zz+face.getZOffset()).getBlock()==gleam.getBlock())adjacent++;
                        if(adjacent>1)break;
                    }if(adjacent==1)c.set(xx,yy,zz,gleam);
                }break;
            }
            case "deeperdarker:otherside_column":{
                CaveColumns.place(c,p,x,y,z,r,state(p.getAsJsonObject("block")),state(p.getAsJsonObject("middleBlock")),this::matches);break;
            }
            case "deeperdarker:blooming_stem":CaveDetails.stem(c,x,y,z,r);break;
            case "deeperdarker:cone":{
                int width=number(p.get("width"),r),depth=number(p.get("depth"),r),height=number(p.get("maxFloeHeight"),r);
                int tipX=number(p.get("tip_x_shift"),r),shiftY=number(p.get("y_shift"),r),tipZ=number(p.get("tip_z_shift"),r);
                if(!(c.air(x,y,z)||c.get(x,y,z).getMaterial().isReplaceable())||c.air(x,y-1,z))break;
                int maxX=Math.max((width+1)/2,tipX),maxZ=Math.max((depth+1)/2,tipZ);
                for(int dz=-maxZ;dz<=maxZ;dz++)for(int h=0;h<=height;h++)for(int dx=-maxX;dx<=maxX;dx++){
                    float progress=h/(float)height,sx=dx-tipX*progress,sz=dz-tipZ*progress;
                    if(Math.abs(sx*sx/width+sz*sz/depth)>1-progress)continue;
                    int yy=y+h+shiftY;
                    if(c.air(x+dx,yy,z+dz)||matches(c.get(x+dx,yy,z+dz),p.get("replaceable").getAsString()))c.set(x+dx,yy,z+dz,provider(p.getAsJsonObject("state_provider"),r));
                }break;
            }
            case "deeperdarker:boulder":{
                float radius=number(p.get("diameter"),r)/2F;int max=(int)Math.ceil(radius);if(c.air(x,y-1,z))break;
                for(int dz=-max;dz<=max;dz++)for(int dy=-max;dy<=max;dy++)for(int dx=-max;dx<=max;dx++)
                    if(dx*dx+dy*dy+dz*dz<=radius*radius&&c.get(x+dx,y+dy,z+dz).getMaterial().isReplaceable())c.set(x+dx,y+dy,z+dz,provider(p.getAsJsonObject("state_provider"),r));
                break;
            }
            case "minecraft:delta_feature":CavePatches.delta(this,c,p,x,y,z,r);break;
            case "deeperdarker:pool":CavePool.place(this,c,x,y,z,r);break;
            case "minecraft:disk":CavePatches.disk(this,c,p,x,y,z,r);break;
            case "deeperdarker:icicle":CaveDetails.icicle(this,c,p,x,y,z,r);break;
            case "deeperdarker:floes":CaveDetails.floes(this,c,p,x,z,c.seed);break;
            default:throw new IllegalStateException("Unsupported cave feature "+type);
        }
    }
    void nested(Context c,JsonElement value,int x,int y,int z,Random r,int depth){
        if(depth>12)throw new IllegalStateException("Nested DAD feature cycle");
        if(value.isJsonPrimitive()){JsonObject placed=data("placed_feature",value.getAsString());if(placed!=null){placed(c,placed,x,y,z,r,depth+1,null);return;}place(c,data("configured_feature",value.getAsString()),x,y,z,r,depth+1);return;}
        JsonObject d=value.getAsJsonObject();JsonElement feature=d.has("feature")?d.get("feature"):d;
        if(d.has("placement")){placed(c,d,x,y,z,r,depth+1,null);return;}
        place(c,feature.isJsonPrimitive()?data("configured_feature",feature.getAsString()):feature.getAsJsonObject(),x,y,z,r,depth+1);
    }
    boolean predicate(Context c,int x,int y,int z,JsonObject p){
        if(p.has("offset")){JsonArray a=p.getAsJsonArray("offset");x+=a.get(0).getAsInt();y+=a.get(1).getAsInt();z+=a.get(2).getAsInt();}
        switch(p.get("type").getAsString()){
            case "minecraft:true":return true;
            case "minecraft:all_of":for(JsonElement e:p.getAsJsonArray("predicates"))if(!predicate(c,x,y,z,e.getAsJsonObject()))return false;return true;
            case "minecraft:any_of":for(JsonElement e:p.getAsJsonArray("predicates"))if(predicate(c,x,y,z,e.getAsJsonObject()))return true;return false;
            case "minecraft:not":return !predicate(c,x,y,z,p.getAsJsonObject("predicate"));
            case "minecraft:solid":return c.get(x,y,z).getMaterial().blocksMovement();
            case "minecraft:replaceable":return c.get(x,y,z).getMaterial().isReplaceable();
            case "minecraft:matching_block_tag":return matches(c.get(x,y,z),p.get("tag").getAsString());
            case "minecraft:would_survive":{
                String name=p.getAsJsonObject("state").get("Name").getAsString();
                IBlockState soil=c.get(x,y-1,z);
                if(name.equals("deeperdarker:echo_sapling"))return soil.getBlock()==Content.block("echo_soil");
                if(name.equals("deeperdarker:sculk_spruce_sapling"))return soil.getBlock()==Content.block("snowy_sculk_permafrost")||soil.getBlock()==Content.block("sculk_permafrost")||soil.getBlock()==Content.block("sculk_stone");
                return soil.isFullCube();
            }
        }
        JsonElement blocks=p.get("blocks");if(blocks==null)return false;
        if(blocks.isJsonArray()){for(JsonElement b:blocks.getAsJsonArray())if(c.get(x,y,z).getBlock()==ModernRegistry.state(b.getAsString()).getBlock())return true;return false;}
        return c.get(x,y,z).getBlock()==ModernRegistry.state(blocks.getAsString()).getBlock();
    }
    private void tree(Context c,JsonObject p,int x,int y,int z,Random r){
        CaveTrees.place(c,p,x,y,z,r,this);
    }
    private void plant(Context c,int x,int y,int z,IBlockState state){
        if(!survives(c,x,y,z,state))return;
        boolean tall=state.getPropertyKeys().stream().anyMatch(p->p.getName().equals("half"));
        if(tall&&(y+1>=64||!c.air(x,y+1,z)))return;
        state=LegacyBlocks.Stateful.with(state,"waterlogged",Boolean.toString(c.get(x,y,z).getMaterial()==net.minecraft.block.material.Material.WATER));
        c.set(x,y,z,state);if(tall)c.set(x,y+1,z,LegacyBlocks.Stateful.with(state,"half","upper"));
    }
    private boolean survives(Context c,int x,int y,int z,IBlockState state){
        String id=state.getBlock().getRegistryName().toString();Block soil=c.get(x,y-1,z).getBlock();
        switch(id){
            case "deeperdarker:sculk_fern":case "deeperdarker:large_sculk_fern":return soil==Content.block("sculk_stone")||soil==ModernRegistry.state("minecraft:sculk").getBlock();
            case "deeperdarker:gloomy_grass":case "deeperdarker:gloomy_cactus":return soil==Content.block("gloomy_sculk");
            case "deeperdarker:glowing_grass":return soil==Content.block("sculk_stone")||soil==Content.block("blooming_sculk_stone");
            case "deeperdarker:glowing_flowers":return soil==Content.block("blooming_sculk_stone")||soil==Content.block("blooming_moss_block");
            case "deeperdarker:sculk_tubers":return soil==Content.block("snowy_sculk_permafrost")||soil==Content.block("sculk_stone")||soil==Blocks.SNOW;
            case "deeperdarker:ice_lily":return (soil==Blocks.WATER||soil==Blocks.FLOWING_WATER||soil instanceof net.minecraft.block.BlockIce)&&!c.get(x,y,z).getMaterial().isLiquid();
            default:
                return survivesVein(c,x,y,z,state);
        }
    }
    private boolean survivesVein(Context c,int x,int y,int z,IBlockState state){
        if(!(state.getBlock() instanceof BlockSculkVein))return true;
        int active=BlockSculkVein.mask(state);
        for(net.minecraft.util.EnumFacing side:net.minecraft.util.EnumFacing.values()){
            if((active&BlockSculkVein.bit(side))!=0&&c.sturdy(x+side.getXOffset(),y+side.getYOffset(),z+side.getZOffset(),side.getOpposite()))return true;
        }
        return false;
    }
    IBlockState state(JsonObject encoded){return states.computeIfAbsent(encoded,key->{
        if(encoded.get("Name").getAsString().equals("minecraft:sculk_vein")){
            JsonObject properties=encoded.getAsJsonObject("Properties");int mask=0;
            if(properties==null)return ModernRegistry.state("minecraft:sculk_vein");
            for(net.minecraft.util.EnumFacing side:net.minecraft.util.EnumFacing.values())if(SourceData.flag(properties,side.getName()))mask|=BlockSculkVein.bit(side);
            return BlockSculkVein.stateFor(mask,SourceData.flag(properties,"waterlogged"));
        }
        IBlockState state=ModernRegistry.state(encoded.get("Name").getAsString());
        if(encoded.has("Properties"))for(Map.Entry<String,JsonElement> p:encoded.getAsJsonObject("Properties").entrySet())state=LegacyBlocks.Stateful.with(state,p.getKey(),p.getValue().getAsString());return state;
    });}
    IBlockState ruleProvider(Context c,JsonObject p,Random r,int x,int y,int z){
        if(!p.has("fallback"))return provider(p,r);
        for(JsonElement e:p.getAsJsonArray("rules")){
            JsonObject rule=e.getAsJsonObject();
            if(predicate(c,x,y,z,rule.getAsJsonObject("if_true")))return provider(rule.getAsJsonObject("then"),r);
        }
        return provider(p.getAsJsonObject("fallback"),r);
    }
    IBlockState provider(JsonObject p,Random r){
        if(p.has("fallback"))return provider(p.getAsJsonObject("fallback"),r);
        if(p.has("state"))return state(p.getAsJsonObject("state"));
        int total=0;for(JsonElement e:p.getAsJsonArray("entries"))total+=e.getAsJsonObject().get("weight").getAsInt();int pick=r.nextInt(total);
        for(JsonElement e:p.getAsJsonArray("entries")){JsonObject entry=e.getAsJsonObject();pick-=entry.get("weight").getAsInt();if(pick<0)return state(entry.getAsJsonObject("data"));}throw new AssertionError();
    }
    boolean matches(IBlockState block,String tag){return tagBlocks(tag.startsWith("#")?tag.substring(1):tag,new HashSet<>()).contains(block.getBlock());}
    private Set<Block> tagBlocks(String name,Set<String> active){
        Set<Block> result=tags.get(name);if(result!=null)return result;
        if(!active.add(name))throw new IllegalStateException("Cyclic block tag "+name);
        result=new HashSet<>();ResourceLocation id=new ResourceLocation(name);String path=id.getNamespace()+"/tags/blocks/"+id.getPath()+".json";
        JsonObject vanilla=VANILLA_TAGS.getAsJsonObject(path),tag=SourceData.DATA.getAsJsonObject(path);
        for(JsonObject entries:new JsonObject[]{vanilla,tag})if(entries!=null){
            if(entries.has("replace")&&entries.get("replace").getAsBoolean())result.clear();
            for(JsonElement e:entries.getAsJsonArray("values")){
                String value=e.isJsonObject()?e.getAsJsonObject().get("id").getAsString():e.getAsString();
                if(value.startsWith("#"))result.addAll(tagBlocks(value.substring(1),active));
                else try{result.add(ModernRegistry.state(value).getBlock());}catch(IllegalStateException|IllegalArgumentException absent){
                    // A disabled FFD block cannot occur in the world. Omit only
                    // tag membership, never a configured feature's output.
                    if(!value.startsWith("minecraft:"))throw absent;
                }
            }
        }
        active.remove(name);tags.put(name,result);return result;
    }
    private static JsonObject data(String kind,String name){ResourceLocation id=new ResourceLocation(name);String key=id.getNamespace()+"/worldgen/"+kind+"/"+id.getPath()+".json";JsonObject result=SourceData.DATA.getAsJsonObject(key);return result==null?VANILLA_FEATURES.getAsJsonObject(key):result;}
    static int number(JsonElement e,Random r){if(e.isJsonPrimitive())return e.getAsInt();JsonObject p=e.getAsJsonObject();if(p.has("value")){if(p.get("value").isJsonPrimitive())return p.get("value").getAsInt();p=p.getAsJsonObject("value");}int min=p.get("min_inclusive").getAsInt();return min+r.nextInt(p.get("max_inclusive").getAsInt()-min+1);}
    private static int anchor(JsonObject a){return a.has("above_bottom")?a.get("above_bottom").getAsInt()-64:a.has("below_top")?63-a.get("below_top").getAsInt():a.get("absolute").getAsInt()-64;}
    static final class Context {
        final CaveBase terrain;final SculkBiomeProvider provider;final Map<Integer,net.minecraft.world.biome.Biome> biomes=new HashMap<>();
        long seed;net.minecraft.world.World world;SculkPopulation.Access live;OthersideStructures structures;
        final Map<BlockPos,IBlockState> writes=new LinkedHashMap<>();
        final Set<BlockPos> postProcessing = new LinkedHashSet<>();
        final java.util.function.BiFunction<Integer,Integer,CaveBase> bases;
        final CaveBase[] neighbours=new CaveBase[9];
        Context(SculkTerrainBuffer t,SculkBiomeProvider p){this(CaveBase.wrap(t),p,null);}
        Context(CaveBase t,SculkBiomeProvider p,java.util.function.BiFunction<Integer,Integer,CaveBase> b){terrain=t;provider=p;bases=b;}
        Context(net.minecraft.world.World w,int cx,int cz,SculkBiomeProvider p,OthersideStructures s){
            world=w;live=SculkPopulation.access(w);provider=p;structures=s;bases=null;
            terrain=new CaveBase(cx,cz){@Override IBlockState get(int x,int y,int z){return live.state(cx*16+x,SculkHeight.toWorldY(y),cz*16+z);}};
        }
        BlockPos global(int x,int y,int z){return new BlockPos(terrain.chunkX*16+x,y,terrain.chunkZ*16+z);}
        void apply(SculkTerrainBuffer target){for(Map.Entry<BlockPos,IBlockState> entry:writes.entrySet()){
            BlockPos p=entry.getKey();if((p.getX()>>4)==target.chunkX&&(p.getZ()>>4)==target.chunkZ)target.set(p.getX()&15,p.getY(),p.getZ()&15,entry.getValue());
        }}
        boolean inside(int x,int y,int z){return x>=-16&&x<(live==null?32:48)&&z>=-16&&z<(live==null?32:48)&&y>-64&&y<64&&SculkHeight.caveSurfaceAllowed(y);}
        IBlockState get(int x,int y,int z){
            if(live!=null){if(y< -64||y>=64)return Blocks.AIR.getDefaultState();return terrain.get(x,y,z);}
            if(x< -16||x>=32||z< -16||z>=32||y< -64||y>64)return Blocks.BEDROCK.getDefaultState();
            IBlockState placed=writes.get(global(x,y,z));if(placed!=null)return placed;
            if(x>=0&&x<16&&z>=0&&z<16)return terrain.get(x,y,z);
            if(bases==null)return Blocks.BEDROCK.getDefaultState();
            int index=(1+(x>>4))*3+1+(z>>4);
            CaveBase base=neighbours[index];
            if(base==null)neighbours[index]=base=bases.apply(terrain.chunkX+(x>>4),terrain.chunkZ+(z>>4));
            return base.get(x&15,y,z&15);
        }
        int height(int x,int z,boolean motion){
            for(int y=63;y>=-64;y--){IBlockState s=get(x,y,z);
                if(s.getMaterial().blocksMovement()||motion&&s.getMaterial().isLiquid())return y+1;
            }return -64;
        }
        boolean sturdy(int x,int y,int z,net.minecraft.util.EnumFacing side){
            IBlockState s=get(x,y,z);
            return live==null?s.isFullCube():s.isSideSolid(world,new BlockPos(terrain.chunkX*16+x,SculkHeight.toWorldY(y),terrain.chunkZ*16+z),side);
        }
        boolean air(int x,int y,int z){return get(x,y,z).getBlock()==Blocks.AIR;}
        net.minecraft.world.biome.Biome featureBiome(int x,int y,int z){return provider.undergroundBiome(terrain.chunkX*16+x,y,terrain.chunkZ*16+z);}
        net.minecraft.world.biome.Biome biome(int x,int y,int z){int key=x+16+((z+16)<<6)+((y+64)<<12);return biomes.computeIfAbsent(key,k->provider.undergroundMaterialBiome(terrain.chunkX*16+x,y,terrain.chunkZ*16+z));}
        boolean set(int x,int y,int z,IBlockState state){if(inside(x,y,z)&&biome(x,y,z) instanceof OthersideBiomes.CaveBiome&&get(x,y,z).getBlock()!=Blocks.BEDROCK){
            if(live!=null)live.set(new BlockPos(terrain.chunkX*16+x,SculkHeight.toWorldY(y),terrain.chunkZ*16+z),state);
            else writes.put(global(x,y,z),state);
            return true;
        }return false;}
        void markAboveForPostProcessing(int x, int y, int z) {
            BlockPos below = new BlockPos(x, y, z);
            for (int offset = 1; offset <= 2; offset++) {
                if (air(x, y + offset, z)) break;
                postProcessing.add(below.up(offset));
            }
        }
        void finishPostProcessing() {
            for (BlockPos pos : postProcessing) {
                for (net.minecraft.util.EnumFacing side : net.minecraft.util.EnumFacing.VALUES) {
                    updateNeighbor(pos, pos.offset(side));
                }
            }
            postProcessing.clear();
        }
        void updateTreeEdges(Set<BlockPos> occupied) {
            if (live == null) return;
            for (BlockPos pos : occupied) for (net.minecraft.util.EnumFacing side : net.minecraft.util.EnumFacing.VALUES) {
                BlockPos adjacent = pos.offset(side);
                if (occupied.contains(adjacent)) continue;
                updateNeighbor(pos, adjacent);
                updateNeighbor(adjacent, pos);
            }
        }
        private void updateNeighbor(BlockPos target, BlockPos source) {
            BlockPos pos = worldPosition(target), from = worldPosition(source);
            if (!live.validHeight(pos.getY()) || !world.isBlockLoaded(pos) || !world.isBlockLoaded(from)) return;
            IBlockState state = live.state(pos);
            if (state.getBlock().isAir(state, world, pos)) return;
            world.neighborChanged(pos, live.state(from).getBlock(), from);
        }
        private BlockPos worldPosition(BlockPos local) {
            return new BlockPos(terrain.chunkX * 16 + local.getX(), SculkHeight.toWorldY(local.getY()),
                    terrain.chunkZ * 16 + local.getZ());
        }
    }
}
