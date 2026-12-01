package com.macuguita.npc_assembler_cobblemon

//? if fabric {
import dev.kikugie.fletching_table.fabric.Entrypoint
import net.fabricmc.api.ModInitializer

@Entrypoint
object NPCAssemblerCobblemonFabric : ModInitializer {
    override fun onInitialize() {
        NPCAssemblerCobblemonCommon.init()
    }
}
//?}