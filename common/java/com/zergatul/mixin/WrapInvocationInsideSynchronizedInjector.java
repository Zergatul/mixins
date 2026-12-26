package com.zergatul.mixin;

import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.spongepowered.asm.mixin.injection.code.Injector;
import org.spongepowered.asm.mixin.injection.struct.InjectionInfo;
import org.spongepowered.asm.mixin.injection.struct.InjectionNodes;
import org.spongepowered.asm.mixin.injection.struct.Target;
import org.spongepowered.asm.mixin.injection.throwables.InvalidInjectionException;
import org.spongepowered.asm.mixin.injection.throwables.InvalidInjectionPointException;
import org.spongepowered.asm.util.Annotations;
import org.spongepowered.asm.util.Bytecode;

import static org.objectweb.asm.Opcodes.ACC_INTERFACE;
import static org.objectweb.asm.Opcodes.INVOKESTATIC;

public class WrapInvocationInsideSynchronizedInjector extends Injector {

    private final int monitorCount;

    public WrapInvocationInsideSynchronizedInjector(InjectionInfo info, AnnotationNode annotation) {
        super(info, "@WrapInvocationInsideSynchronized");
        this.monitorCount = Annotations.getValue(annotation, "monitorCount", 1);
        if (!this.isStatic || !this.methodNode.desc.equals("(I)Ljava/lang/Object;")) {
            throw new InvalidInjectionException(info,
                    this.annotationType + " requires a static provider with signature Object provider(int index).");
        }
        if (this.monitorCount < 1) {
            throw new InvalidInjectionException(info, this.annotationType + " requires monitorCount >= 1.");
        }
    }

    @Override
    protected void inject(Target target, InjectionNodes.InjectionNode node) {
        checkConstructor(target, node);
        if (!(node.getCurrentTarget() instanceof MethodInsnNode invocation)) {
            throw new InvalidInjectionPointException(this.info, this.annotationType + " must point to a method invocation.");
        }
        if (invocation.name.equals("<init>")) {
            throw new InvalidInjectionException(this.info, this.annotationType + " cannot wrap a constructor invocation.");
        }
        if (this.monitorCount > 65535 - target.method.maxLocals - 1) {
            throw new InvalidInjectionException(this.info, this.annotationType + " exceeds the method's local variable limit.");
        }

        int firstLocal = target.allocateLocals(this.monitorCount + 1);
        MethodInsnNode provider = new MethodInsnNode(INVOKESTATIC, this.classNode.name,
                this.methodNode.name, this.methodNode.desc, Bytecode.hasFlag(this.classNode, ACC_INTERFACE));
        SynchronizedInvocation.wrap(target.method, invocation, provider, this.monitorCount, firstLocal);
        target.extendStack().add(2).apply();

        // Count wrapped call sites, not the number of calls to the monitor provider.
        this.info.addCallbackInvocation(this.methodNode);
    }

    // Same as checkTargetForNode with CONSTRUCTORS_AFTER_DELEGATE. The method from Mixin 0.8.5 cannot be used,
    // because it rejects static handlers in non-static methods.
    private void checkConstructor(Target target, InjectionNodes.InjectionNode node) {
        if (!target.method.name.equals("<init>")) {
            return;
        }
        Bytecode.DelegateInitialiser delegate = Bytecode.findDelegateInit(target.method, target.classNode.superName, target.classNode.name);
        if (!delegate.isPresent || target.indexOf(node.getCurrentTarget()) <= target.indexOf(delegate.insn)) {
            throw new InvalidInjectionException(this.info,
                    this.annotationType + " cannot be used in a constructor before " + delegate + "().");
        }
    }
}