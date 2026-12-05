@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.client.team

import com.cobblemon.mod.common.pokemon.FormData
import com.cobblemon.mod.common.pokemon.Species
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.resources.language.I18n
import net.minecraft.network.chat.Component
import net.to0pa.npc_assembler.client.impl.Theme
import java.util.Locale
import java.util.function.Consumer

/**
 * Lists the forms of [species] with a portrait each. Picks "" for the standard form (no form= property) and the
 * form's showdown id (e.g. "alolan") for the others.
 */
class FormPickerScreen(
    parent: Screen,
    private val species: Species,
    onPick: Consumer<String>,
    onRebuild: Runnable
) : SearchListScreen<FormData>(parent, onPick, onRebuild,
    Component.translatable("npc_assembler_cobblemon.editor.start_battle.pick_form"), ROW_H, 300, 8) {

    override fun entries(): List<FormData> = forms(species)

    override fun searchText(entry: FormData): String =
        "${entry.name} ${entry.formOnlyShowdownId()} ${formName(species, entry).string}".lowercase(Locale.ROOT)

    override fun value(entry: FormData): String = formValue(species, entry)

    override fun drawRow(graphics: GuiGraphics, entry: FormData, x: Int, y: Int, rowWidth: Int, partialTick: Float) {
        val theme = Theme.get()
        PokemonIcons.clipped(graphics, x, y, x + 38, y + ROW_H) {
            PokemonIcons.drawForm(graphics, species, entry, x + 19, y - 4, 26f, partialTick)
        }
        graphics.drawString(font, formName(species, entry), x + 42, y + 14, theme.panelText, false)
    }

    companion object {
        private const val ROW_H = 36

        /**
         * All forms of [species], the standard one first. Cobblemon leaves Species.forms empty for species with only
         * their standard form.
         */
        fun forms(species: Species): List<FormData> =
            species.forms.ifEmpty { listOf(species.standardForm) }.distinctBy { it.formOnlyShowdownId() }

        fun formValue(species: Species, form: FormData): String =
            if (form.formOnlyShowdownId() == species.standardForm.formOnlyShowdownId()) "" else form.formOnlyShowdownId()

        /**
         * Cobblemon's Pokédex name for the form when it has one (e.g. "Alolan Form"), else the form's own name.
         */
        fun formName(species: Species, form: FormData): Component {
            val key = "cobblemon.ui.pokedex.info.form.${species.resourceIdentifier.path}-${form.formOnlyShowdownId()}"
            return if (I18n.exists(key)) Component.translatable(key) else Component.literal(PokemonIcons.prettyName(form.name))
        }
    }
}
