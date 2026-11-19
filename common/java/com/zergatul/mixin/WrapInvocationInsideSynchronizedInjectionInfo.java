package com.zergatul.mixin;

import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.injection.code.Injector;
import org.spongepowered.asm.mixin.injection.struct.InjectionInfo;
import org.spongepowered.asm.mixin.transformer.MixinTargetContext;

@InjectionInfo.AnnotationType(WrapInvocationInsideSynchronized.class)
@InjectionInfo.HandlerPrefix("synchronize")
@InjectionInfo.InjectorOrder(InjectionInfo.InjectorOrder.AFTER_REDIRECT)
public class WrapInvocationInsideSynchronizedInjectionInfo extends InjectionInfo {

    public WrapInvocationInsideSynchronizedInjectionInfo(MixinTargetContext mixin, MethodNode method, AnnotationNode annotation) {
        super(mixin, method, annotation);
    }

    @Override
    protected Injector parseInjector(AnnotationNode annotation) {
        return new WrapInvocationInsideSynchronizedInjector(this, annotation);
    }
}