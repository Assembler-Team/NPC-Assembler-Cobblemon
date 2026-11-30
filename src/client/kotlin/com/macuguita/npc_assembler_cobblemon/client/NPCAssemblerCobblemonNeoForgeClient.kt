package com.macuguita.npc_assembler_cobblemon.client

//? if neoforge {
/*import com.macuguita.npc_assembler_cobblemon.NPCAssemblerCobblemonCommon
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent

@EventBusSubscriber(modid = NPCAssemblerCobblemonCommon.MOD_ID, value = [Dist.CLIENT], bus = EventBusSubscriber.Bus.MOD)
object NPCAssemblerCobblemonNeoForgeClient {
    @JvmStatic
    @SubscribeEvent
    fun onClientSetup(event: FMLClientSetupEvent) {
        CobblemonBlockEditors.register()
    }
}
*///?}