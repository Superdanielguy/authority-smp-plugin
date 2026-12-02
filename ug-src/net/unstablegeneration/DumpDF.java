package net.unstablegeneration;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.minecraft.core.registries.Registries;

public class DumpDF implements ModInitializer {
   public void onInitialize() {
      ServerLifecycleEvents.SERVER_STARTED
         .register(
            (ServerStarted)server -> {
               System.out.println("===== DUMPING DENSITY FUNCTIONS =====");
               server.registryAccess()
                  .lookupOrThrow(Registries.DENSITY_FUNCTION)
                  .registryKeySet()
                  .forEach(key -> System.out.println("DF: " + key.location().toString()));
               System.out.println("=====================================");
            }
         );
   }
}
