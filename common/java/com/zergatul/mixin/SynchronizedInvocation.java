package com.zergatul.mixin;

import org.objectweb.asm.tree.*;

import java.util.ArrayList;
import java.util.List;

import static org.objectweb.asm.Opcodes.*;

final class SynchronizedInvocation {

    private SynchronizedInvocation() {}

    static void wrap(MethodNode method, MethodInsnNode invocation, MethodInsnNode provider, int monitorCount, int firstLocal) {
        InsnList before = new InsnList();
        LabelNode[] starts = new LabelNode[monitorCount];
        for (int index = 0; index < monitorCount; index++) {
            before.add(new LdcInsnNode(index));
            before.add(new MethodInsnNode(provider.getOpcode(), provider.owner, provider.name, provider.desc, provider.itf));
            before.add(new InsnNode(DUP));
            before.add(new VarInsnNode(ASTORE, firstLocal + index));
            before.add(new InsnNode(MONITORENTER));
            before.add(starts[index] = new LabelNode());
        }

        InsnList after = new InsnList();
        List<TryCatchBlockNode> handlers = new ArrayList<>();
        int exceptionLocal = firstLocal + monitorCount;
        for (int index = monitorCount - 1; index >= 0; index--) {
            LabelNode end = new LabelNode();
            LabelNode handler = new LabelNode();
            LabelNode handlerReleaseEnd = new LabelNode();
            LabelNode continuation = new LabelNode();

            after.add(new VarInsnNode(ALOAD, firstLocal + index));
            after.add(new InsnNode(MONITOREXIT));
            after.add(end);
            after.add(new JumpInsnNode(GOTO, continuation));
            after.add(handler);
            after.add(new VarInsnNode(ASTORE, exceptionLocal));
            after.add(new VarInsnNode(ALOAD, firstLocal + index));
            after.add(new InsnNode(MONITOREXIT));
            after.add(handlerReleaseEnd);
            after.add(new VarInsnNode(ALOAD, exceptionLocal));
            after.add(new InsnNode(ATHROW));
            after.add(continuation);

            // As with javac's synchronized blocks, protect the handler's release
            // as well. The rethrow is outside this monitor's protected regions,
            // but inside the next outer monitor's region.
            handlers.add(new TryCatchBlockNode(starts[index], end, handler, null));
            handlers.add(new TryCatchBlockNode(handler, handlerReleaseEnd, handler, null));
        }

        // Leave the invocation and its injection-node identity intact. Inserting
        // before the next original label also keeps cleanup rethrows inside the
        // invocation's existing surrounding try/catch regions.
        method.instructions.insertBefore(invocation, before);
        method.instructions.insert(invocation, after);
        // Release monitors before any existing handler receives the exception.
        method.tryCatchBlocks.addAll(0, handlers);
    }
}