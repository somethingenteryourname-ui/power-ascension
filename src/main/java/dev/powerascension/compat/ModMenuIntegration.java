package dev.powerascension.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.powerascension.client.ConfigScreen;

/** Opens the Power Ascension settings from Mod Menu (only loaded if Mod Menu is installed). */
public class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ConfigScreen::new;
    }
}
