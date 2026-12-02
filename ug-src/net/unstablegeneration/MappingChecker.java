package net.unstablegeneration;

import java.lang.reflect.Method;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction.FunctionContext;

public class MappingChecker {
   public static void check() {
      System.out.println("Checking DensityFunction methods:");

      for (Method m : DensityFunction.class.getMethods()) {
         System.out.println("Method: " + m.getName() + " Return: " + m.getReturnType().getSimpleName());
      }

      System.out.println("\nChecking NoisePos methods:");

      for (Method m : FunctionContext.class.getMethods()) {
         System.out.println("Method: " + m.getName() + " Return: " + m.getReturnType().getSimpleName());
      }
   }
}
