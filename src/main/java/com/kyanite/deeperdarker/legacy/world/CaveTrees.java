package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.*;
import com.kyanite.deeperdarker.legacy.content.LegacyBlocks;
import java.util.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import sculk.core.world.SculkHeight;

/** Source-configured cherry trunk/foliage and spruce foliage, planned across chunk edges. */
final class CaveTrees {
    private final CaveFeatures.Context c;
    private final Random random;
    private final JsonObject config;
    private final CaveFeatures features;
    private final Set<BlockPos> leaves=new HashSet<>();
    private final Set<BlockPos> logs=new LinkedHashSet<>();
    private final Set<BlockPos> otherBlocks=new LinkedHashSet<>();
    private CaveTrees(CaveFeatures.Context c,Random r,JsonObject config,CaveFeatures f){this.c=c;random=r;this.config=config;features=f;}
    static void place(CaveFeatures.Context c,JsonObject config,int x,int y,int z,Random r,CaveFeatures features){
        JsonObject trunk=config.getAsJsonObject("trunk_placer"),foliage=config.getAsJsonObject("foliage_placer");
        int height=trunk.get("base_height").getAsInt()+r.nextInt(trunk.get("height_rand_a").getAsInt()+1)+r.nextInt(trunk.get("height_rand_b").getAsInt()+1);
        boolean cherry=trunk.get("type").getAsString().equals("minecraft:cherry_trunk_placer");
        int foliageHeight=cherry?number(foliage.get("height"),r):Math.max(4,height-number(foliage.get("trunk_height"),r));
        int radius=number(foliage.get("radius"),r);
        if(y< -63||y+height+1>64||!SculkHeight.caveSurfaceAllowed(y+height+1))return;
        int free=height;
        JsonObject minimum=config.getAsJsonObject("minimum_size");
        outer:for(int dy=0;dy<=height+1;dy++){
            int testRadius=minimum.get(dy<minimum.get("limit").getAsInt()?"lower_size":"upper_size").getAsInt();
            for(int dx=-testRadius;dx<=testRadius;dx++)for(int dz=-testRadius;dz<=testRadius;dz++){
                IBlockState block=c.get(x+dx,y+dy,z+dz);
                if(!(replaceable(features,c,x+dx,y+dy,z+dz)||features.matches(block,"minecraft:logs"))||!config.get("ignore_vines").getAsBoolean()&&block.getBlock()==net.minecraft.init.Blocks.VINE){free=dy-2;break outer;}
            }
        }
        if(free<height&&(!minimum.has("min_clipped_height")||free<minimum.get("min_clipped_height").getAsInt()))return;
        height=free;CaveTrees tree=new CaveTrees(c,r,config,features);
        BlockPos origin=new BlockPos(x,y,z);
        IBlockState dirt=c.get(x,y-1,z);
        if(config.get("force_dirt").getAsBoolean()||!features.matches(dirt,"minecraft:dirt")||dirt.getBlock()==net.minecraft.init.Blocks.GRASS||dirt.getBlock()==net.minecraft.init.Blocks.MYCELIUM) {
            if(c.set(x,y-1,z,features.provider(config.getAsJsonObject("dirt_provider"),r)))tree.otherBlocks.add(origin.down());
        }
        if(trunk.get("type").getAsString().equals("minecraft:cherry_trunk_placer")){

            int startMin=trunk.getAsJsonObject("branch_start_offset_from_top").get("min_inclusive").getAsInt();
            int startMax=trunk.getAsJsonObject("branch_start_offset_from_top").get("max_inclusive").getAsInt();
            int first=Math.max(0,height-1+startMin+r.nextInt(startMax-startMin+1));
            int second=Math.max(0,height-1+startMin+r.nextInt(startMax-startMin));if(second>=first)second++;
            int count=number(trunk.get("branch_count"),r),trunkHeight=count==3?height:count>=2?Math.max(first,second)+1:first+1;
            for(int dy=0;dy<trunkHeight;dy++)tree.placeLog(origin.up(dy),EnumFacing.Axis.Y);
            List<BlockPos> crowns=new ArrayList<>();if(count==3)crowns.add(origin.up(trunkHeight));
            EnumFacing side=CaveDetails.HORIZONTAL[r.nextInt(4)];
            crowns.add(tree.branch(origin,side,height,first,first<trunkHeight-1,trunk));
            if(count>=2)crowns.add(tree.branch(origin,side.getOpposite(),height,second,second<trunkHeight-1,trunk));
            
            radius--;for(BlockPos crown:crowns){
                BlockPos top=crown.up(number(foliage.get("offset"),r));
                tree.row(top,radius-2,foliageHeight-3,foliage);
                tree.row(top,radius-1,foliageHeight-4,foliage);
                for(int dy=foliageHeight-5;dy>=0;dy--)tree.row(top,radius,dy,foliage);
                tree.hangingRow(top,radius,-1,foliage);tree.hangingRow(top,radius-1,-2,foliage);
            }
        }else{

            for(int dy=0;dy<height;dy++)tree.placeLog(origin.up(dy),EnumFacing.Axis.Y);
            int offset=number(foliage.get("offset"),r),current=r.nextInt(2),limit=1,reset=0;
            for(int dy=offset;dy>=-foliageHeight;dy--){
                for(int dx=-current;dx<=current;dx++)for(int dz=-current;dz<=current;dz++)
                    if(current==0||Math.abs(dx)!=current||Math.abs(dz)!=current)tree.placeLeaf(origin.up(height).add(dx,dy,dz));
                if(current>=limit){current=reset;reset=1;limit=Math.min(limit+1,radius);}else current++;
            }
        }

        for(JsonElement entry:config.getAsJsonArray("decorators")){
            JsonObject decorator=entry.getAsJsonObject();if(!decorator.get("type").getAsString().equals("minecraft:attached_to_leaves"))throw new IllegalStateException("Unsupported DAD tree decorator "+decorator);
            List<BlockPos> shuffled=new ArrayList<>(tree.leaves);shuffled.sort(Comparator.comparingInt(BlockPos::getY));Collections.shuffle(shuffled,r);Set<BlockPos> excluded=new HashSet<>();
            int rx=decorator.get("exclusion_radius_xz").getAsInt(),ry=decorator.get("exclusion_radius_y").getAsInt();
            for(BlockPos pos:shuffled){
                JsonArray dirs=decorator.getAsJsonArray("directions");EnumFacing direction=EnumFacing.byName(dirs.get(r.nextInt(dirs.size())).getAsString());BlockPos attached=pos.offset(direction);
                if(excluded.contains(attached)||r.nextFloat()>=decorator.get("probability").getAsFloat())continue;
                boolean empty=true;for(int i=1;i<=decorator.get("required_empty_blocks").getAsInt();i++){BlockPos test=pos.offset(direction,i);empty&=c.air(test.getX(),test.getY(),test.getZ());}
                if(!empty)continue;
                for(BlockPos p:BlockPos.getAllInBox(attached.add(-rx,-ry,-rx),attached.add(rx,ry,rx)))excluded.add(p.toImmutable());
                if(c.set(attached.getX(),attached.getY(),attached.getZ(),features.provider(decorator.getAsJsonObject("block_provider"),r)))tree.otherBlocks.add(attached);
            }
        }
        c.updateTreeEdges(tree.updateLeaves());
    }
    private BlockPos branch(BlockPos origin,EnumFacing direction,int height,int start,boolean doubled,JsonObject trunk){
        int endY=height-1+number(trunk.get("branch_end_offset_from_top"),random);boolean extended=doubled||endY<start;
        int length=number(trunk.get("branch_horizontal_length"),random)+(extended?1:0);
        BlockPos end=origin.offset(direction,length).up(endY),cursor=origin.up(start);
        for(int i=0;i<(extended?2:1);i++){cursor=cursor.offset(direction);placeLog(cursor,direction.getAxis());}
        EnumFacing vertical=endY>start?EnumFacing.UP:EnumFacing.DOWN;
        while(!cursor.equals(end)){
            float chance=Math.abs(end.getY()-cursor.getY())/(float)distance(cursor,end);boolean up=random.nextFloat()<chance;
            cursor=cursor.offset(up?vertical:direction);placeLog(cursor,up?EnumFacing.Axis.Y:direction.getAxis());
        }return end.up();
    }
    private void placeLog(BlockPos p,EnumFacing.Axis axis){
        if(replaceable(features,c,p.getX(),p.getY(),p.getZ())){
            if(c.set(p.getX(),p.getY(),p.getZ(),LegacyBlocks.Stateful.with(features.provider(config.getAsJsonObject("trunk_provider"),random),"axis",axis.getName()))){
                logs.add(p);
                leaves.remove(p);
            }
        }
    }
    private Set<BlockPos> updateLeaves() {
        Set<BlockPos> occupied = new LinkedHashSet<>(otherBlocks);
        if (logs.isEmpty() && leaves.isEmpty()) return occupied;
        List<BlockPos> placed = new ArrayList<>(occupied);
        placed.addAll(logs);
        placed.addAll(leaves);
        BlockPos first = placed.get(0);
        StructureBoundingBox bounds = new StructureBoundingBox(first, first);
        for (BlockPos pos : placed) bounds.expandTo(new StructureBoundingBox(pos, pos));

        int maxDistance = LegacyBlocks.Leaves.MAX_DISTANCE;
        List<Set<BlockPos>> levels = new ArrayList<>(maxDistance);
        for (int i = 0; i < maxDistance; i++) levels.add(new LinkedHashSet<>());
        levels.get(0).addAll(logs);
        for (int distance = 0; distance < maxDistance;) {
            Iterator<BlockPos> positions = levels.get(distance).iterator();
            if (!positions.hasNext()) {
                distance++;
                continue;
            }
            BlockPos pos = positions.next();
            positions.remove();
            if (!occupied.add(pos)) continue;
            if (distance > 0) {
                IBlockState state = c.get(pos.getX(), pos.getY(), pos.getZ());
                c.set(pos.getX(), pos.getY(), pos.getZ(), state.withProperty(LegacyBlocks.Leaves.DISTANCE, distance));
            }
            int nextLevel = distance;
            for (EnumFacing side : EnumFacing.VALUES) {
                BlockPos adjacent = pos.offset(side);
                if (!bounds.isVecInside(adjacent) || occupied.contains(adjacent)) continue;
                IBlockState state = c.get(adjacent.getX(), adjacent.getY(), adjacent.getZ());
                if (!(state.getBlock() instanceof LegacyBlocks.Leaves)) continue;
                int nextDistance = Math.min(distance + 1, state.getValue(LegacyBlocks.Leaves.DISTANCE));
                if (nextDistance < maxDistance) {
                    levels.get(nextDistance).add(adjacent);
                    nextLevel = Math.min(nextLevel, nextDistance);
                }
            }
            distance = nextLevel;
        }
        return occupied;
    }
    private void row(BlockPos center,int radius,int dy,JsonObject config){
        for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++){
            int ax=Math.abs(dx),az=Math.abs(dz);
            if(dy==-1&&(ax==radius||az==radius)&&random.nextFloat()<config.get("wide_bottom_layer_hole_chance").getAsFloat())continue;
            boolean corner=ax==radius&&az==radius;
            if(radius>2?(corner||ax+az>radius*2-2&&random.nextFloat()<config.get("corner_hole_chance").getAsFloat()):corner&&random.nextFloat()<config.get("corner_hole_chance").getAsFloat())continue;
            placeLeaf(center.add(dx,dy,dz));
        }
    }
    private void hangingRow(BlockPos center,int radius,int dy,JsonObject config){
        row(center,radius,dy,config);
        for(EnumFacing side:CaveDetails.HORIZONTAL){
            BlockPos cursor=center.add(0,dy-1,0).offset(side.rotateY(),radius).offset(side,-radius);
            for(int i=-radius;i<radius;i++,cursor=cursor.offset(side)){
                if(leaves.contains(cursor.up())&&extension(center.down(),cursor,config.get("hanging_leaves_chance").getAsFloat()))
                    extension(center.down(),cursor.down(),config.get("hanging_leaves_extension_chance").getAsFloat());
            }
        }
    }
    private boolean extension(BlockPos anchor,BlockPos pos,float chance){return distance(anchor,pos)<7&&random.nextFloat()<=chance&&placeLeaf(pos);}
    private boolean placeLeaf(BlockPos p){
        if(!c.inside(p.getX(),p.getY(),p.getZ())||!replaceable(features,c,p.getX(),p.getY(),p.getZ()))return false;
        IBlockState leaf=features.provider(config.getAsJsonObject("foliage_provider"),random);
        leaf=LegacyBlocks.Stateful.with(leaf,"waterlogged",Boolean.toString(c.get(p.getX(),p.getY(),p.getZ()).getBlock()==net.minecraft.init.Blocks.WATER));
        if(!c.set(p.getX(),p.getY(),p.getZ(),leaf))return false;
        leaves.add(p);return true;
    }
    private static boolean replaceable(CaveFeatures f,CaveFeatures.Context c,int x,int y,int z){return c.air(x,y,z)||f.matches(c.get(x,y,z),"minecraft:replaceable_by_trees");}
    private static int distance(BlockPos a,BlockPos b){return Math.abs(a.getX()-b.getX())+Math.abs(a.getY()-b.getY())+Math.abs(a.getZ()-b.getZ());}
    private static int number(JsonElement e,Random random){if(e.isJsonPrimitive())return e.getAsInt();JsonObject o=e.getAsJsonObject();if(o.has("value"))o=o.getAsJsonObject("value");int min=o.get("min_inclusive").getAsInt();return min+random.nextInt(o.get("max_inclusive").getAsInt()-min+1);}
}
