@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon

import com.bedrockk.molang.MoLang
import com.cobblemon.mod.common.api.molang.MoLangFunctions
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.LivingEntity
import net.to0pa.npc_assembler.api.function.FunctionResult
import net.to0pa.npc_assembler.api.function.ProgramFunction
import net.to0pa.npc_assembler.api.runtime.BlockContext
import net.to0pa.npc_assembler.api.value.ValueType

/**
 * The server code behind the blocks of this addon. A compiled program calls them by id, so the ids and the parameters
 * stay as they are once programs use them.
 */
object CobblemonFunctions {
    const val MAX_TEAM: Int = 6

    /** The level of a pokemon whose text has none, as the Pokemon block and the pokemon editor show it. */
    const val DEFAULT_LEVEL: Int = 50

    const val CONFIRM_QUESTION: String = "$<npc_assembler_cobblemon.dialog.battle.confirm>"
    const val CONFIRM_YES: String = "$<npc_assembler_cobblemon.dialog.battle.confirm_yes>"
    const val CONFIRM_NO: String = "$<npc_assembler_cobblemon.dialog.battle.confirm_no>"

    /**
     * Starts a battle against the team and waits until it is over. Arguments: the battle format, whether to skip the
     * confirmation, then the pokemon of the team (none for the slots past the team's size).
     */
    lateinit var START_BATTLE: ProgramFunction
        private set

    /**
     * True when the player said no to the confirmation of the last Start battle block that ran: the dialog ends.
     */
    lateinit var BATTLE_DECLINED: ProgramFunction
        private set

    /**
     * The output of the Start battle block to go on with: 0 the player won, 1 the player lost, 2 not enough pokemon.
     */
    lateinit var BATTLE_OUTCOME: ProgramFunction
        private set

    lateinit var RUN_MOLANG: ProgramFunction
        private set

    /**
     * A pokemon of the player's party (argument: the slot, 1 to 6), or nothing when the slot is empty.
     */
    lateinit var GRAB_POKEMON: ProgramFunction
        private set

    /**
     * A pokemon of any player's party. Arguments: the player (a UUID or a name; empty for the player in the dialog) and
     * the slot (1 to 6). Nothing when the slot is empty or no such player has played on the server.
     */
    lateinit var GRAB_POKEMON_OF: ProgramFunction
        private set

    /** The nickname of a pokemon, else its species name, or nothing when it is not a pokemon. */
    lateinit var POKEMON_NAME: ProgramFunction
        private set

    /** The level of a pokemon, or nothing when it is not a pokemon. */
    lateinit var POKEMON_LEVEL: ProgramFunction
        private set

    /**
     * Whether a pokemon is another one. Arguments: the pokemon, the one it should be, and whether every property
     * written in the second one is compared (else only the species).
     */
    lateinit var POKEMON_HAS: ProgramFunction
        private set

    /**
     * A pokemon with some of its settings replaced. Arguments: the pokemon, its species, level, nickname and shiny.
     * Texts that are empty keep what the pokemon has.
     */
    lateinit var EDIT_POKEMON: ProgramFunction
        private set

    fun register() {
        val battleParams = ProgramFunction.builder(NPCAssemblerCobblemonCommon.id("start_battle"))
            .description("Starts a Cobblemon battle between the player and the NPC and waits for it to end")
            .param(ValueType.TEXT)
            .param(ValueType.BOOLEAN)
        repeat(MAX_TEAM) { battleParams.param(PokemonValues.POKEMON) }
        START_BATTLE = battleParams.register { context, arguments ->
            val format = arguments.text(0)
            val skipConfirmation = arguments.flag(1)
            val team = (0 until MAX_TEAM).mapNotNull { i ->
                val name: String? = arguments.value(2 + i, PokemonValues.POKEMON)
                name
            }.filter { it.isNotBlank() }
            startBattle(context, format, skipConfirmation, team)
        }

        BATTLE_DECLINED = ProgramFunction.builder(NPCAssemblerCobblemonCommon.id("battle_declined"))
            .description("True when the player declined the battle")
            .register { context, _ ->
                FunctionResult.value(BattleState.of(context).outcome == BattleState.Outcome.DECLINED)
            }

        BATTLE_OUTCOME = ProgramFunction.builder(NPCAssemblerCobblemonCommon.id("battle_outcome"))
            .description("The output of the Start battle block to go on with: 0 won, 1 lost, 2 not enough pokemon")
            .register { context, _ ->
                val state = BattleState.of(context)
                val outcome = state.outcome ?: state.battle?.let {
                    if (BattleHelper.playerWon(it, context.player())) BattleState.Outcome.WIN else BattleState.Outcome.LOSE
                } ?: BattleState.Outcome.LOSE
                FunctionResult.value(outcome.output.toDouble())
            }

        RUN_MOLANG = ProgramFunction.builder(NPCAssemblerCobblemonCommon.id("run_molang"))
            .description("Runs a MoLang expression with the NPC (or the player) and the player")
            .param(ValueType.TEXT)
            .register { context, arguments ->
                runMolang(context, arguments.text(0))
                FunctionResult.none()
            }

        GRAB_POKEMON = ProgramFunction.builder(NPCAssemblerCobblemonCommon.id("grab_pokemon"))
            .description("The pokemon in a slot (1 to 6) of the player's party")
            .param(ValueType.NUMBER)
            .register { context, arguments ->
                val slot = Math.round(arguments.number(0)).toInt().coerceIn(1, MAX_TEAM)
                val text = PokemonValues.fromParty(context.player(), slot)
                if (text == null) FunctionResult.none() else FunctionResult.value(PokemonValues.POKEMON, text)
            }

        GRAB_POKEMON_OF = ProgramFunction.builder(NPCAssemblerCobblemonCommon.id("grab_pokemon_of"))
            .description("The pokemon in a slot (1 to 6) of the party of a player (UUID or name; empty: the player in the dialog)")
            .param(ValueType.TEXT)
            .param(ValueType.NUMBER)
            .register { context, arguments ->
                val party = PokemonValues.partyOf(context.server(), context.player(), arguments.text(0))
                    ?: return@register FunctionResult.none()
                val slot = Math.round(arguments.number(1)).toInt().coerceIn(1, MAX_TEAM)
                val text = PokemonValues.fromParty(party, slot)
                if (text == null) FunctionResult.none() else FunctionResult.value(PokemonValues.POKEMON, text)
            }

        POKEMON_LEVEL = ProgramFunction.builder(NPCAssemblerCobblemonCommon.id("pokemon_level"))
            .description("The level of a pokemon")
            .param(PokemonValues.POKEMON)
            .register { _, arguments ->
                val pokemon = arguments.value(0, PokemonValues.POKEMON) ?: return@register FunctionResult.none()
                val level = PokemonValues.level(pokemon, DEFAULT_LEVEL) ?: return@register FunctionResult.none()
                FunctionResult.value(level.toDouble())
            }

        POKEMON_NAME = ProgramFunction.builder(NPCAssemblerCobblemonCommon.id("pokemon_name"))
            .description("The nickname of a pokemon, else its species name")
            .param(PokemonValues.POKEMON)
            .register { _, arguments ->
                val pokemon = arguments.value(0, PokemonValues.POKEMON) ?: return@register FunctionResult.none()
                val name = PokemonValues.name(pokemon) ?: return@register FunctionResult.none()
                FunctionResult.value(name)
            }

        POKEMON_HAS = ProgramFunction.builder(NPCAssemblerCobblemonCommon.id("pokemon_has"))
            .description("True when a pokemon is the species of another one (and has its written properties, if asked)")
            .param(PokemonValues.POKEMON)
            .param(PokemonValues.POKEMON)
            .param(ValueType.BOOLEAN)
            .register { _, arguments ->
                val pokemon = arguments.value(0, PokemonValues.POKEMON)
                val wanted = arguments.value(1, PokemonValues.POKEMON)
                FunctionResult.value(pokemon != null && wanted != null && PokemonValues.has(pokemon, wanted, arguments.flag(2)))
            }

        EDIT_POKEMON = ProgramFunction.builder(NPCAssemblerCobblemonCommon.id("edit_pokemon"))
            .description("A pokemon with another species, level, nickname or shininess")
            .param(PokemonValues.POKEMON)
            .param(ValueType.TEXT)
            .param(ValueType.NUMBER)
            .param(ValueType.TEXT)
            .param(ValueType.BOOLEAN)
            .register { _, arguments ->
                val base = arguments.value(0, PokemonValues.POKEMON) ?: return@register FunctionResult.none()
                val properties = PokemonValues.parse(base) ?: return@register FunctionResult.none()
                val species = arguments.text(1).trim()
                if (species.isNotEmpty()) properties.species = species
                properties.level = Math.round(arguments.number(2)).toInt().coerceIn(1, 100)
                val nickname = arguments.text(3)
                properties.nickname = if (nickname.isEmpty()) null else Component.literal(nickname)
                properties.shiny = arguments.flag(4)
                FunctionResult.value(PokemonValues.POKEMON, properties.asString())
            }
    }

    private fun startBattle(context: BlockContext, format: String, skipConfirmation: Boolean, team: List<String>): FunctionResult {
        val state = BattleState.begin(context)
        val needed = BattleHelper.minPokemonFor(format)
        if (BattleHelper.playerBattlePokemon(context) < needed) {
            context.player().sendSystemMessage(
                Component.translatable("npc_assembler_cobblemon.battle.not_enough_pokemon", needed)
            )
            state.outcome = BattleState.Outcome.NOT_ENOUGH
            return FunctionResult.none()
        }
        if (skipConfirmation) {
            return begin(context, state, format, team)
        }
        return FunctionResult.ask(
            context.fillText(CONFIRM_QUESTION),
            listOf(context.fillText(CONFIRM_YES), context.fillText(CONFIRM_NO))
        ) { answer ->
            if (answer == 0 && !context.isFinished) {
                begin(context, state, format, team)
            } else {
                state.outcome = BattleState.Outcome.DECLINED
                FunctionResult.none()
            }
        }
    }

    /**
     * Starts the battle on the next server tick (the dialog box is hidden by then) and waits until it is over.
     */
    private fun begin(context: BlockContext, state: BattleState, format: String, team: List<String>): FunctionResult {
        context.server().execute {
            if (context.isFinished) {
                state.failed = true
                return@execute
            }
            val started = BattleHelper.startBattle(context, team, format)
            if (started != null) {
                state.battle = started
            } else {
                NPCAssemblerCobblemonCommon.LOGGER.warn(
                    "Start battle block of {} could not start a battle; losing branch",
                    context.program().info.name
                )
                state.failed = true
            }
        }
        return FunctionResult.waitUntil { state.isDone() }
    }

    private fun runMolang(context: BlockContext, expression: String) {
        val filled = context.fill(expression)
        try {
            val expressions = MoLang.parse(filled)
            val source = context.source()
            val runtime = with(MoLangFunctions) { MoLang.createRuntime().setup() }
            with(MoLangFunctions) {
                val query = runtime.environment.query
                query.addEntityFunctions(source)
                if (source is LivingEntity) {
                    query.addLivingEntityFunctions(source)
                }
                runtime.environment.setSimpleVariable("player", context.player().asMoLangValue())
            }
            val result = runtime.execute(expressions)
            NPCAssemblerCobblemonCommon.LOGGER.debug("MoLang block ran, result: {}", result)
        } catch (e: RuntimeException) {
            NPCAssemblerCobblemonCommon.LOGGER.warn(
                "MoLang expression of NPC program {} failed: {}", context.program().info.name, filled, e
            )
            context.player().sendSystemMessage(
                Component.literal("MoLang error: ${e.message}").withStyle(ChatFormatting.RED)
            )
        }
    }
}
