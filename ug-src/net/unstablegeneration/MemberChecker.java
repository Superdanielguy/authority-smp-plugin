package net.unstablegeneration;

import java.io.FileWriter;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class MemberChecker {
   public static void check() {
      try (PrintWriter out = new PrintWriter(new FileWriter("methods.txt"))) {
         for (String className : new String[]{"net.minecraft.world.dimension.PortalForcer", "net.minecraft.world.dimension.NetherPortal"}) {
            out.println(className + " Methods:");
            Class<?> clazz = Class.forName(className);

            for (Method m : clazz.getDeclaredMethods()) {
               out.print("Method: " + m.getName() + " -> " + m.getReturnType().getSimpleName() + " (");

               for (Class<?> p : m.getParameterTypes()) {
                  out.print(p.getSimpleName() + ", ");
               }

               out.println(")");
            }

            out.println("Fields:");

            for (Field f : clazz.getDeclaredFields()) {
               out.println(f.getType().getSimpleName() + " " + f.getName());
            }
         }
      } catch (Exception var16) {
         var16.printStackTrace();
      }
   }
}
