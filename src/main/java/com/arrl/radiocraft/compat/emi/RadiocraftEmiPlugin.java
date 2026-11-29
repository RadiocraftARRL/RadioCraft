package com.arrl.radiocraft.compat.emi;

import com.arrl.radiocraft.Radiocraft;
import com.arrl.radiocraft.RadiocraftServerConfig;
import com.arrl.radiocraft.client.screens.StationPanelScreen;
import com.arrl.radiocraft.common.datacomponents.HandheldAprs;
import com.arrl.radiocraft.common.init.RadiocraftDataComponent;
import com.arrl.radiocraft.common.init.RadiocraftItems;
import com.arrl.radiocraft.compat.Integrations;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiCraftingRecipe;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Set;

/**
 * EMI (2026-11-29). EMI shows RadioCraft's ordinary recipes by itself; this does what the JEI plugin does for JEI:
 * keeps EMI's lists off the scaled station panels and the screens that fill the window, hides the MARS mod (contraband),
 * and shows the special recipes EMI cannot read (the APRS module and the commercial license ones). Found by EMI through
 * {@link EmiEntrypoint}, so it is only loaded with EMI installed. Switched off in the server config (Integrations), it
 * adds nothing and EMI behaves as with any other mod.
 */
@EmiEntrypoint
public class RadiocraftEmiPlugin implements EmiPlugin {

	/** Screens that fill the window or take typed keys: no item list over them. */
	private static final Set<String> FULL_WINDOW = Set.of(
			"com.arrl.radiocraft.client.screens.computer.RadioComputerScreen",
			"com.arrl.radiocraft.client.screens.moderation.ModerationComputerScreen",
			"com.arrl.radiocraft.client.screens.BandPlanScreen",
			"com.arrl.radiocraft.client.screens.DtmfEncoderScreen",
			"com.arrl.radiocraft.client.screens.DtmfDecoderScreen");

	@Override
	public void register(EmiRegistry registry) {
		if(!Integrations.on(RadiocraftServerConfig.INTEGRATION_EMI))
			return;
		registry.addGenericExclusionArea(RadiocraftEmiPlugin::exclude);

		// The MARS mod is contraband (maintainer, 2026-11-05): the item stays in the list, its recipes do not.
		registry.removeRecipes(Radiocraft.id("mars_mod"));
		registry.removeRecipes(Radiocraft.id("mars_mod_install"));

		ItemStack withAprs = new ItemStack(RadiocraftItems.VHF_HANDHELD.get());
		withAprs.set(RadiocraftDataComponent.HANDHELD_APRS.value(), HandheldAprs.INSTALLED);
		registry.addRecipe(new EmiCraftingRecipe(List.of(EmiStack.of(RadiocraftItems.VHF_HANDHELD.get()), EmiStack.of(RadiocraftItems.APRS_MODULE.get())),
				EmiStack.of(withAprs), Radiocraft.id("/emi/aprs_module_install"), true));
		registry.addRecipe(new EmiCraftingRecipe(List.of(EmiStack.of(RadiocraftItems.COMMERCIAL_LICENSE.get()), EmiStack.of(Items.MAP)),
				EmiStack.of(RadiocraftItems.COMMERCIAL_LICENSE.get()), Radiocraft.id("/emi/license_copy"), true));
		registry.addRecipe(new EmiCraftingRecipe(List.of(EmiStack.of(RadiocraftItems.COMMERCIAL_LICENSE.get()), EmiStack.of(RadiocraftItems.COMMERCIAL_LICENSE_UPGRADE.get())),
				EmiStack.of(RadiocraftItems.COMMERCIAL_LICENSE.get()), Radiocraft.id("/emi/license_upgrade"), true));
	}

	private static void exclude(Screen screen, java.util.function.Consumer<Bounds> out) {
		if(screen instanceof StationPanelScreen<?> panel) { // Drawn scaled up: where it really is on the window.
			float scale = panel.getScale();
			out.accept(new Bounds((int)Math.floor(panel.getGuiLeft() * scale), (int)Math.floor(panel.getGuiTop() * scale),
					(int)Math.ceil(panel.getXSize() * scale), (int)Math.ceil(panel.getYSize() * scale)));
		}
		else if(FULL_WINDOW.contains(screen.getClass().getName()))
			out.accept(new Bounds(0, 0, screen.width, screen.height));
	}

}
