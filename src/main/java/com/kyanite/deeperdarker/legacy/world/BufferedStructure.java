package com.kyanite.deeperdarker.legacy.world;

import java.lang.reflect.*;
import java.util.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.structure.*;
import net.minecraft.world.gen.structure.template.*;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import sculk.core.world.*;
import xy177.farmersfuturedelight.common.block.BlockJigsaw;
import xy177.farmersfuturedelight.common.worldgen.FFDJigsawPlacement;

/** Places Otherside structure pieces into unpublished chunks. */
public class BufferedStructure {
    private static final Method BLOCKS, APPLY_PROCESSOR;
    private static final Field PIECE, TEMPLATE, ORIGIN, ROTATION, SOURCE, LAYERS, IGNORE_AIR, PROJECTED, PROCESSORS;
    private static final Class<?> PROCESSED, LAYERED;
    static {
        try {
            Class<?> outer=FFDJigsawPlacement.class;
            Class<?> piece=Class.forName(outer.getName()+"$Piece");
            PROCESSED=Class.forName(outer.getName()+"$ProcessedTemplate");
            LAYERED=Class.forName(outer.getName()+"$LayeredTemplate");
            BLOCKS=outer.getDeclaredMethod("blocks",Template.class);BLOCKS.setAccessible(true);
            Class<?> processor=Class.forName(outer.getPackage().getName()+".FFDStructureProcessors$Processor");
            APPLY_PROCESSOR=processor.getDeclaredMethod("apply",World.class,BlockPos.class,Template.BlockInfo.class);
            APPLY_PROCESSOR.setAccessible(true);
            PIECE=field(FFDJigsawPlacement.SavedPiece.class,"piece");TEMPLATE=field(piece,"template");ORIGIN=field(piece,"origin");ROTATION=field(piece,"rotation");
            SOURCE=field(PROCESSED,"source");LAYERS=field(LAYERED,"layers");IGNORE_AIR=field(PROCESSED,"ignoreAir");PROJECTED=field(PROCESSED,"terrainMatching");
            PROCESSORS=field(PROCESSED,"processors");
        }catch(ReflectiveOperationException e){throw new ExceptionInInitializerError(e);}
    }
    private static Field field(Class<?> owner,String name)throws ReflectiveOperationException{Field f=owner.getDeclaredField(name);f.setAccessible(true);return f;}
    private final List<StructureComponent> pieces;
    public final StructureBoundingBox bounds;
    public final BlockPos start;
    protected BufferedStructure(List<StructureComponent> pieces,BlockPos start){
        this.pieces=pieces;this.start=start;bounds=StructureBoundingBox.getNewBoundingBox();
        for(StructureComponent piece:pieces)bounds.expandTo(piece.getBoundingBox());
    }
    public static BufferedStructure plan(WorldServer world,com.google.gson.JsonObject definition,BlockPos start,Random random){
        try{
            return OthersideJigsaw.plan(world,definition,start,random);
        }catch(ReflectiveOperationException e){throw failure(e);}
    }
    public int pieces(){return pieces.size();}
    /** Lowest piece at a column; attached upper floors do not need separate foundations. */
    private int foundationY(int x,int z){
        if(this instanceof MazeStructure)return bounds.minY;
        int y=Integer.MAX_VALUE;
        for(StructureComponent piece:pieces){StructureBoundingBox b=piece.getBoundingBox();if(x>=b.minX&&x<=b.maxX&&z>=b.minZ&&z<=b.maxZ)y=Math.min(y,b.minY);}
        return y;
    }
    public boolean supported(java.util.function.Function<BlockPos,IBlockState> terrain,int shift,int maxDrop){
        if(bounds.minY+shift<=SculkHeight.minY()||bounds.maxY+shift>=SculkHeight.undergroundRoofY())return false;
        boolean checked=false;
        // Cheap grid rejection first, followed by every column for accepted candidates.
        for(int x=bounds.minX;x<=bounds.maxX;x+=3)for(int z=bounds.minZ;z<=bounds.maxZ;z+=3){
            int y=foundationY(x,z);if(y==Integer.MAX_VALUE)continue;checked=true;
            boolean support=false;
            for(int depth=1;depth<=maxDrop;depth++){
                IBlockState state=terrain.apply(new BlockPos(x,y+shift-depth,z));
                if(state.getMaterial().isLiquid())return false;
                if(state.isFullCube()&&state.getMaterial().blocksMovement()){support=true;break;}
            }
            if(!support)return false;
        }
        if(!checked)return false;
        for(int x=bounds.minX;x<=bounds.maxX;x++)for(int z=bounds.minZ;z<=bounds.maxZ;z++){
            int y=foundationY(x,z);if(y==Integer.MAX_VALUE)continue;
            boolean support=false;
            for(int depth=1;depth<=maxDrop;depth++){
                IBlockState state=terrain.apply(new BlockPos(x,y+shift-depth,z));
                if(state.getMaterial().isLiquid())return false;
                if(state.isFullCube()&&state.getMaterial().blocksMovement()){support=true;break;}
            }
            if(!support)return false;
        }
        return true;
    }
    public void foundations(SculkTerrainBuffer buffer){
        IBlockState rock=com.kyanite.deeperdarker.legacy.content.Content.block("sculk_stone").getDefaultState();
        for(int x=Math.max(bounds.minX,buffer.chunkX*16);x<=Math.min(bounds.maxX,buffer.chunkX*16+15);x++)
            for(int z=Math.max(bounds.minZ,buffer.chunkZ*16);z<=Math.min(bounds.maxZ,buffer.chunkZ*16+15);z++){
                int base=foundationY(x,z);if(base==Integer.MAX_VALUE)continue;
                int source=SculkHeight.toSourceY(base)-1;
                for(int depth=0;depth<12&&source-depth>-64;depth++){
                    IBlockState existing=buffer.get(x&15,source-depth,z&15);
                    if(existing.getMaterial().blocksMovement())break;
                    buffer.set(x&15,source-depth,z&15,rock);
                }
            }
    }
    @SuppressWarnings({"unchecked","rawtypes"})
    static xy177.farmersfuturedelight.common.worldgen.FFDStructureBeard beard(List<BufferedStructure> structures,int cx,int cz){
        if(structures.isEmpty())return xy177.farmersfuturedelight.common.worldgen.FFDStructureBeard.EMPTY;
        try{
            Class<?> builderType=Class.forName("xy177.farmersfuturedelight.common.worldgen.FFDStructureBeard$Builder"),adjustment=Class.forName("xy177.farmersfuturedelight.common.worldgen.FFDStructureBeard$Adjustment");
            Constructor<?> constructor=builderType.getDeclaredConstructor(int.class,int.class,int.class,int.class);constructor.setAccessible(true);
            Object builder=constructor.newInstance(cx,cz,SculkHeight.minY(),SculkHeight.undergroundRoofY());
            Method add=FFDJigsawPlacement.SavedPiece.class.getDeclaredMethod("addTerrain",builderType,adjustment);add.setAccessible(true);
            Object box=Enum.valueOf((Class)adjustment,"BOX");
            Method solid=builderType.getDeclaredMethod("piece",StructureBoundingBox.class,int.class,adjustment);solid.setAccessible(true);
            for(BufferedStructure structure:structures){
                if(structure instanceof MazeStructure)for(StructureBoundingBox bounds:((MazeStructure)structure).terrainPieces(cx,cz))solid.invoke(builder,bounds,0,box);
                else for(StructureComponent piece:structure.pieces)add.invoke(piece,builder,box);
            }
            Method build=builderType.getDeclaredMethod("build");build.setAccessible(true);
            return (xy177.farmersfuturedelight.common.worldgen.FFDStructureBeard)build.invoke(builder);
        }catch(ReflectiveOperationException e){throw failure(e);}
    }
    public void place(WorldServer world,SculkTerrainBuffer terrain){
        int x=terrain.chunkX<<4,z=terrain.chunkZ<<4;
        if(!bounds.intersectsWith(x,z,x+15,z+15))return;
        try{
            for(StructureComponent component:pieces){
                if(!component.getBoundingBox().intersectsWith(x,z,x+15,z+15))continue;
                Object piece=PIECE.get(component);
                visit(world,terrain,(Template)TEMPLATE.get(piece),(BlockPos)ORIGIN.get(piece),new PlacementSettings().setRotation((Rotation)ROTATION.get(piece)));
            }
        }catch(ReflectiveOperationException e){throw failure(e);}
    }
    @SuppressWarnings("unchecked")
    private static void visit(WorldServer world,SculkTerrainBuffer buffer,Template template,BlockPos origin,PlacementSettings settings)throws ReflectiveOperationException{
        if(LAYERED.isInstance(template)){
            for(Template child:(List<Template>)LAYERS.get(template))visit(world,buffer,child,origin,settings);
            return;
        }
        Template source=template;boolean ignoreAir=false;
        List<?> processors=Collections.emptyList();
        ITemplateProcessor process=(level,pos,block)->{
            IBlockState state=block.blockState;NBTTagCompound data=block.tileentityData;
            if(state.getBlock()==Blocks.STRUCTURE_VOID||state.getBlock()==Blocks.STRUCTURE_BLOCK)return null;
            if(state.getBlock() instanceof BlockJigsaw){state=FFDJigsawPlacement.parseFinalState(data==null||!data.hasKey("final_state",8)?"minecraft:air":data.getString("final_state"));data=data!=null&&data.hasKey("dadl_final_data",10)?data.getCompoundTag("dadl_final_data"):null;}
            return new Template.BlockInfo(block.pos,state,data==null?null:data.copy());
        };
        if(PROCESSED.isInstance(template)){
            if(PROJECTED.getBoolean(template))throw new IllegalStateException("DAD cave structures must use rigid projection");
            source=(Template)SOURCE.get(template);ignoreAir=IGNORE_AIR.getBoolean(template);
            processors=(List<?>)PROCESSORS.get(template);
        }
        for(Template.BlockInfo block:(List<Template.BlockInfo>)BLOCKS.invoke(null,source)){
            BlockPos pos=origin.add(Template.transformedBlockPos(settings,block.pos));
            if(!belongs(buffer,pos))continue;
            Template.BlockInfo result=process.processBlock(world,pos,block);
            for(Object processor:processors){
                if(result==null)break;
                result=(Template.BlockInfo)APPLY_PROCESSOR.invoke(processor,world,pos,result);
            }
            if(result==null||result.blockState.getBlock()==Blocks.STRUCTURE_VOID||ignoreAir&&result.blockState.getBlock()==Blocks.AIR)continue;
            int y=SculkHeight.toSourceY(pos.getY());
            IBlockState rotated=result.blockState.withMirror(settings.getMirror()).withRotation(settings.getRotation());
            buffer.set(pos.getX()&15,y,pos.getZ()&15,rotated);
            if(result.tileentityData!=null)buffer.blockEntity(pos.getX()&15,y,pos.getZ()&15,result.tileentityData);
        }
        List<Template.EntityInfo> entities=ObfuscationReflectionHelper.getPrivateValue(Template.class,source,"field_186271_b");
        for(Template.EntityInfo info:entities){
            Vec3d local=rotate(info.pos,settings.getRotation());Vec3d pos=local.add(origin.getX(),origin.getY(),origin.getZ());
            if(!belongs(buffer,new BlockPos(pos)))continue;
            attachEntity(world,buffer,info.entityData,pos,settings.getRotation(),null,0);
        }
    }
    private static boolean belongs(SculkTerrainBuffer buffer,BlockPos pos){
        return (pos.getX()>>4)==buffer.chunkX&&(pos.getZ()>>4)==buffer.chunkZ&&SculkHeight.toSourceY(pos.getY())>-64
                &&SculkHeight.toSourceY(pos.getY())<SculkHeight.undergroundRoofSourceY();
    }
    private static void attachEntity(WorldServer world,SculkTerrainBuffer buffer,NBTTagCompound original,Vec3d pos,Rotation rotation,Entity mount,int depth){
        if(depth>16)throw new IllegalArgumentException("Structure passenger nesting exceeds 16");
        NBTTagCompound data=original.copy();data.removeTag("UUID");data.removeTag("UUIDMost");data.removeTag("UUIDLeast");
        NBTTagList passengers=data.getTagList("Passengers",10);data.removeTag("Passengers");
        NBTTagList coordinates=new NBTTagList();coordinates.appendTag(new NBTTagDouble(pos.x));coordinates.appendTag(new NBTTagDouble(pos.y));coordinates.appendTag(new NBTTagDouble(pos.z));data.setTag("Pos",coordinates);
        Entity entity=EntityList.createEntityFromNBT(data,world);
        if(entity==null)throw new IllegalArgumentException("Unknown DAD structure entity "+data.getString("id"));
        entity.setUniqueId(UUID.randomUUID());float yaw=entity.rotationYaw+entity.rotationYaw-entity.getRotatedYaw(rotation);
        entity.setLocationAndAngles(pos.x,pos.y,pos.z,yaw,entity.rotationPitch);
        if(entity instanceof EntityLiving){EntityLiving living=(EntityLiving)entity;living.renderYawOffset=yaw;living.rotationYawHead=yaw;living.enablePersistence();}
        // Source templates already carry attributes/equipment. onInitialSpawn may
        // inspect neighboring chunks and overwrite that data; do not run it here.
        buffer.entity(entity);if(mount!=null)entity.startRiding(mount,true);
        for(int i=0;i<passengers.tagCount();i++)attachEntity(world,buffer,passengers.getCompoundTagAt(i),pos,rotation,entity,depth+1);
    }
    private static Vec3d rotate(Vec3d v,Rotation r){switch(r){case CLOCKWISE_90:return new Vec3d(1-v.z,v.y,v.x);case CLOCKWISE_180:return new Vec3d(1-v.x,v.y,1-v.z);case COUNTERCLOCKWISE_90:return new Vec3d(v.z,v.y,1-v.x);default:return v;}}
    private static IllegalStateException failure(ReflectiveOperationException e){return new IllegalStateException("FFD cave structure adapter failed",e instanceof InvocationTargetException?((InvocationTargetException)e).getCause():e);}
}
