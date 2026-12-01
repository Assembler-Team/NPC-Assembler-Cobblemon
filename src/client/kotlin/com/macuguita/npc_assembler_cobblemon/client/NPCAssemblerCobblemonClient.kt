package com.macuguita.npc_assembler_cobblemon.client

//? if fabric {
import dev.kikugie.fletching_table.fabric.Entrypoint
import net.fabricmc.api.ClientModInitializer

@Entrypoint
object NPCAssemblerCobblemonClient : ClientModInitializer {
    override fun onInitializeClient() {
        CobblemonBlockEditors.register()
    }
}
//?}