package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.*;
import com.kyanite.deeperdarker.legacy.content.*;
import com.kyanite.deeperdarker.legacy.entity.*;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.*;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import sculk.core.world.*;

/** Source Wilson mazes and rooms, clipped into each unpublished destination chunk. */
public final class MazeStructure extends BufferedStructure {
    public final MazeLayout layout;
    private final Map<String,Palette> palette=new HashMap<>();
    private final List<Piece> cells=new ArrayList<>();
    private final CaveFeatures tags=new CaveFeatures();
    private static final IBlockState AIR=Blocks.AIR.getDefaultState();
    public MazeStructure(JsonObject settings,BlockPos origin,long seed){
        this(settings,origin,new Random(seed));
    }
    MazeStructure(JsonObject settings,BlockPos origin,Random random){
        super(Collections.emptyList(),origin);layout=new MazeLayout(settings,random);
        bounds.expandTo(new StructureBoundingBox(origin.getX(),origin.getY(),origin.getZ(),origin.getX()+layout.width*layout.size-1,origin.getY()+layout.height*layout.size-1,origin.getZ()+layout.depth*layout.size-1));
        for(Map.Entry<String,JsonElement> entry:settings.getAsJsonObject("palette").entrySet())palette.put(entry.getKey(),new Palette(entry.getValue().getAsJsonArray()));
        int firstStatueDistance=-1;
        for(int i:layout.positions){
            BlockPos pos=layout.pos(i);byte type=layout.tiles[i];if(type==MazeLayout.ROOM)continue;
            Cell cell=type==MazeLayout.WALL?null:new Cell();
            if(cell==null){cells.add(new Piece(i,null));continue;}
            cells.add(new Piece(i,cell));
            if(type==MazeLayout.START){cell.fill=pick("entrance",random);continue;}
            if(type==MazeLayout.END){cell.fill=pick("end",random);continue;}
            boolean floor=pos.getY()>0&&layout.get(pos.down())==MazeLayout.WALL;
            boolean corner=floor&&(layout.get(pos.east())==MazeLayout.WALL||layout.get(pos.west())==MazeLayout.WALL)&&(layout.get(pos.north())==MazeLayout.WALL||layout.get(pos.south())==MazeLayout.WALL);
            int distance=layout.distance[i];boolean statue=distance>=2&&(firstStatueDistance<0||firstStatueDistance==distance);
            if(corner&&(statue||random.nextFloat()<.01F)){cell.decoration=1;if(statue&&firstStatueDistance<0)firstStatueDistance=distance;continue;}
            if(floor&&layout.get(pos.east())==MazeLayout.WALL&&layout.get(pos.west())==MazeLayout.WALL&&layout.get(pos.north())==MazeLayout.WALL&&layout.get(pos.south())==MazeLayout.WALL){cell.decoration=2;cell.fill=pick("fluid",random);continue;}
            if(random.nextFloat()<.01F&&floor){
                for(EnumFacing face:CaveDetails.HORIZONTAL)if(layout.inside(pos.offset(face))&&layout.get(pos.offset(face))==MazeLayout.WALL){cell.decoration=3;cell.face=face;break;}
                if(cell.face==null)cells.remove(cells.size()-1);
                continue;
            }
            cell.fill=pick("path",random);
        }
    }
    @Override public int pieces(){return layout.tiles.length;}
    List<StructureBoundingBox> terrainPieces(int chunkX,int chunkZ){
        List<StructureBoundingBox> result=new ArrayList<>();
        int minX=(chunkX<<4)-12,minZ=(chunkZ<<4)-12;
        for(Piece piece:cells){
            StructureBoundingBox pieceBox=pieceBounds(layout.pos(piece.index),1,1,1);
            if(pieceBox.intersectsWith(minX,minZ,minX+39,minZ+39))result.add(pieceBox);
        }
        for(MazeLayout.Room room:layout.rooms){
            StructureBoundingBox pieceBox=pieceBounds(room.pos,room.width,room.height,room.depth);
            if(pieceBox.intersectsWith(minX,minZ,minX+39,minZ+39))result.add(pieceBox);
        }
        return result;
    }
    private StructureBoundingBox pieceBounds(BlockPos maze,int width,int height,int depth){
        int x=start.getX()+maze.getX()*layout.size,y=start.getY()+maze.getY()*layout.size,z=start.getZ()+maze.getZ()*layout.size;
        return new StructureBoundingBox(x,y,z,x+width*layout.size-1,y+height*layout.size-1,z+depth*layout.size-1);
    }
    @Override public void place(WorldServer world,SculkTerrainBuffer buffer){
        if(!bounds.intersectsWith(buffer.chunkX*16,buffer.chunkZ*16,buffer.chunkX*16+15,buffer.chunkZ*16+15))return;
        Random random=FeatureRandom.forFeature(world.getSeed(),buffer.chunkX,buffer.chunkZ,structureIndex,5);
        for(Piece piece:cells){
            BlockPos maze=layout.pos(piece.index);int mx=maze.getX(),my=maze.getY(),mz=maze.getZ();
            Cell cell=piece.cell;BlockPos base=start.add(mx*layout.size,my*layout.size,mz*layout.size);
            if(base.getX()>buffer.chunkX*16+15||base.getX()+layout.size<=buffer.chunkX*16||base.getZ()>buffer.chunkZ*16+15||base.getZ()+layout.size<=buffer.chunkZ*16)continue;
            for(int z=0;z<layout.size;z++)for(int y=0;y<layout.size;y++)for(int x=0;x<layout.size;x++){
                IBlockState state=cell==null?wall(mx,my,mz,x,y,z,random):cell.fill;
                BlockPos target=base.add(x,y,z);
                if(cell!=null){
                    if(cell.decoration==1&&x==layout.size/2&&z==layout.size/2&&y<2){
                        state=LegacyBlocks.Stateful.with(Content.block("return_statue").getDefaultState(),"half",y==0?"lower":"upper");
                        put(buffer,target,state);
                        if(y==0){NBTTagCompound n=new NBTTagCompound(),dest=new NBTTagCompound();BlockPos p=start.add(layout.entrance.getX()*layout.size+layout.size/2,layout.entrance.getY()*layout.size,layout.entrance.getZ()*layout.size+layout.size/2);dest.setInteger("x",p.getX());dest.setInteger("y",p.getY());dest.setInteger("z",p.getZ());n.setTag("teleport_pos",dest);tile(buffer,target,n);}continue;
                    }
                    if(cell.decoration==2){
                        if(!tags.matches(cell.fill,"deeperdarker:maze_cannot_hide_chest")&&x==layout.size/2&&z==layout.size/2&&y==0){chest(buffer,target,"deeperdarker:chests/bloomaze_secret",null,random);continue;}
                        if(y>Math.max(1,layout.size-2))state=AIR;
                    }
                    if(cell.decoration==3&&y==0&&x==layout.size/2+cell.face.getXOffset()*(layout.size/2)&&z==layout.size/2+cell.face.getZOffset()*(layout.size/2)){chest(buffer,target,"deeperdarker:chests/bloomaze_basic",cell.face.getOpposite(),random);continue;}
                }
                put(buffer,target,state);
            }
        }
        for(MazeLayout.Room room:layout.rooms)room(world,buffer,room,random);
    }
    private IBlockState wall(int mx,int my,int mz,int x,int y,int z,Random random){
        int ax=mx*layout.size+x,ay=my*layout.size+y,az=mz*layout.size+z,n=layout.size-1;
        if(ax==0||ay==0||az==0||ax==layout.width*layout.size-1||ay==layout.height*layout.size-1||az==layout.depth*layout.size-1)return pick("structure_cover",random);
        int boundary=(x==0||x==n?1:0)+(y==0||y==n?1:0)+(z==0||z==n?1:0);
        return pick(boundary==3?"wall_corner":boundary==0?"wall_center":boundary==1?"wall_face":"wall_edge",random);
    }
    private void room(WorldServer world,SculkTerrainBuffer buffer,MazeLayout.Room room,Random random){
        int w=room.width*layout.size,h=room.height*layout.size,d=room.depth*layout.size;BlockPos base=start.add(room.pos.getX()*layout.size,room.pos.getY()*layout.size,room.pos.getZ()*layout.size);
        if(base.getX()>buffer.chunkX*16+15||base.getX()+w<=buffer.chunkX*16||base.getZ()>buffer.chunkZ*16+15||base.getZ()+d<=buffer.chunkZ*16)return;

        for(int z=0;z<d;z++)for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            IBlockState state=AIR;BlockPos pos=base.add(x,y,z);boolean center=x==w/2&&z==d/2;
            switch(room.type){
                case "deeperdarker:gloomaze/boss_room":if(Math.abs(x-w/2)<=2&&Math.abs(z-d/2)<=2&&y==0)state=pick("wall_corner",random);break;
                case "deeperdarker:oak_tree_room":
                    if(center&&(y==0&&room.options.has("secret_loot_table")||y==4&&room.options.has("leaves_loot_table"))){chest(buffer,pos,room.options.get(y==0?"secret_loot_table":"leaves_loot_table").getAsString(),null,random);continue;}
                    if(Math.abs(x-w/2)<=1&&Math.abs(z-d/2)<=1&&y==0)state=Blocks.GRASS.getDefaultState();
                    else if(center&&y>=1&&y<=4)state=Blocks.LOG.getDefaultState();
                    else if(Math.abs(x-w/2)<=2&&Math.abs(z-d/2)<=2&&(y==3||y==4)||(x-w/2)*(x-w/2)+(y-5)*(y-5)+(z-d/2)*(z-d/2)<=2)state=Blocks.LEAVES.getDefaultState().withProperty(BlockLeaves.DECAYABLE,false).withProperty(BlockLeaves.CHECK_DECAY,false);
                    break;
                case "deeperdarker:creeper_room":
                    if((((y==4||y==1)&&Math.abs(x-w/2)==1)||(y==3&&x==w/2)||(y==2&&Math.abs(x-w/2)<=1))&&z==d/2-1)state=Blocks.STAINED_HARDENED_CLAY.getStateFromMeta(15);
                    else if(Math.abs(x-w/2)<=1&&Math.abs(z-d/2)<=1&&y<=5)state=Blocks.STAINED_HARDENED_CLAY.getStateFromMeta(13);break;
                case "deeperdarker:egg_room":if(Math.abs(x-w/2)<=1&&Math.abs(z-d/2)<=1&&y<=3)state=Blocks.WOOL.getStateFromMeta(13);break;
                case "deeperdarker:nether_portal_room":if(z==d/2&&Math.abs(x-w/2)<=2&&y<=5&&!(Math.abs(x-w/2)<=1&&y>=1&&y<=4))state=Blocks.OBSIDIAN.getDefaultState();break;
                case "deeperdarker:bloomaze/boss_room":break;
                default:throw new IllegalArgumentException("Unknown maze room "+room.type);
            }
            put(buffer,pos,state);
        }
        if(room.type.endsWith("/boss_room")){
            BlockPos pos=base.add(w/2,room.type.contains("gloomaze")?1:0,d/2);
            if(belongs(buffer,pos)){GolemBoss boss=room.type.contains("gloomaze")?new OvercastVessel(world):new BloomingGolem(world);boss.setLocationAndAngles(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);boss.home(pos);boss.onInitialSpawn(world.getDifficultyForLocation(pos),null);buffer.entity(boss);}
        }
    }
    private void chest(SculkTerrainBuffer buffer,BlockPos pos,String table,EnumFacing face,Random random){
        if(!belongs(buffer,pos)||buffer.get(pos.getX()&15,SculkHeight.toSourceY(pos.getY()),pos.getZ()&15).getBlock()==Blocks.CHEST)return;
        if(face==null)face=chestFacing(buffer,pos);
        put(buffer,pos,Blocks.CHEST.getDefaultState().withProperty(BlockChest.FACING,face));NBTTagCompound data=new NBTTagCompound();data.setString("LootTable",table);data.setLong("LootTableSeed",random.nextLong());tile(buffer,pos,data);
    }
    private static boolean belongs(SculkTerrainBuffer buffer,BlockPos pos){return (pos.getX()>>4)==buffer.chunkX&&(pos.getZ()>>4)==buffer.chunkZ&&SculkHeight.toSourceY(pos.getY())>-64&&SculkHeight.toSourceY(pos.getY())<SculkHeight.undergroundRoofSourceY();}
    private static void put(SculkTerrainBuffer buffer,BlockPos pos,IBlockState state){if(belongs(buffer,pos))buffer.set(pos.getX()&15,SculkHeight.toSourceY(pos.getY()),pos.getZ()&15,state);}
    private static void tile(SculkTerrainBuffer buffer,BlockPos pos,NBTTagCompound data){if(belongs(buffer,pos))buffer.blockEntity(pos.getX()&15,SculkHeight.toSourceY(pos.getY()),pos.getZ()&15,data);}
    private IBlockState pick(String name,Random random){return palette.get(name).pick(random);}
    int structureIndex;
    private static EnumFacing chestFacing(SculkTerrainBuffer buffer,BlockPos pos){
        EnumFacing solid=null;
        for(EnumFacing side:CaveDetails.HORIZONTAL){BlockPos p=pos.offset(side);if((p.getX()>>4)!=buffer.chunkX||(p.getZ()>>4)!=buffer.chunkZ)continue;
            IBlockState state=buffer.get(p.getX()&15,SculkHeight.toSourceY(p.getY()),p.getZ()&15);
            if(state.getBlock()==Blocks.CHEST)return EnumFacing.NORTH;
            if(state.isFullCube()){if(solid!=null){solid=null;break;}solid=side;}
        }
        if(solid!=null)return solid.getOpposite();
        EnumFacing side=EnumFacing.NORTH;
        if(solidAt(buffer,pos.offset(side)))side=side.getOpposite();
        if(solidAt(buffer,pos.offset(side)))side=side.rotateY();
        if(solidAt(buffer,pos.offset(side)))side=side.getOpposite();
        return side;
    }
    private static boolean solidAt(SculkTerrainBuffer b,BlockPos p){return (p.getX()>>4)==b.chunkX&&(p.getZ()>>4)==b.chunkZ&&b.get(p.getX()&15,SculkHeight.toSourceY(p.getY()),p.getZ()&15).isFullCube();}
    private static final class Piece{final int index;final Cell cell;Piece(int i,Cell c){index=i;cell=c;}}
    private static final class Cell{IBlockState fill=AIR;int decoration;EnumFacing face;}
    private static final class Palette{
        final List<IBlockState> states=new ArrayList<>();final List<Integer> weights=new ArrayList<>();int total;
        Palette(JsonArray a){for(JsonElement e:a){JsonObject entry=e.getAsJsonObject(),d=entry.getAsJsonObject("data");NBTTagCompound n=new NBTTagCompound(),p=new NBTTagCompound();n.setString("Name",d.get("Name").getAsString());if(d.has("Properties"))for(Map.Entry<String,JsonElement> property:d.getAsJsonObject("Properties").entrySet())p.setString(property.getKey(),property.getValue().getAsString());n.setTag("Properties",p);states.add(TemplateData.state(n));int weight=entry.get("weight").getAsInt();weights.add(weight);total+=weight;}if(total<=0)throw new IllegalArgumentException("Empty maze palette");}
        IBlockState pick(Random random){int value=random.nextInt(total);for(int i=0;i<states.size();i++){value-=weights.get(i);if(value<0)return states.get(i);}throw new AssertionError();}
    }
}
