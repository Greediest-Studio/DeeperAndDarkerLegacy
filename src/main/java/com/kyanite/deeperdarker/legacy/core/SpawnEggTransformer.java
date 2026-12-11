package com.kyanite.deeperdarker.legacy.core;

import net.minecraft.launchwrapper.IClassTransformer;
import net.minecraftforge.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

public final class SpawnEggTransformer implements IClassTransformer {
    @Override public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !"net.minecraft.item.ItemStack".equals(transformedName)) return bytes;
        ClassNode node = new ClassNode(Opcodes.ASM5);
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!"<init>".equals(method.name) || !"(Lnet/minecraft/nbt/NBTTagCompound;)V".equals(
                    FMLDeobfuscatingRemapper.INSTANCE.mapMethodDesc(method.desc))) continue;
            String tag = Type.getArgumentTypes(method.desc)[0].getDescriptor();
            InsnList hook = new InsnList();
            hook.add(new VarInsnNode(Opcodes.ALOAD, 1));
            hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/kyanite/deeperdarker/legacy/content/Content",
                    "migrateItem", "(" + tag + ")" + tag, false));
            hook.add(new VarInsnNode(Opcodes.ASTORE, 1));
            method.instructions.insert(hook);
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            node.accept(writer);
            return writer.toByteArray();
        }
        throw new IllegalStateException("ItemStack NBT constructor missing");
    }
}
