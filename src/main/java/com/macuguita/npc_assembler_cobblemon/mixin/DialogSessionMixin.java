package com.macuguita.npc_assembler_cobblemon.mixin;

import com.macuguita.npc_assembler_cobblemon.CobblemonSessionAccess;
import com.macuguita.npc_assembler_cobblemon.program.StartBattleProgram;
import net.minecraft.server.level.ServerPlayer;
import net.to0pa.npc_assembler.api.BlockResult;
import net.to0pa.npc_assembler.api.Program;
import net.to0pa.npc_assembler.impl.network.PacketDistributor;
import net.to0pa.npc_assembler.impl.network.clientbound.ClientboundCloseDialog;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.to0pa.npc_assembler.impl.server.DialogSession")
public abstract class DialogSessionMixin implements CobblemonSessionAccess {
    @Shadow
    @Final
    private ServerPlayer player;

    @Shadow
    private Program asking;

    @Shadow
    private BlockResult askingResult;

    @Shadow
    private int sequence;

    @Override
    public int npcAssCob$sequence() {
        return this.sequence;
    }

    @Override
    public boolean npcAssCob$hasPendingAsk() {
        return this.asking != null;
    }

    @Inject(method = "handle(Lnet/to0pa/npc_assembler/api/Program;Lnet/to0pa/npc_assembler/api/BlockResult;)Z",
            at = @At("HEAD"), cancellable = true)
    private void npcAssCob$hideBattleAsk(Program block, BlockResult result, CallbackInfoReturnable<Boolean> cir) {
        // only the battle-outcome ask (one empty answer) is hidden; the pre-battle confirmation
        // ask has two answers and must show normally
        if (result != null && result.isAsk() && block instanceof StartBattleProgram
                && result.answers().size() == 1 && result.answers().get(0).isEmpty()) {
            this.asking = block;
            this.askingResult = result;
            this.sequence++;
            PacketDistributor.sendToPlayer(this.player, new ClientboundCloseDialog(true, false));
            cir.setReturnValue(true);
        }
    }
}