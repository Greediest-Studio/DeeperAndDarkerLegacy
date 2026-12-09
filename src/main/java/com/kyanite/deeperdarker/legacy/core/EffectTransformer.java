package com.kyanite.deeperdarker.legacy.core;

import net.minecraft.launchwrapper.IClassTransformer;
import net.minecraftforge.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

public final class EffectTransformer implements IClassTransformer {
    private static final String HOOK="com/kyanite/deeperdarker/legacy/content/Effects";
    @Override public byte[] transform(String name,String transformed,byte[] bytes){
        boolean food="net.minecraft.util.FoodStats".equals(transformed),vibrations="xy177.farmersfuturedelight.common.vibration.FFDVibrations".equals(transformed);
        if(bytes==null||!food&&!vibrations)return bytes;
        ClassNode node=new ClassNode(Opcodes.ASM5);new ClassReader(bytes).accept(node,0);int hooks=0;
        for(MethodNode method:node.methods){
            if(food&&FMLDeobfuscatingRemapper.INSTANCE.mapMethodDesc(method.desc).equals("(Lnet/minecraft/entity/player/EntityPlayer;)V")){
                boolean naturalRule=false;
                for(AbstractInsnNode insn:method.instructions.toArray()){
                    if(insn instanceof LdcInsnNode&&"naturalRegeneration".equals(((LdcInsnNode)insn).cst))naturalRule=true;
                    if(naturalRule&&insn instanceof MethodInsnNode&&((MethodInsnNode)insn).desc.equals("(Ljava/lang/String;)Z")){
                        InsnList call=new InsnList();call.add(new VarInsnNode(Opcodes.ALOAD,1));call.add(new MethodInsnNode(Opcodes.INVOKESTATIC,HOOK,"naturalRegeneration","(Z"+Type.getArgumentTypes(method.desc)[0].getDescriptor()+")Z",false));
                        method.instructions.insert(insn,call);naturalRule=false;hooks++;
                    }
                }
            }
            if(vibrations&&method.name.equals("dispatch")){
                InsnList gate=new InsnList();LabelNode proceed=new LabelNode();
                gate.add(new VarInsnNode(Opcodes.ALOAD,4));gate.add(new MethodInsnNode(Opcodes.INVOKESTATIC,HOOK,"allowsVibration","("+Type.getArgumentTypes(method.desc)[4].getDescriptor()+")Z",false));
                gate.add(new JumpInsnNode(Opcodes.IFNE,proceed));gate.add(new InsnNode(Opcodes.RETURN));gate.add(proceed);gate.add(new FrameNode(Opcodes.F_SAME,0,null,0,null));
                method.instructions.insert(gate);hooks++;
            }
        }
        if(hooks!=1)throw new IllegalStateException("DADL effect hook missing in "+transformed+": "+hooks);
        ClassWriter writer=new ClassWriter(ClassWriter.COMPUTE_MAXS);node.accept(writer);return writer.toByteArray();
    }
}
