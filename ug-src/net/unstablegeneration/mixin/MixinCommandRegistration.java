package net.unstablegeneration.mixin;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Collections;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.Commands.CommandSelection;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.unstablegeneration.MistConfig;
import net.unstablegeneration.UnstableConfig;
import net.unstablegeneration.UnstableGenerationMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Commands.class})
public class MixinCommandRegistration {
   @Inject(
      method = {"<init>"},
      at = {@At("RETURN")}
   )
   private void unstableGen$registerCommands(CommandSelection environment, CommandBuildContext commandRegistryAccess, CallbackInfo ci) {
      CommandDispatcher<CommandSourceStack> dispatcher = ((Commands)this).getDispatcher();
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("amplified").requires(source -> source.hasPermission(2)))
            .executes(
               context -> {
                  ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                  if (player != null) {
                     ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                     BlockPos targetPos = new BlockPos(62000, 100, 0);
                     player.teleportTo(
                        targetWorld, targetPos.getX(), targetPos.getY(), targetPos.getZ(), Collections.emptySet(), player.getYRot(), player.getXRot(), false
                     );
                     ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to The Amplified region!"), false);
                  }

                  return 1;
               }
            )
      );
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("greatsea").requires(source -> source.hasPermission(2)))
            .executes(
               context -> {
                  ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                  if (player != null) {
                     ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                     BlockPos targetPos = new BlockPos(-250000, 230, 0);
                     player.teleportTo(
                        targetWorld, targetPos.getX(), targetPos.getY(), targetPos.getZ(), Collections.emptySet(), player.getYRot(), player.getXRot(), false
                     );
                     ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to The Great Sea!"), false);
                  }

                  return 1;
               }
            )
      );
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("underworld").requires(source -> source.hasPermission(2)))
            .executes(
               context -> {
                  ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                  if (player != null) {
                     ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.NETHER);
                     if (targetWorld != null) {
                        BlockPos targetPos = new BlockPos(0, -40, 0);
                        player.teleportTo(
                           targetWorld, targetPos.getX(), targetPos.getY(), targetPos.getZ(), Collections.emptySet(), player.getYRot(), player.getXRot(), false
                        );
                        ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to The Underworld!"), false);
                     }
                  }

                  return 1;
               }
            )
      );
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                      "farlands"
                                                   )
                                                   .requires(source -> source.hasPermission(2)))
                                                .then(Commands.literal("normal").executes(context -> {
                                                   ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                                                   if (player != null) {
                                                      ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                                                      player.teleportTo(
                                                         targetWorld,
                                                         1.2550821E7,
                                                         player.getY(),
                                                         0.0,
                                                         Collections.emptySet(),
                                                         player.getYRot(),
                                                         player.getXRot(),
                                                         false
                                                      );
                                                      ((CommandSourceStack)context.getSource())
                                                         .sendSuccess(() -> Component.literal("Teleported to the Farlands!"), false);
                                                   }

                                                   return 1;
                                                })))
                                             .then(Commands.literal("negative").executes(context -> {
                                                ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                                                if (player != null) {
                                                   ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                                                   player.teleportTo(
                                                      targetWorld,
                                                      -1.2550821E7,
                                                      player.getY(),
                                                      0.0,
                                                      Collections.emptySet(),
                                                      player.getYRot(),
                                                      player.getXRot(),
                                                      false
                                                   );
                                                   ((CommandSourceStack)context.getSource())
                                                      .sendSuccess(() -> Component.literal("Teleported to the Negative Farlands!"), false);
                                                }

                                                return 1;
                                             })))
                                          .then(Commands.literal("grids").executes(context -> {
                                             ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                                             if (player != null) {
                                                ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                                                player.teleportTo(
                                                   targetWorld,
                                                   1.28021E7,
                                                   player.getY(),
                                                   0.0,
                                                   Collections.emptySet(),
                                                   player.getYRot(),
                                                   player.getXRot(),
                                                   false
                                                );
                                                ((CommandSourceStack)context.getSource())
                                                   .sendSuccess(() -> Component.literal("Teleported to the Beyond Farlands Grids!"), false);
                                             }

                                             return 1;
                                          })))
                                       .then(Commands.literal("grasshills").executes(context -> {
                                          ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                                          if (player != null) {
                                             ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                                             player.teleportTo(
                                                targetWorld, 1.263E7, 250.0, 0.0, Collections.emptySet(), player.getYRot(), player.getXRot(), false
                                             );
                                             ((CommandSourceStack)context.getSource())
                                                .sendSuccess(() -> Component.literal("Teleported to the Grasshills!"), false);
                                          }

                                          return 1;
                                       })))
                                    .then(Commands.literal("sandhills").executes(context -> {
                                       ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                                       if (player != null) {
                                          ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                                          player.teleportTo(targetWorld, 1.264E7, 250.0, 0.0, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                                          ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to the Sandhills!"), false);
                                       }

                                       return 1;
                                    })))
                                 .then(Commands.literal("sand").executes(context -> {
                                    ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                                    if (player != null) {
                                       ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                                       player.teleportTo(targetWorld, 1.2642E7, 250.0, 0.0, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                                       ((CommandSourceStack)context.getSource())
                                          .sendSuccess(() -> Component.literal("Teleported to the Sand Farlands!"), false);
                                    }

                                    return 1;
                                 })))
                              .then(Commands.literal("grasschunks").executes(context -> {
                                 ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                                 if (player != null) {
                                    ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                                    player.teleportTo(targetWorld, 1.2645E7, 250.0, 0.0, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                                    ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to the Grasschunks!"), false);
                                 }

                                 return 1;
                              })))
                           .then(Commands.literal("spikes").executes(context -> {
                              ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                              if (player != null) {
                                 ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                                 player.teleportTo(targetWorld, 1.2575E7, player.getY(), 0.0, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                                 ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to the Spikes Farlands!"), false);
                              }

                              return 1;
                           })))
                        .then(Commands.literal("repeating").executes(context -> {
                           ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                           if (player != null) {
                              ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                              player.teleportTo(targetWorld, 1.258E7, 150.0, 0.0, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                              ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to the Repeating Farlands!"), false);
                           }

                           return 1;
                        })))
                     .then(Commands.literal("floating").executes(context -> {
                        ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                        if (player != null) {
                           ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                           player.teleportTo(targetWorld, 1.257E7, 150.0, 0.0, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                           ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to the Floating Farlands!"), false);
                        }

                        return 1;
                     })))
                  .then(Commands.literal("cherry").executes(context -> {
                     ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                     if (player != null) {
                        ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                        player.teleportTo(targetWorld, 1.26E7, 100.0, 0.0, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                        ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to the Cherry Farlands!"), false);
                     }

                     return 1;
                  })))
               .then(Commands.literal("chunks").executes(context -> {
                  ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                  if (player != null) {
                     ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                     player.teleportTo(targetWorld, 1.265E7, 200.0, 0.0, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                     ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to the Chunklands!"), false);
                  }

                  return 1;
               })))
            .then(Commands.literal("decay").executes(context -> {
               ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
               if (player != null) {
                  ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                  player.teleportTo(targetWorld, 1.28E7, 150.0, 0.0, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                  ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to the Farlands Decay!"), false);
               }

               return 1;
            }))
      );
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("greatsea").requires(source -> source.hasPermission(2)))
               .then(Commands.literal("start").executes(context -> {
                  ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                  if (player != null) {
                     ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                     player.teleportTo(targetWorld, -250000.0, 230.0, 0.0, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                     ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to the Great Sea Start!"), false);
                  }

                  return 1;
               })))
            .then(Commands.literal("end").executes(context -> {
               ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
               if (player != null) {
                  ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                  player.teleportTo(targetWorld, -1000000.0, 230.0, 0.0, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                  ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to the Great Sea End!"), false);
               }

               return 1;
            }))
      );
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("mist").requires(source -> source.hasPermission(2))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
            if (player != null) {
               ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
               player.teleportTo(targetWorld, 0.0, 100.0, -100000.0, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
               ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to The Mist!"), false);
            }

            return 1;
         })
      );
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("mistconfig").requires(source -> source.hasPermission(2)))
            .then(
               Commands.argument("chunks", IntegerArgumentType.integer(1, 32))
                  .executes(
                     context -> {
                        int chunks = IntegerArgumentType.getInteger(context, "chunks");
                        MistConfig.mistChunks = chunks;
                        ((CommandSourceStack)context.getSource())
                           .sendSuccess(
                              () -> Component.literal("§d§lMist view distance set to §f" + chunks + " chunk" + (chunks == 1 ? "" : "s") + "§d."), false
                           );
                        return 1;
                     }
                  )
            )
      );
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("smuggler").requires(source -> source.hasPermission(2))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
            if (player != null) {
               ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
               player.teleportTo(targetWorld, -600000.0, 150.0, 0.0, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
               ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to Smuggler's Past!"), false);
            }

            return 1;
         })
      );
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                "spokelands"
                                             )
                                             .requires(source -> source.hasPermission(2)))
                                          .executes(context -> {
                                             ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                                             if (player != null) {
                                                ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                                                player.teleportTo(
                                                   targetWorld, 0.0, 100.0, 1.2550825E7, Collections.emptySet(), player.getYRot(), player.getXRot(), false
                                                );
                                                ((CommandSourceStack)context.getSource())
                                                   .sendSuccess(() -> Component.literal("Teleported to the Spokelands!"), false);
                                             }

                                             return 1;
                                          }))
                                       .then(Commands.literal("normal").executes(context -> {
                                          ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                                          if (player != null) {
                                             ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                                             player.teleportTo(
                                                targetWorld, 0.0, 100.0, 1.2550825E7, Collections.emptySet(), player.getYRot(), player.getXRot(), false
                                             );
                                             ((CommandSourceStack)context.getSource())
                                                .sendSuccess(() -> Component.literal("Teleported to the South Farlands!"), false);
                                          }

                                          return 1;
                                       })))
                                    .then(Commands.literal("flowerfield").executes(context -> {
                                       ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                                       if (player != null) {
                                          ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                                          player.teleportTo(
                                             targetWorld, 0.0, 100.0, 1.2552E7, Collections.emptySet(), player.getYRot(), player.getXRot(), false
                                          );
                                          ((CommandSourceStack)context.getSource())
                                             .sendSuccess(() -> Component.literal("Teleported to the Spokelands Flowerfield!"), false);
                                       }

                                       return 1;
                                    })))
                                 .then(Commands.literal("wartsfield").executes(context -> {
                                    ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                                    if (player != null) {
                                       ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                                       player.teleportTo(targetWorld, 0.0, 100.0, 1.2556E7, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                                       ((CommandSourceStack)context.getSource())
                                          .sendSuccess(() -> Component.literal("Teleported to the Spokelands Wartsfield!"), false);
                                    }

                                    return 1;
                                 })))
                              .then(Commands.literal("waveylands").executes(context -> {
                                 ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                                 if (player != null) {
                                    ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                                    player.teleportTo(targetWorld, 0.0, 100.0, 1.2558E7, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                                    ((CommandSourceStack)context.getSource())
                                       .sendSuccess(() -> Component.literal("Teleported to the Spokelands Waveylands!"), false);
                                 }

                                 return 1;
                              })))
                           .then(Commands.literal("darkforest").executes(context -> {
                              ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                              if (player != null) {
                                 ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                                 player.teleportTo(targetWorld, 0.0, 100.0, 1.2559E7, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                                 ((CommandSourceStack)context.getSource())
                                    .sendSuccess(() -> Component.literal("Teleported to the Spokelands Darkforest!"), false);
                              }

                              return 1;
                           })))
                        .then(Commands.literal("fibers").executes(context -> {
                           ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                           if (player != null) {
                              ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                              player.teleportTo(targetWorld, 1.465, -62.0, 1.2559502E7, Collections.emptySet(), 0.0F, player.getXRot(), false);
                              ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to the Spokelands Fibers!"), false);
                           }

                           return 1;
                        })))
                     .then(Commands.literal("bridges").executes(context -> {
                        ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                        if (player != null) {
                           ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                           player.teleportTo(targetWorld, 0.0, 150.0, 1.258E7, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                           ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to the Spokelands Bridges!"), false);
                        }

                        return 1;
                     })))
                  .then(Commands.literal("rainbow").executes(context -> {
                     ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                     if (player != null) {
                        ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                        player.teleportTo(targetWorld, 0.0, 110.0, 1.259E7, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                        ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to the Spokelands Rainbow!"), false);
                     }

                     return 1;
                  })))
               .then(Commands.literal("ravenger").executes(context -> {
                  ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                  if (player != null) {
                     ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                     player.teleportTo(targetWorld, 0.0, 110.0, 1.26E7, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                     ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to the Spokelands Ravenger!"), false);
                  }

                  return 1;
               })))
            .then(Commands.literal("warpforest").executes(context -> {
               ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
               if (player != null) {
                  ServerLevel targetWorld = ((CommandSourceStack)context.getSource()).getServer().getLevel(Level.OVERWORLD);
                  player.teleportTo(targetWorld, 0.0, 110.0, 1.262E7, Collections.emptySet(), player.getYRot(), player.getXRot(), false);
                  ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Teleported to the Spokelands Warpforest!"), false);
               }

               return 1;
            }))
      );
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("unstable").requires(source -> source.hasPermission(2)))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                          "utility"
                                       )
                                       .then(Commands.literal("enderchest_wipe").then(Commands.argument("value", BoolArgumentType.bool()).executes(context -> {
                                          boolean val = BoolArgumentType.getBool(context, "value");
                                          UnstableConfig.getInstance().enderchestWipe = val;
                                          UnstableConfig.save();
                                          ((CommandSourceStack)context.getSource())
                                             .sendSuccess(() -> Component.literal("Enderchest Wipe set to " + val), false);
                                          return 1;
                                       }))))
                                    .then(Commands.literal("remove_villages").then(Commands.argument("value", BoolArgumentType.bool()).executes(context -> {
                                       boolean val = BoolArgumentType.getBool(context, "value");
                                       UnstableConfig.getInstance().removeVillages = val;
                                       UnstableConfig.save();
                                       ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Remove Villages set to " + val), false);
                                       return 1;
                                    }))))
                                 .then(Commands.literal("remove_ominousvaults").then(Commands.argument("value", BoolArgumentType.bool()).executes(context -> {
                                    boolean val = BoolArgumentType.getBool(context, "value");
                                    UnstableConfig.getInstance().removeOminousVaults = val;
                                    UnstableConfig.save();
                                    ((CommandSourceStack)context.getSource())
                                       .sendSuccess(() -> Component.literal("Remove Ominous Vaults set to " + val), false);
                                    return 1;
                                 }))))
                              .then(Commands.literal("mobs_spawn_farlands").then(Commands.argument("value", BoolArgumentType.bool()).executes(context -> {
                                 boolean val = BoolArgumentType.getBool(context, "value");
                                 UnstableConfig.getInstance().mobsSpawnFarlands = val;
                                 UnstableConfig.save();
                                 ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Mobs Spawn in Farlands set to " + val), false);
                                 return 1;
                              }))))
                           .then(Commands.literal("ancient_debris").then(Commands.argument("value", BoolArgumentType.bool()).executes(context -> {
                              boolean val = BoolArgumentType.getBool(context, "value");
                              UnstableConfig.getInstance().ancientDebris = val;
                              UnstableConfig.save();
                              ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Ancient Debris Spawn set to " + val), false);
                              return 1;
                           }))))
                        .then(Commands.literal("firework_farlands").then(Commands.argument("value", BoolArgumentType.bool()).executes(context -> {
                           boolean val = BoolArgumentType.getBool(context, "value");
                           UnstableConfig.getInstance().fireworkFarlands = val;
                           UnstableConfig.save();
                           ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Fireworks in Farlands set to " + val), false);
                           return 1;
                        }))))
                     .then(Commands.literal("netherportal_farlands").then(Commands.argument("value", BoolArgumentType.bool()).executes(context -> {
                        boolean val = BoolArgumentType.getBool(context, "value");
                        UnstableConfig.getInstance().netherportalFarlands = val;
                        UnstableConfig.save();
                        ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Netherportals in Chunklands set to " + val), false);
                        return 1;
                     })))
               ))
            .then(
               Commands.literal("fun")
                  .then(
                     Commands.literal("totem_stasis")
                        .executes(
                           context -> {
                              ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
                              if (player != null) {
                                 boolean holdingTotem = player.getMainHandItem().is(Items.TOTEM_OF_UNDYING)
                                    || player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
                                 if (!holdingTotem) {
                                    ((CommandSourceStack)context.getSource()).sendFailure(Component.literal("§cNo totem found"));
                                    return 0;
                                 }

                                 UnstableGenerationMod.StasisLocation loc = new UnstableGenerationMod.StasisLocation(
                                    player.level().dimension(), player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot()
                                 );
                                 UnstableGenerationMod.TOTEM_STASIS_MAP.put(player.getUUID(), loc);
                              }

                              return 1;
                           }
                        )
                  )
            )
      );
   }
}
