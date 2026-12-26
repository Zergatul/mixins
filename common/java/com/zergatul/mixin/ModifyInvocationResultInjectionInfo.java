package com.zergatul.mixin;

import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.injection.code.Injector;
import org.spongepowered.asm.mixin.injection.struct.InjectionInfo;
import org.spongepowered.asm.mixin.transformer.MixinTargetContext;
import org.spongepowered.asm.util.Annotations;

@InjectionInfo.AnnotationType(ModifyInvocationResult.class)
@InjectionInfo.HandlerPrefix("modifyInvocationResult")
public class ModifyInvocationResultInjectionInfo extends InjectionInfo {

    public ModifyInvocationResultInjectionInfo(MixinTargetContext mixin, MethodNode method, AnnotationNode annotation) {
        super(mixin, method, annotation);
    }

    @Override
    protected Injector parseInjector(AnnotationNode annotationNode) {
        return new ModifyInvocationResultInjector(this);
    }

    // Overrides InjectionInfo.getOrder() in newer Mixin versions, Mixin 0.8.5 has no injector order.
    // 2000 is InjectorOrder.LATE.
    @SuppressWarnings("unused")
    public int getOrder() {
        return Annotations.getValue(this.annotation, "order", 2000);
    }
}