package com.kyanite.deeperdarker.legacy.world;

import com.google.gson.JsonObject;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.IntBinaryOperator;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.template.Template;
import xy177.farmersfuturedelight.common.worldgen.FFDJigsawPlacement;

/** The 1.20.1 rigid-pool layout used by all five Otherside jigsaws. */
final class OthersideJigsaw {
    private static final ResourceLocation EMPTY=new ResourceLocation("minecraft:empty");
    private static final String FFD=FFDJigsawPlacement.class.getName();
    private static final Class<?> CONTEXT=type("Context"), POOL=type("Pool"), ELEMENT=type("Element"),
            PIECE=type("Piece"), CONNECTOR=type("Connector");
    private static final Constructor<?> CONTEXT_CTOR=constructor(CONTEXT,WorldServer.class,BlockPos.class,IntBinaryOperator.class),
            PIECE_CTOR=constructor(PIECE,ELEMENT,Template.class,Rotation.class,BlockPos.class),
            SAVE=constructor(FFDJigsawPlacement.SavedPiece.class,PIECE,long.class);
    private static final Method GET_POOL=method(CONTEXT,"pool",ResourceLocation.class),
            GET_TEMPLATE=method(CONTEXT,"template",ELEMENT),
            MAX_HEIGHT=method(CONTEXT,"poolHeight",ResourceLocation.class),
            CHOOSE=method(POOL,"random",Random.class), SHUFFLE=method(POOL,"shuffled",Random.class),
            IS_EMPTY=method(ELEMENT,"isEmpty"), CONNECT=method(PIECE,"connectors",Random.class),
            READ_CONNECTORS=method(FFDJigsawPlacement.class,"connectors",Template.class,Rotation.class,BlockPos.class,Random.class),
            ATTACH=method(CONNECTOR,"canAttach",CONNECTOR);
    private static final Field FALLBACK=field(POOL,"fallback"), TERRAIN_MATCHING=field(ELEMENT,"terrainMatching"),
            BOUNDS=field(PIECE,"bounds"), DELTA=field(PIECE,"groundDelta"), JUNCTIONS=field(PIECE,"junctions"),
            POSITION=field(CONNECTOR,"position"), FRONT=field(CONNECTOR,"front"), TARGET_POOL=field(CONNECTOR,"pool");

    static BufferedStructure plan(WorldServer world,JsonObject definition,BlockPos start,Random random)
            throws ReflectiveOperationException {
        if(definition.has("start_jigsaw_name")||definition.has("project_start_to_heightmap"))
            throw new IllegalArgumentException("Otherside source jigsaws require an unprojected start");
        Object context=CONTEXT_CTOR.newInstance(world,start,(IntBinaryOperator)(x,z)->start.getY());
        Object initialPool=GET_POOL.invoke(context,new ResourceLocation(definition.get("start_pool").getAsString()));
        Rotation rotation=Rotation.values()[random.nextInt(Rotation.values().length)];
        Object element=CHOOSE.invoke(initialPool,random);
        if(element==null||(boolean)IS_EMPTY.invoke(element))return new BufferedStructure(Collections.emptyList(),start);
        int maxDepth=definition.get("size").getAsInt();
        int maxDistance=definition.get("max_distance_from_center").getAsInt();
        boolean expand=definition.get("use_expansion_hack").getAsBoolean();
        Object root=createPiece(element,template(context,element),rotation,start.down());
        StructureBoundingBox rootBox=bounds(root);
        int centerX=(rootBox.minX+rootBox.maxX)/2,centerZ=(rootBox.minZ+rootBox.maxZ)/2;
        BlockPos generationPoint=new BlockPos(centerX,start.getY(),centerZ);
        Space exterior=new Space(new StructureBoundingBox(centerX-maxDistance,start.getY()-maxDistance,centerZ-maxDistance,
                centerX+maxDistance,start.getY()+maxDistance,centerZ+maxDistance));
        exterior.occupied.add(rootBox);
        List<StructureComponent> pieces=new ArrayList<>();
        List<Object> accepted=new ArrayList<>();
        accepted.add(root);
        Deque<Expansion> pending=new ArrayDeque<>();
        if(maxDepth>0)pending.add(new Expansion(root,exterior,0));
        while(!pending.isEmpty()){
            Expansion current=pending.removeFirst();
            StructureBoundingBox parentBox=bounds(current.piece);
            Space interior=new Space(parentBox);
            for(Object source:connectors(current.piece,random)){
                BlockPos sourcePos=(BlockPos)POSITION.get(source);
                EnumFacing facing=(EnumFacing)FRONT.get(source);
                BlockPos attachment=sourcePos.offset(facing);
                Space space=parentBox.isVecInside(attachment)?interior:current.space;
                Object pool=GET_POOL.invoke(context,TARGET_POOL.get(source));
                List<Object> candidates=current.depth==maxDepth?new ArrayList<>():shuffled(pool,random);
                candidates.addAll(shuffled(GET_POOL.invoke(context,FALLBACK.get(pool)),random));
                boolean placed=false;
                for(Object candidate:candidates){
                    if((boolean)IS_EMPTY.invoke(candidate))break;
                    Template template=template(context,candidate);
                    List<Rotation> rotations=new ArrayList<>(Arrays.asList(Rotation.values()));
                    Collections.shuffle(rotations,random);
                    for(Rotation childRotation:rotations){
                        List<?> childConnectors=(List<?>)READ_CONNECTORS.invoke(null,template,childRotation,BlockPos.ORIGIN,random);
                        StructureBoundingBox local=bounds(createPiece(candidate,template,childRotation,BlockPos.ORIGIN));
                        int extension=expand&&local.getYSize()<=16?extension(context,childConnectors,local):0;
                        for(Object target:childConnectors){
                            if(!(boolean)ATTACH.invoke(source,target))continue;
                            BlockPos targetPos=(BlockPos)POSITION.get(target);
                            Object child=createPiece(candidate,template,childRotation,attachment.subtract(targetPos));
                            StructureBoundingBox childBox=bounds(child);
                            if(extension>0)childBox.maxY=childBox.minY+Math.max(extension+1,childBox.maxY-childBox.minY);
                            if(!space.accepts(childBox))continue;
                            int sourceY=sourcePos.getY()-parentBox.minY;
                            int deltaY=sourceY-targetPos.getY()+facing.getYOffset();
                            int parentGround=DELTA.getInt(current.piece);
                            int childGround=parentGround-deltaY;
                            DELTA.setInt(child,childGround);
                            junctions(current.piece).add(new BlockPos(attachment.getX(),sourcePos.getY()-sourceY+parentGround,attachment.getZ()));
                            junctions(child).add(new BlockPos(sourcePos.getX(),sourcePos.getY()-targetPos.getY()+childGround,sourcePos.getZ()));
                            space.occupied.add(childBox);
                            accepted.add(child);
                            if(current.depth+1<=maxDepth)pending.addLast(new Expansion(child,space,current.depth+1));
                            placed=true;
                            break;
                        }
                        if(placed)break;
                    }
                    if(placed)break;
                }
            }
        }
        for(Object piece:accepted)pieces.add((StructureComponent)SAVE.newInstance(piece,0L));
        return new BufferedStructure(pieces,generationPoint);
    }

    private static Template template(Object context,Object element)throws ReflectiveOperationException{
        if(TERRAIN_MATCHING.getBoolean(element))throw new IllegalArgumentException("Unexpected terrain-matching Otherside pool");
        return (Template)GET_TEMPLATE.invoke(context,element);
    }
    private static int extension(Object context,List<?> connectors,StructureBoundingBox local)throws ReflectiveOperationException{
        int max=0;
        for(Object connector:connectors){
            BlockPos pos=(BlockPos)POSITION.get(connector);
            if(!local.isVecInside(pos.offset((EnumFacing)FRONT.get(connector))))continue;
            ResourceLocation id=(ResourceLocation)TARGET_POOL.get(connector);
            Object pool=GET_POOL.invoke(context,id);
            if(!id.equals(EMPTY))max=Math.max(max,(int)MAX_HEIGHT.invoke(context,id));
            max=Math.max(max,(int)MAX_HEIGHT.invoke(context,FALLBACK.get(pool)));
        }
        return max;
    }
    private static Object createPiece(Object element,Template template,Rotation rotation,BlockPos origin)throws ReflectiveOperationException{
        return PIECE_CTOR.newInstance(element,template,rotation,origin);
    }
    private static StructureBoundingBox bounds(Object piece)throws IllegalAccessException{return (StructureBoundingBox)BOUNDS.get(piece);}
    private static List<?> connectors(Object piece,Random random)throws ReflectiveOperationException{return (List<?>)CONNECT.invoke(piece,random);}
    @SuppressWarnings("unchecked")
    private static List<Object> shuffled(Object pool,Random random)throws ReflectiveOperationException{return (List<Object>)SHUFFLE.invoke(pool,random);}
    @SuppressWarnings("unchecked")
    private static List<BlockPos> junctions(Object piece)throws IllegalAccessException{return (List<BlockPos>)JUNCTIONS.get(piece);}

    // Integer boxes make the source's 0.25-block deflation equivalent to
    // inclusive containment and disjointness of occupied block coordinates.
    private static final class Space {
        final StructureBoundingBox enclosing;
        final List<StructureBoundingBox> occupied=new ArrayList<>();
        Space(StructureBoundingBox enclosing){this.enclosing=enclosing;}
        boolean accepts(StructureBoundingBox b){
            if(b.minX<enclosing.minX||b.minY<enclosing.minY||b.minZ<enclosing.minZ||
                    b.maxX>enclosing.maxX||b.maxY>enclosing.maxY||b.maxZ>enclosing.maxZ)return false;
            for(StructureBoundingBox used:occupied)if(used.intersectsWith(b))return false;
            return true;
        }
    }
    private static final class Expansion {
        final Object piece;final Space space;final int depth;
        Expansion(Object piece,Space space,int depth){this.piece=piece;this.space=space;this.depth=depth;}
    }
    private static Class<?> type(String name){
        try{return Class.forName(FFD+"$"+name);}
        catch(ClassNotFoundException e){throw new ExceptionInInitializerError(e);}
    }
    private static Method method(Class<?> type,String name,Class<?>... args){
        try{Method method=type.getDeclaredMethod(name,args);method.setAccessible(true);return method;}
        catch(ReflectiveOperationException e){throw new ExceptionInInitializerError(e);}
    }
    private static Field field(Class<?> type,String name){
        try{Field field=type.getDeclaredField(name);field.setAccessible(true);return field;}
        catch(ReflectiveOperationException e){throw new ExceptionInInitializerError(e);}
    }
    private static Constructor<?> constructor(Class<?> type,Class<?>... args){
        try{Constructor<?> constructor=type.getDeclaredConstructor(args);constructor.setAccessible(true);return constructor;}
        catch(ReflectiveOperationException e){throw new ExceptionInInitializerError(e);}
    }
}
