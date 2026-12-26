package com.zergatul.mixin;

import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.injection.code.Injector;
import org.spongepowered.asm.mixin.injection.struct.InjectionInfo;
import org.spongepowered.asm.mixin.transformer.MixinTargetContext;
import org.spongepowered.asm.util.Annotations;

@InjectionInfo.AnnotationType(WrapInvocationInsideSynchronized.class)
@InjectionInfo.HandlerPrefix("synchronize")
public class WrapInvocationInsideSynchronizedInjectionInfo extends InjectionInfo {

    public WrapInvocationInsideSynchronizedInjectionInfo(MixinTargetContext mixin, MethodNode method, AnnotationNode annotation) {
        super(mixin, method, annotation);
    }

    @Override
    protected Injector parseInjector(AnnotationNode annotation) {
        return new WrapInvocationInsideSynchronizedInjector(this, annotation);
    }

    // Overrides InjectionInfo.getOrder() in newer Mixin versions, Mixin 0.8.5 has no injector order.
    // 20000 is InjectorOrder.AFTER_REDIRECT.
    @SuppressWarnings("unused")
    public int getOrder() {
        return Annotations.getValue(this.annotation, "order", 20000);
    }
}