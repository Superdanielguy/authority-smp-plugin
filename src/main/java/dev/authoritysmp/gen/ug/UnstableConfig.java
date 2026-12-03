package dev.authoritysmp.gen.ug;

import dev.authoritysmp.gen.UgGameplay;

/** the mod's settings, read from the plugin's config (unstable-generation.*) */
public final class UnstableConfig {
    public boolean removeVillages, removeOminousVaults;
    private static final UnstableConfig I = new UnstableConfig();

    public static UnstableConfig getInstance() {
        I.removeVillages = UgGameplay.opt("remove-villages");
        I.removeOminousVaults = UgGameplay.opt("remove-ominous-vaults");
        return I;
    }
}
