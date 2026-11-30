package com.macuguita.npc_assembler_cobblemon.mixin;

import net.to0pa.npc_assembler.impl.server.DialogManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(DialogManager.class)
public interface DialogManagerAccessor {
    @Accessor("SESSIONS")
    static Map<?, ?> npcAssCob$sessions() {
        throw new UnsupportedOperationException("mixin accessor");
    }
}