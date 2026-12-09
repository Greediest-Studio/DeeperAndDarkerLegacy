package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.*;
import java.util.*;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

/** Java 8 port of upstream's room reservation and loop-erased Wilson walks. */
public final class MazeLayout {
    public static final byte WALL=0,PATH=1,ROOM=2,ENTRANCE=3,START=4,END=5;
    public final int width,height,depth,size;
    public final byte[] tiles;
    public final int[] distance;
    public final List<Room> rooms=new ArrayList<>();
    public final List<Integer> positions=new ArrayList<>();
    public final BlockPos entrance=new BlockPos(1,1,0);
    private final List<Integer> remaining=new ArrayList<>();
    public MazeLayout(JsonObject settings,Random random){
        width=settings.get("width").getAsInt();height=settings.get("maxFloeHeight").getAsInt();depth=settings.get("depth").getAsInt();size=settings.get("tile_size").getAsInt();
        if(width<3||height<3||depth<3||width>128||height>128||depth>128||(width&1)==0||(height&1)==0||(depth&1)==0)throw new IllegalArgumentException("Invalid maze dimensions");
        tiles=new byte[width*height*depth];distance=new int[tiles.length];
        for(int z=1;z<depth;z+=2)for(int y=1;y<height;y+=2)for(int x=1;x<width;x+=2)remaining.add(index(x,y,z));
        if(settings.has("rooms")){
            List<JsonObject> entries=new ArrayList<>();for(JsonElement e:settings.getAsJsonArray("rooms")){JsonObject room=e.getAsJsonObject();if(room.has("required")&&room.get("required").getAsBoolean())entries.add(0,room);else entries.add(room);}
            for(int i=0;i<entries.size();i++)reserve(entries.get(i),random,i);
        }
        if(remaining.isEmpty())throw new IllegalArgumentException("Maze rooms leave no path cells");
        int root=remaining.remove(random.nextInt(remaining.size()));tiles[root]=PATH;distance[root]=-1;
        while(!remaining.isEmpty())walk(random);
        tiles[index(entrance)]=START;
        if(settings.has("make_exit")&&settings.get("make_exit").getAsBoolean()){int end=index(width-2,height-2,depth-1);tiles[end]=END;distance[end]=1;}
        for(int i=0;i<tiles.length;i++)if(tiles[i]==PATH)distance[i]=-1;else positions.add(i);
        positions.add(index(entrance));
        ArrayDeque<Integer> queue=new ArrayDeque<>();queue.add(index(entrance));distance[index(entrance)]=0;
        while(!queue.isEmpty()){
            int current=queue.remove();BlockPos p=pos(current);
            for(EnumFacing face:EnumFacing.values()){
                BlockPos next=p.offset(face);if(!inside(next))continue;int i=index(next);
                if(tiles[i]==PATH&&distance[i]==-1){distance[i]=distance[current]+1;queue.add(i);positions.add(i);}
            }
        }

    }
    private void reserve(JsonObject entry,Random random,int roomIndex){
        JsonObject options=entry.getAsJsonObject("options");String type=options.get("type").getAsString();
        int w=type.endsWith("bloomaze/boss_room")?1:type.endsWith("gloomaze/boss_room")?7:3,h=w==7?3:w,d=w;
        BlockPos selected=null;
        if(entry.has("position")){JsonArray a=entry.getAsJsonArray("position");selected=new BlockPos(a.get(0).getAsInt(),a.get(1).getAsInt(),a.get(2).getAsInt());if(!fits(selected,w,h,d))throw new IllegalArgumentException("Required maze room does not fit "+type);}
        else{
            List<Integer> candidates=new ArrayList<>();for(int i:remaining){BlockPos p=pos(i);if(p.getX()>=3||p.getY()>=3||p.getZ()>=3)candidates.add(i);}
            for(int attempt=0;attempt<10&&!candidates.isEmpty();attempt++){BlockPos p=pos(candidates.get(random.nextInt(candidates.size())));if(fits(p,w,h,d)){selected=p;break;}}
            if(selected==null&&entry.has("required")&&entry.get("required").getAsBoolean())for(int i:candidates)if(fits(pos(i),w,h,d)){selected=pos(i);break;}
            if(selected==null){if(entry.has("required")&&entry.get("required").getAsBoolean())throw new IllegalArgumentException("No space for required maze room "+type);return;}
        }
        Room room=new Room(type,options,selected,w,h,d);rooms.add(room);
        List<BlockPos> entrances=new ArrayList<>();
        for(int z=selected.getZ();z<selected.getZ()+d;z++)for(int y=selected.getY();y<selected.getY()+h;y++)for(int x=selected.getX();x<selected.getX()+w;x++){
            int index=index(x,y,z);tiles[index]=ROOM;distance[index]=roomIndex;remaining.remove((Integer)index);
            if(x==selected.getX()||x==selected.getX()+w-1||y==selected.getY()||y==selected.getY()+h-1||z==selected.getZ()||z==selected.getZ()+d-1)
                for(EnumFacing face:new HashSet<>(Arrays.asList(CaveDetails.HORIZONTAL))){BlockPos next=new BlockPos(x,y,z).offset(face,2);if(inside(next)&&!room.contains(next)&&(next.getX()&1)==1&&(next.getY()&1)==1&&(next.getZ()&1)==1&&get(next)!=ROOM)entrances.add(new BlockPos(x,y,z).offset(face));}
        }
        if(entrances.isEmpty())throw new IllegalArgumentException("Maze room has no entrance "+type);
        room.entrance=entrances.get(random.nextInt(entrances.size()));tiles[index(room.entrance)]=ENTRANCE;distance[index(room.entrance)]=roomIndex;
    }
    private boolean fits(BlockPos p,int w,int h,int d){
        if(p.getX()+w>width-1||p.getY()+h>height-1||p.getZ()+d>depth-1)return false;
        for(int z=p.getZ();z<p.getZ()+d;z++)for(int y=p.getY();y<p.getY()+h;y++)for(int x=p.getX();x<p.getX()+w;x++)if(tiles[index(x,y,z)]==ROOM)return false;return true;
    }
    private void walk(Random random){
        int current=remaining.get(random.nextInt(remaining.size()));List<Integer> walk=new ArrayList<>();Map<Integer,Integer> visited=new HashMap<>();
        walk.add(current);visited.put(current,0);int iterations=0;
        while(tiles[current]!=PATH){
            if(++iterations>5000000)throw new IllegalStateException("Maze walk cannot reach connected paths");
            List<EnumFacing> directions=new ArrayList<>(Arrays.asList(EnumFacing.values()));Collections.shuffle(directions,random);
            int next=-1,previous=walk.size()>1?walk.get(walk.size()-2):-1;
            for(EnumFacing face:directions){BlockPos p=pos(current).offset(face,2);if(!inside(p)||p.getX()>=width-1||p.getY()>=height-1||p.getZ()>=depth-1||get(p)==ROOM)continue;int candidate=index(p);if(candidate!=previous){next=candidate;break;}}
            if(next<0)throw new IllegalStateException("Isolated maze path cell");
            Integer loop=visited.get(next);
            if(loop!=null){while(walk.size()>loop+1)visited.remove(walk.remove(walk.size()-1));}
            else{visited.put(next,walk.size());walk.add(next);}
            current=next;
        }
        for(int i=0;i<walk.size();i++){
            int cell=walk.get(i);tiles[cell]=PATH;distance[cell]=-1;remaining.remove((Integer)cell);
            if(i>0){BlockPos a=pos(walk.get(i-1)),b=pos(cell);tiles[index((a.getX()+b.getX())/2,(a.getY()+b.getY())/2,(a.getZ()+b.getZ())/2)]=PATH;}
        }
    }
    public byte get(BlockPos p){return inside(p)?tiles[index(p)]:WALL;}
    public byte get(int x,int y,int z){return get(new BlockPos(x,y,z));}
    public boolean inside(BlockPos p){return p.getX()>=0&&p.getY()>=0&&p.getZ()>=0&&p.getX()<width&&p.getY()<height&&p.getZ()<depth;}
    public int index(BlockPos p){return index(p.getX(),p.getY(),p.getZ());}
    public int index(int x,int y,int z){return (z*height+y)*width+x;}
    public BlockPos pos(int i){return new BlockPos(i%width,i/width%height,i/(width*height));}
    public static final class Room {
        public final String type;public final JsonObject options;public final BlockPos pos;public final int width,height,depth;public BlockPos entrance;
        Room(String type,JsonObject options,BlockPos pos,int w,int h,int d){this.type=type;this.options=options;this.pos=pos;width=w;height=h;depth=d;}
        public boolean contains(BlockPos p){return p.getX()>=pos.getX()&&p.getY()>=pos.getY()&&p.getZ()>=pos.getZ()&&p.getX()<pos.getX()+width&&p.getY()<pos.getY()+height&&p.getZ()<pos.getZ()+depth;}
    }
}
