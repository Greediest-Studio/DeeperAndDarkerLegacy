package sculk.core.world;

import java.util.function.BiConsumer;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

/** Package access exercises the real Core teleporter, not a replacement fixture. */
public final class CavePortalChecks {
    public static void run(WorldServer world,BiConsumer<Boolean,String> check){
        if(!sculk.core.api.SculkWorldgenRegistry.undergroundOnly())return;
        int roof=SculkHeight.undergroundRoofY();EntityPig entity=new EntityPig(world);entity.setPosition(80,roof+20,80);
        BlockPos invalid=new BlockPos(80,roof+8,80);world.setBlockState(invalid,sculk.core.SculkCore.PORTAL.getDefaultState(),2);PortalLocations.get(world).add(invalid);
        SculkTeleporter portal=new SculkTeleporter(world,entity);
        check.accept(!portal.placeInExistingPortal(entity,0),"cave-only teleport ignores old above-roof portals");
        portal.placeInPortal(entity,0);
        check.accept(entity.posY+entity.height<roof,"portal exit stays below bedrock");
        check.accept(world.getBlockState(new BlockPos(entity.posX,roof,entity.posZ)).getBlock()==Blocks.BEDROCK,"portal frame does not cut bedrock roof");
        check.accept(world.getBlockState(new BlockPos(entity)).getBlock()==sculk.core.SculkCore.PORTAL,"teleport lands in shared portal");
        world.setBlockToAir(invalid);
    }
}
