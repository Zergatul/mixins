package com.zergatul.mixin;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;
import org.spongepowered.asm.mixin.injection.InjectionPoint;
import org.spongepowered.asm.mixin.injection.invoke.InvokeInjector;
import org.spongepowered.asm.mixin.injection.struct.InjectionInfo;
import org.spongepowered.asm.mixin.injection.struct.InjectionNodes;
import org.spongepowered.asm.mixin.injection.struct.Target;
import org.spongepowered.asm.mixin.injection.throwables.InvalidInjectionException;
import org.spongepowered.asm.util.Annotations;
import org.spongepowered.asm.util.Bytecode;
import org.spongepowered.asm.util.Locals;

import java.util.Arrays;
import java.util.List;

public class ModifyArgumentInjector extends InvokeInjector {

    /**
     * Index of the target arg or -1 to find the arg automatically
     * (only works where there is only one arg of specified type on the element)
     */
    private final int index;

    public ModifyArgumentInjector(InjectionInfo info, int index) {
        super(info, "@ModifyArgument");
        this.index = index;
    }

    @Override
    protected void sanityCheck(Target target, List<InjectionPoint> injectionPoints) {
        super.sanityCheck(target, injectionPoints);

        if (!methodArgs[0].equals(returnType)) {
            throw new InvalidInjectionException(
                    info,
                    "@ModifyArgument return type on " + this + " must match the parameter type. ARG=" + methodArgs[0] + " RETURN=" + returnType);
        }
    }

    @Override
    protected void checkTarget(Target target) {
        if (!isStatic && target.isStatic) {
            throw new InvalidInjectionException(info, "non-static callback method " + this + " targets a static method which is not supported");
        }
    }

    @Override
    protected void inject(Target target, InjectionNodes.InjectionNode node) {
        // Mixin 0.8.5 also rejects static handlers in non-static methods, but they are valid here
        if (!isStatic) {
            checkTargetForNode(target, node, InjectionPoint.RestrictTargetLevel.ALLOW_ALL);
        }
        super.inject(target, node);
    }

    @Override
    protected void injectAtInvoke(Target target, InjectionNodes.InjectionNode node) {
        MethodInsnNode methodNode = (MethodInsnNode)node.getCurrentTarget();
        Type[] args = Type.getArgumentTypes(methodNode.desc);
        Type[] originalArgs = args;
        int offset = 0;
        if (node.isReplaced()) {
            // another injector replaced the invocation with handler(receiver, original args, ...)
            MethodInsnNode original = (MethodInsnNode)node.getOriginalTarget();
            originalArgs = Type.getArgumentTypes(original.desc);
            offset = original.getOpcode() == Opcodes.INVOKESTATIC ? 0 : 1;
            if (args.length < offset + originalArgs.length
                    || !Arrays.equals(originalArgs, Arrays.copyOfRange(args, offset, offset + originalArgs.length))) {
                throw new InvalidInjectionException(info, "@ModifyArgument injector " + this + " cannot find arguments of "
                        + original.name + original.desc + " in its replacement " + methodNode.name + methodNode.desc);
            }
        }

        if (originalArgs.length == 0) {
            throw new InvalidInjectionException(info, "@ModifyArgument injector " + this + " targets a method invocation "
                    + ((MethodInsnNode)node.getOriginalTarget()).name + "()" + Type.getReturnType(methodNode.desc) + " with no arguments!");
        }

        int argIndex = offset + findArgIndex(target, originalArgs);

        InsnList insns = new InsnList();

        int[] extraArguments = new int[methodArgs.length - 1];
        LocalVariableNode[] locals = Locals.getLocalsAt(target.classNode, target.method, node.getOriginalTarget(), Locals.Settings.DEFAULT);
        for (int i = 1; i < methodArgs.length; i++) {
            AnnotationNode annotation = Annotations.getVisibleParameter(this.methodNode, LocalVariable.class, i);
            if (annotation == null) {
                throw new InvalidInjectionException(info, "@LocalVariable annotation not found");
            }

            int ordinal = Annotations.<Integer>getValue(annotation, "ordinal", -1);
            int counter = 0;
            boolean found = false;
            for (int j = 0; j < locals.length; j++) {
                if (locals[j] != null && locals[j].desc != null && locals[j].desc.equals(methodArgs[i].getDescriptor())) {
                    if (counter == ordinal) {
                        extraArguments[i - 1] = locals[j].index;
                        found = true;
                        break;
                    }
                    counter++;
                }
            }

            if (!found) {
                throw new InvalidInjectionException(
                        info,
                        "@ModifyArgument injector cannot find local variable for type " + methodArgs[i] + " and ordinal " + ordinal);
            }
        }

        Target.Extension extraStack = target.extendStack();

        // Fresh slots, because Mixin 0.8.5 always shares generateArgMap slots between injectors.
        int[] argMap = new int[args.length];
        for (int i = argIndex; i < args.length; i++) {
            argMap[i] = target.allocateLocals(args[i].getSize());
        }
        storeArgs(target, args, insns, argMap, argIndex, args.length);

        if (!this.isStatic) {
            insns.add(new VarInsnNode(Opcodes.ALOAD, 0));
            extraStack.add(1);
        }
        // push original arg
        pushArgs(args, insns, argMap, argIndex, argIndex + 1);
        // push @LocalVariable's
        for (int i = 0; i < extraArguments.length; i++) {
            insns.add(new VarInsnNode(methodArgs[i + 1].getOpcode(Opcodes.ILOAD), extraArguments[i]));
            extraStack.add(methodArgs[i + 1].getSize());
        }
        invokeHandler(insns);

        // push remaining args
        pushArgs(args, insns, argMap, argIndex + 1, args.length);

        target.insns.insertBefore(methodNode, insns);
        extraStack.apply();
    }

    private int findArgIndex(Target target, Type[] args) {
        if (index > -1) {
            if (index >= args.length || !args[index].equals(returnType)) {
                throw new InvalidInjectionException(info, "Specified index " + index + " for @ModifyArgument is invalid for args "
                        + Bytecode.getDescriptor(args) + ", expected " + returnType + " on " + this);
            }
            return index;
        }

        int argIndex = -1;

        for (int arg = 0; arg < args.length; arg++) {
            if (!args[arg].equals(returnType)) {
                continue;
            }

            if (argIndex != -1) {
                throw new InvalidInjectionException(info, "Found duplicate args with index [" + argIndex + ", " + arg + "] matching type "
                        + returnType + " for @ModifyArgument target " + target + " in " + this + ". Please specify index of desired arg.");
            }

            argIndex = arg;
        }

        if (argIndex == -1) {
            throw new InvalidInjectionException(info, "Could not find arg matching type " + returnType + " for @ModifyArgument target "
                    + target + " in " + this);
        }

        return argIndex;
    }
}