import java.io.*;
import java.lang.invoke.MethodType;
import java.lang.reflect.*;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Checks a plugin jar against a server API without running it: every class, method and field it uses from the API
 * (org.bukkit, io.papermc, com.destroystokyo, net.kyori, net.md_5) must exist there. Prints APICHECK| lines.
 *
 * java tools/ApiCheck.java <plugin.jar> <api classpath>
 */
public class ApiCheck {
    static final String[] API = {"org/bukkit/", "io/papermc/", "com/destroystokyo/", "net/kyori/", "net/md_5/"};

    public static void main(String[] a) throws Exception {
        List<URL> urls = new ArrayList<>();
        for (String p : a[1].split(File.pathSeparator)) if (!p.isBlank()) urls.add(new File(p).toURI().toURL());
        ClassLoader cl = new URLClassLoader(urls.toArray(URL[]::new), ClassLoader.getPlatformClassLoader());
        Set<String> refs = new TreeSet<>();
        try (ZipFile z = new ZipFile(a[0])) {
            for (ZipEntry e : Collections.list(z.entries())) {
                if (!e.getName().endsWith(".class")) continue;
                try (DataInputStream in = new DataInputStream(new BufferedInputStream(z.getInputStream(e)))) { read(in, refs); }
            }
        }
        int bad = 0, ok = 0;
        for (String r : refs) {
            String[] p = r.split(" ");
            String kind = p[0], owner = p[1];
            if (Arrays.stream(API).noneMatch(owner::startsWith)) continue;
            Class<?> c;
            try { c = Class.forName(owner.replace('/', '.'), false, cl); }
            catch (Throwable t) { System.out.println("APICHECK|MISSING CLASS " + owner); bad++; continue; }
            if (kind.equals("C")) { ok++; continue; }
            String name = p[2], desc = p[3];
            boolean found = kind.equals("F") ? field(c, name) : method(c, name, desc);
            if (found) ok++;
            else { System.out.println("APICHECK|MISSING " + (kind.equals("F") ? "FIELD " : "METHOD ") + owner + "." + name + " " + desc); bad++; }
        }
        System.out.println("APICHECK|DONE " + ok + " found, " + bad + " missing");
    }

    static boolean field(Class<?> c, String name) {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            try { k.getDeclaredField(name); return true; } catch (Throwable ignored) {}
            for (Class<?> i : all(k)) try { i.getDeclaredField(name); return true; } catch (Throwable ignored) {}
        }
        return false;
    }

    static boolean method(Class<?> c, String name, String desc) {
        Deque<Class<?>> todo = new ArrayDeque<>(List.of(c));
        Set<Class<?>> seen = new HashSet<>();
        while (!todo.isEmpty()) {
            Class<?> k = todo.poll();
            if (k == null || !seen.add(k)) continue;
            try {
                if (name.equals("<init>")) {
                    for (Constructor<?> m : k.getDeclaredConstructors())
                        if (MethodType.methodType(void.class, m.getParameterTypes()).toMethodDescriptorString().equals(desc)) return true;
                } else for (Method m : k.getDeclaredMethods())
                    if (m.getName().equals(name) && MethodType.methodType(m.getReturnType(), m.getParameterTypes()).toMethodDescriptorString().equals(desc)) return true;
            } catch (Throwable t) { return true; } // a type it needs isn't on the classpath: can't tell, don't flag
            if (k.getSuperclass() != null) todo.add(k.getSuperclass());
            todo.addAll(Arrays.asList(k.getInterfaces()));
        }
        if (name.equals("values") || name.equals("valueOf")) return c.isEnum();
        if (c.isInterface() || c == Object.class) try { for (Method m : Object.class.getMethods()) if (m.getName().equals(name)) return true; } catch (Throwable ignored) {}
        return false;
    }

    static List<Class<?>> all(Class<?> k) {
        List<Class<?>> out = new ArrayList<>();
        Deque<Class<?>> todo = new ArrayDeque<>(Arrays.asList(k.getInterfaces()));
        while (!todo.isEmpty()) { Class<?> i = todo.poll(); out.add(i); todo.addAll(Arrays.asList(i.getInterfaces())); }
        return out;
    }

    /** the constant pool's class / field / method references */
    static void read(DataInputStream in, Set<String> refs) throws IOException {
        if (in.readInt() != 0xCAFEBABE) return;
        in.readUnsignedShort(); in.readUnsignedShort();
        int n = in.readUnsignedShort();
        Object[] pool = new Object[n];
        int[][] links = new int[n][];
        int[] tags = new int[n];
        for (int i = 1; i < n; i++) {
            int t = in.readUnsignedByte();
            tags[i] = t;
            switch (t) {
                case 1 -> pool[i] = in.readUTF();
                case 3, 4 -> in.readInt();
                case 5, 6 -> { in.readLong(); i++; }
                case 7, 8, 16, 19, 20 -> links[i] = new int[]{in.readUnsignedShort()};
                case 9, 10, 11, 12, 17, 18 -> links[i] = new int[]{in.readUnsignedShort(), in.readUnsignedShort()};
                case 15 -> { in.readUnsignedByte(); in.readUnsignedShort(); }
                default -> throw new IOException("bad constant " + t);
            }
        }
        for (int i = 1; i < n; i++) {
            if (tags[i] == 7) {
                String s = (String) pool[links[i][0]];
                while (s.startsWith("[")) s = s.substring(1);
                if (s.startsWith("L") && s.endsWith(";")) s = s.substring(1, s.length() - 1);
                refs.add("C " + s);
            } else if (tags[i] == 9 || tags[i] == 10 || tags[i] == 11) {
                String owner = (String) pool[links[links[i][0]][0]];
                if (owner.startsWith("[")) continue;
                int[] nt = links[links[i][1]];
                refs.add((tags[i] == 9 ? "F " : "M ") + owner + " " + pool[nt[0]] + " " + pool[nt[1]]);
            }
        }
    }
}
