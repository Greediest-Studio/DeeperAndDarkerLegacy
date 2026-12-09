package com.kyanite.deeperdarker.legacy;

import com.kyanite.deeperdarker.legacy.content.*;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.*;
import net.minecraft.network.play.server.SPacketEntityVelocity;
import net.minecraft.util.*;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.*;
import net.minecraftforge.fml.relauncher.Side;

public final class PlayerActions {
    public static final SimpleNetworkWrapper CHANNEL=NetworkRegistry.INSTANCE.newSimpleChannel("dadl_actions");
    public static void init(){CHANNEL.registerMessage(Handler.class,Action.class,0,Side.SERVER);}
    public static final class Action implements IMessage {
        private int kind;public Action(){}public Action(int kind){this.kind=kind;}
        @Override public void fromBytes(ByteBuf buf){kind=buf.readUnsignedByte();}
        @Override public void toBytes(ByteBuf buf){buf.writeByte(kind);}
    }
    public static final class Handler implements IMessageHandler<Action,IMessage>{
        @Override public IMessage onMessage(Action message,MessageContext context){
            EntityPlayerMP player=context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(()->{if(!player.isEntityAlive()||player.isSpectator())return;if(message.kind==0)boost(player);else if(message.kind==1)for(int i=0;i<player.inventory.getSizeInventory();i++){ItemStack stack=player.inventory.getStackInSlot(i);if(SculkTransmitter.linked(stack)){SculkTransmitter.open(player,stack,EnumHand.MAIN_HAND);break;}}});return null;
        }
    }
    public static boolean boost(EntityPlayerMP player){
        ItemStack chest=player.getItemStackFromSlot(EntityEquipmentSlot.CHEST);
        if(LegacyConfig.elytraCooldown<0||!(chest.getItem() instanceof SoulElytra)||!ItemElytra.isUsable(chest)||!player.isElytraFlying()||player.getCooldownTracker().hasCooldown(chest.getItem()))return false;
        Vec3d look=player.getLookVec();double power=LegacyConfig.elytraBoost;player.addVelocity(look.x*power,look.y*power,look.z*power);
        player.connection.sendPacket(new SPacketEntityVelocity(player));player.getCooldownTracker().setCooldown(chest.getItem(),LegacyConfig.elytraCooldown);
        for(int i=0;i<5;i++)player.getServerWorld().spawnParticle(EnumParticleTypes.SPELL_MOB,player.posX-look.x*i,player.posY-look.y*i,player.posZ-look.z*i,2,0,0,0,.03);return true;
    }
}
