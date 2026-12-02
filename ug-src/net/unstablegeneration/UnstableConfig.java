package net.unstablegeneration;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;

public class UnstableConfig {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final File CONFIG_FILE = new File(FabricLoader.getInstance().getConfigDir().toFile(), "unstable-generation.json");
   public boolean enderchestWipe = true;
   public boolean mobsSpawnFarlands = false;
   public boolean ancientDebris = false;
   public boolean fireworkFarlands = false;
   public boolean netherportalFarlands = false;
   public boolean removeVillages = false;
   public boolean removeOminousVaults = false;
   public Set<String> seenPlayers = new HashSet<>();
   private static UnstableConfig instance;

   public static UnstableConfig getInstance() {
      if (instance == null) {
         load();
      }

      return instance;
   }

   public static void load() {
      if (CONFIG_FILE.exists()) {
         try (FileReader reader = new FileReader(CONFIG_FILE)) {
            instance = (UnstableConfig)GSON.fromJson(reader, UnstableConfig.class);
         } catch (Exception var5) {
            var5.printStackTrace();
            instance = new UnstableConfig();
         }
      } else {
         instance = new UnstableConfig();
         save();
      }
   }

   public static void save() {
      try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
         GSON.toJson(getInstance(), writer);
      } catch (IOException var5) {
         var5.printStackTrace();
      }
   }
}
