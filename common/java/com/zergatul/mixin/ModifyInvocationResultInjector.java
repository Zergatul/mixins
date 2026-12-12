package com.zergatul.mixin;

import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.spongepowered.asm.mixin.injection.code.Injector;
import org.spongepowered.asm.mixin.injection.struct.InjectionInfo;
import org.spongepowered.asm.mixin.injection.struct.InjectionNodes;
import org.spongepowered.asm.mixin.injection.struct.Target;
import org.spongepowered.asm.mixin.injection.throwables.InvalidInjectionException;
import org.spongepowered.asm.util.Annotations;

import static org.objectweb.asm.Opcodes.*;

public class ModifyInvocationResultInjector extends Injector {

    public ModifyInvocationResultInjector(InjectionInfo info) {
        super(info, "@ModifyInvocationResult");
        if (!isStatic || returnType.equals(Type.VOID_TYPE) || methodArgs.length == 0 || !methodArgs[0].equals(returnType)) {
            throw invalid("requires a static handler whose first parameter and return type match the non-void invocation result.");
        }
        if (Annotations.getVisibleParameter(methodNode, InvokeArgument.class, 0) != null ||
                Annotations.getVisibleParameter(methodNode, InvokeReceiver.class, 0) != null) {
            throw invalid("reserves the first parameter for the invocation result.");
        }
    }

    @Override
    protected void inject(Target target, InjectionNodes.InjectionNode node) {
        if (node.isReplaced()) {
            throw invalid("cannot capture an invocation replaced by another injector.");
        }
        if (!(node.getCurrentTarget() instanceof MethodInsnNode invocation) ||
                (invocation.getOpcode() != INVOKEVIRTUAL &&
                 invocation.getOpcode() != INVOKEINTERFACE &&
                 invocation.getOpcode() != INVOKESTATIC)) {
            throw invalid("must target an INVOKEVIRTUAL, INVOKEINTERFACE or INVOKESTATIC instruction.");
        }
        Type result = Type.getReturnType(invocation.desc);
        if (!result.equals(returnType)) {
            throw invalid("expected result " + returnType + " but " +
                    invocation.owner + "." + invocation.name + invocation.desc + " returns " + result + ".");
        }

        InsnList after = new InsnList();
        if (methodArgs.length > 1) {
            captureOperands(target, invocation, after);
        }
        // The invocation result is already on the stack as the first handler argument.
        invokeHandler(after);
        target.insns.insert(invocation, after);
    }

    private void captureOperands(Target target, MethodInsnNode invocation, InsnList after) {
        Type[] operands = Type.getArgumentTypes(invocation.desc);
        boolean hasReceiver = invocation.getOpcode() != INVOKESTATIC;
        if (hasReceiver) {
            Type[] arguments = operands;
            operands = new Type[arguments.length + 1];
            operands[0] = Type.getObjectType(invocation.owner);
            System.arraycopy(arguments, 0, operands, 1, arguments.length);
        }

        int[] captures = new int[methodArgs.length - 1];
        int first = operands.length;
        for (int i = 0; i < captures.length; i++) {
            captures[i] = findOperand(i + 1, operands, hasReceiver);
            first = Math.min(first, captures[i]);
        }

        // Spill only the suffix starting at the earliest capture. Fresh slots must
        // survive across the call even if another injector also stores arguments.
        int[] locals = target.generateArgMap(operands, first, true);
        InsnList before = new InsnList();
        for (int i = operands.length - 1; i >= first; i--) {
            before.add(new VarInsnNode(operands[i].getOpcode(ISTORE), locals[i]));
        }
        pushArgs(operands, before, locals, first, operands.length);
        target.insns.insertBefore(invocation, before);

        Target.Extension extraStack = target.extendStack();
        for (int index : captures) {
            after.add(new VarInsnNode(operands[index].getOpcode(ILOAD), locals[index]));
            extraStack.add(operands[index].getSize());
        }
        extraStack.apply();
    }

    private int findOperand(int parameter, Type[] operands, boolean hasReceiver) {
        Type type = methodArgs[parameter];
        AnnotationNode argument = Annotations.getVisibleParameter(methodNode, InvokeArgument.class, parameter);
        AnnotationNode receiver = Annotations.getVisibleParameter(methodNode, InvokeReceiver.class, parameter);
        if ((argument == null) == (receiver == null)) {
            throw invalid("requires exactly one of @InvokeArgument or @InvokeReceiver on parameter " + parameter + ".");
        }
        if (receiver != null) {
            if (!hasReceiver) {
                throw invalid("cannot capture the receiver of a static invocation.");
            }
            if (!type.equals(operands[0])) {
                throw invalid("requires @InvokeReceiver type " + operands[0] + ", found " + type + ".");
            }
            return 0;
        }

        int ordinal = Annotations.getValue(argument, "ordinal", -1);
        if (ordinal < -1) {
            throw invalid("invalid @InvokeArgument ordinal " + ordinal + ".");
        }
        int match = -1;
        int count = 0;
        for (int i = hasReceiver ? 1 : 0; i < operands.length; i++) {
            if (!operands[i].equals(type)) {
                continue;
            }
            if (ordinal == -1) {
                if (match != -1) {
                    throw invalid("found multiple arguments of type " + type + ". Specify @InvokeArgument(ordinal = ...).");
                }
                match = i;
            } else if (count++ == ordinal) {
                return i;
            }
        }
        if (match == -1) {
            throw invalid("cannot find an argument of type " + type + (ordinal == -1 ? "." : " with ordinal " + ordinal + "."));
        }
        return match;
    }

    private InvalidInjectionException invalid(String message) {
        return new InvalidInjectionException(info, annotationType + " on " + methodNode.name + methodNode.desc + " " + message);
    }
}