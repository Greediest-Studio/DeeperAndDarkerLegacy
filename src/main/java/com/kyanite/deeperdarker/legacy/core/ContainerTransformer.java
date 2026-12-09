package com.kyanite.deeperdarker.legacy.core;

import net.minecraft.launchwrapper.IClassTransformer;
import net.minecraftforge.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Distance exemptions apply only to the exact container opened by a server-validated transmitter. */
public final class ContainerTransformer implements IClassTransformer {
    @Override public byte[] transform(String name,String transformed,byte[] bytes){
        if(bytes==null||transformed.startsWith("java.")||transformed.startsWith("com.kyanite."))return bytes;
        ClassNode node=new ClassNode(Opcodes.ASM5);new ClassReader(bytes).accept(node,0);int changed=0;
        for(MethodNode method:node.methods){
            if((method.access&(Opcodes.ACC_STATIC|Opcodes.ACC_ABSTRACT))!=0||!method.name.equals("canInteractWith")&&!method.name.equals("func_75145_c")&&!FMLDeobfuscatingRemapper.INSTANCE.mapMethodName(node.name,method.name,method.desc).equals("func_75145_c"))continue;
            if(!FMLDeobfuscatingRemapper.INSTANCE.mapMethodDesc(method.desc).equals("(Lnet/minecraft/entity/player/EntityPlayer;)Z"))continue;
            for(AbstractInsnNode instruction:method.instructions.toArray())if(instruction.getOpcode()==Opcodes.IRETURN){
                InsnList hook=new InsnList();hook.add(new VarInsnNode(Opcodes.ALOAD,0));hook.add(new VarInsnNode(Opcodes.ALOAD,1));
                hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC,"com/kyanite/deeperdarker/legacy/content/SculkTransmitter","canInteract","(ZLjava/lang/Object;"+Type.getArgumentTypes(method.desc)[0].getDescriptor()+")Z",false));method.instructions.insertBefore(instruction,hook);changed++;
            }
        }
        if(changed==0)return bytes;ClassWriter writer=new ClassWriter(ClassWriter.COMPUTE_MAXS);node.accept(writer);return writer.toByteArray();
    }
}
