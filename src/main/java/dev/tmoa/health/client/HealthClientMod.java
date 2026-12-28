package dev.tmoa.health.client;

import dev.tmoa.health.HealthMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** The second entry of the mod, loaded only by a client: puts the settings behind the button in the list of mods. */
@Mod(value = HealthMod.ID, dist = Dist.CLIENT)
public final class HealthClientMod {
    public HealthClientMod(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
