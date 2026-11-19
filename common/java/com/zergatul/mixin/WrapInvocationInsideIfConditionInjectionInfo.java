package com.zergatul.mixin;

import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.injection.code.Injector;
import org.spongepowered.asm.mixin.injection.struct.InjectionInfo;
import org.spongepowered.asm.mixin.transformer.MixinTargetContext;

@InjectionInfo.AnnotationType(WrapInvocationInsideIfCondition.class)
@InjectionInfo.HandlerPrefix("wrap")
public class WrapInvocationInsideIfConditionInjectionInfo extends InjectionInfo {

    public WrapInvocationInsideIfConditionInjectionInfo(MixinTargetContext mixin, MethodNode method, AnnotationNode annotation) {
        super(mixin, method, annotation);
    }

    @Override
    protected Injector parseInjector(AnnotationNode annotationNode) {
        return new WrapInvocationInsideIfConditionInjector(this);
    }
}