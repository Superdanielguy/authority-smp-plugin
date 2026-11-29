package dev.nexus.mod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.CustomValue;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The base client mod. When you join a server running the Nexus plugin it says which client modules it has
 * (any mod whose fabric.mod.json has a "nexus" block, this one included), and the server sends over whatever is
 * missing or out of date. New modules are saved straight into the mods folder; updates to ones already loaded are
 * saved as "*.jar.pending" and swapped in when the game closes. Either way: relaunch and you're on them.
 *
 * Client → server: 1 hello (count, then id / build / src each), 2 status (id, 0 fine, 1 send it, 2 already waiting, 3 saved)
 * Server → client: 10 need (id, build, size, src, file name), 11 part (id, build, index, parts, total, length, bytes)
 */
public final class NexusClient implements ClientModInitializer {
	static final int CHUNK = 200_000;

	/** a client module found in the mods folder */
	record Local(String id, int build, String src, Path jar) {}

	/** a jar being received from the server */
	static final class Incoming {
		final String id, fileName;
		final int build;
		final byte[] data;
		boolean[] parts;
		int got;
		Incoming(String id, int build, int size, String fileName) { this.id = id; this.build = build; this.data = new byte[Math.max(0, size)]; this.fileName = fileName; }
	}

	static final Map<String, Incoming> INCOMING = new HashMap<>();
	static int helloIn = -1;

	@Override
	public void onInitializeClient() {
		PayloadTypeRegistry.clientboundPlay().register(NexusPayload.TYPE, NexusPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(NexusPayload.TYPE, NexusPayload.CODEC);
		ClientPlayNetworking.registerGlobalReceiver(NexusPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> handle(p.data())));
		// say hello a second after joining, once the server knows which channels this client listens on
		ClientPlayConnectionEvents.JOIN.register((h, s, mc) -> { INCOMING.clear(); helloIn = 20; });
		ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> { INCOMING.clear(); helloIn = -1; });
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (helloIn < 0 || --helloIn > 0) return;
			helloIn = -1;
			hello();
		});
		// anything saved last time that never got swapped in (the game crashed or was killed)
		try { recoverPending(); } catch (IOException ignored) {}
	}

	// ------------------------------------------------------------------ what's installed

	static Map<String, Local> locals() {
		Map<String, Local> out = new LinkedHashMap<>();
		for (ModContainer m : FabricLoader.getInstance().getAllMods()) {
			CustomValue cv = m.getMetadata().getCustomValue("nexus");
			if (cv == null || cv.getType() != CustomValue.CvType.OBJECT) continue;
			CustomValue.CvObject o = cv.getAsObject();
			CustomValue id = o.get("module");
			if (id == null || id.getType() != CustomValue.CvType.STRING) continue;
			String src = "";
			CustomValue sf = o.get("src");
			if (sf != null && sf.getType() == CustomValue.CvType.STRING) {
				Optional<Path> p = m.findPath(sf.getAsString());
				if (p.isPresent()) try { src = Files.readString(p.get(), StandardCharsets.UTF_8).trim(); } catch (IOException ignored) {}
			}
			Path jar = null;
			List<Path> paths = m.getOrigin().getKind() == net.fabricmc.loader.api.metadata.ModOrigin.Kind.PATH ? m.getOrigin().getPaths() : List.of();
			if (!paths.isEmpty() && Files.isRegularFile(paths.get(0)) && paths.get(0).getFileName().toString().endsWith(".jar")) jar = paths.get(0);
			out.put(id.getAsString(), new Local(id.getAsString(), build(m.getMetadata().getVersion().getFriendlyString()), src, jar));
		}
		return out;
	}

	static Path modsDir() { return FabricLoader.getInstance().getGameDir().resolve("mods"); }

	// ------------------------------------------------------------------ talking to the server

	static void send(int id, Writer w) {
		try {
			ByteArrayOutputStream b = new ByteArrayOutputStream();
			DataOutputStream o = new DataOutputStream(b);
			o.writeByte(id);
			w.write(o);
			ClientPlayNetworking.send(new NexusPayload(b.toByteArray()));
		} catch (IOException | RuntimeException ignored) {}
	}

	interface Writer { void write(DataOutputStream o) throws IOException; }

	static void hello() {
		Collection<Local> mods = locals().values();
		send(1, o -> {
			o.writeInt(mods.size());
			for (Local l : mods) { o.writeUTF(l.id()); o.writeInt(l.build()); o.writeUTF(l.src()); }
		});
	}

	static void status(String id, int st) { send(2, o -> { o.writeUTF(id); o.writeByte(st); }); }

	static void handle(byte[] data) {
		try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
			int id = in.readByte();
			if (id == 10) need(in.readUTF(), in.readInt(), in.readInt(), in.readUTF(), in.readUTF());
			else if (id == 11) {
				String mod = in.readUTF();
				int b = in.readInt(), idx = in.readInt(), parts = in.readInt(), total = in.readInt(), len = in.readInt();
				byte[] chunk = in.readNBytes(len);
				part(mod, b, idx, parts, total, chunk);
			}
		} catch (IOException ignored) {}
	}

	/** packet 10: the server's module `id` wants build `want` on this client */
	static void need(String id, int want, int size, String src, String fileName) {
		Local l = locals().get(id);
		if (l != null && (l.jar() == null || l.build() >= want || (!src.isEmpty() && src.equals(l.src())))) { status(id, 0); return; }
		String name = safeName(fileName);
		if (name == null) { status(id, 0); return; }
		Path mods = modsDir();
		try {
			// already downloaded and waiting for a relaunch
			Path old = oldJar(l, mods, name);
			// downloaded straight in already (a module that's new here), the game just wasn't relaunched yet
			if (l == null && old != null && old.getFileName().toString().equals(name) && Files.size(old) == size) { status(id, 2); return; }
			Path ready = old == null ? mods.resolve(name) : mods.resolve(name + ".pending");
			if (Files.isRegularFile(ready) && Files.size(ready) == size) {
				if (old != null) swapOnExit(old, ready);
				status(id, 2);
				return;
			}
		} catch (IOException ignored) {}
		INCOMING.put(id, new Incoming(id, want, size, name));
		status(id, 1);
	}

	/** packet 11: one part of a module's jar */
	static void part(String id, int b, int idx, int parts, int total, byte[] chunk) {
		Incoming inc = INCOMING.get(id);
		if (inc == null || inc.build != b || inc.data.length != total) return;
		if (inc.parts == null) inc.parts = new boolean[parts];
		if (idx < 0 || idx >= parts || inc.parts[idx] || idx * CHUNK + chunk.length > total) return;
		System.arraycopy(chunk, 0, inc.data, idx * CHUNK, chunk.length);
		inc.parts[idx] = true;
		if (++inc.got < parts) return;
		INCOMING.remove(id);
		byte[] all = inc.data;
		if (all.length < 1000 || all[0] != 'P' || all[1] != 'K') return;
		Local l = locals().get(id);
		Path mods = modsDir();
		try {
			Files.createDirectories(mods);
			String stem = stem(inc.fileName);
			// older downloads of it that never got used go first
			deleteOthers(mods, stem, null);
			Path part = mods.resolve(inc.fileName + ".part");
			Files.write(part, all);
			Path old = oldJar(l, mods, inc.fileName);
			if (old == null) {
				// a module this client didn't have: straight into the mods folder (it loads next launch)
				Files.move(part, mods.resolve(inc.fileName), StandardCopyOption.REPLACE_EXISTING);
			} else {
				// replaces the old jar when the game closes
				Path ready = mods.resolve(inc.fileName + ".pending");
				Files.move(part, ready, StandardCopyOption.REPLACE_EXISTING);
				swapOnExit(old, ready);
			}
			status(id, 3);
			toast("Nexus", "Downloaded " + id + " build " + inc.build + ". Relaunch the game to use it.");
		} catch (IOException e) {
			System.out.println("[Nexus] couldn't save " + id + ": " + e);
		}
	}

	// ------------------------------------------------------------------ files

	/**
	 * the jar a download replaces: the module's own jar, or else an older copy of it in the mods folder that isn't
	 * marked as a module yet (same name up to the version, like AuthorityMod-1.0.315.jar)
	 */
	static Path oldJar(Local l, Path mods, String fileName) {
		if (l != null && l.jar() != null) return l.jar();
		String stem = stem(fileName);
		try (var s = Files.list(mods)) {
			for (Path p : (Iterable<Path>) s::iterator) {
				String n = p.getFileName().toString();
				if (n.startsWith(stem) && n.endsWith(".jar") && n.substring(stem.length()).matches("\\d+(\\.\\d+)*\\.jar")) return p;
			}
		} catch (IOException ignored) {}
		return null;
	}

	/** a plain jar file name, nothing that could point outside the mods folder */
	static String safeName(String n) {
		return n != null && n.matches("[A-Za-z0-9._-]{1,80}\\.jar") && !n.contains("..") ? n : null;
	}

	/** "AuthorityMod-1.0.320.jar" -> "AuthorityMod-" */
	static String stem(String fileName) {
		Matcher m = Pattern.compile("^(.*?-)\\d+(?:\\.\\d+)*\\.jar$").matcher(fileName);
		return m.find() ? m.group(1) : fileName.replace(".jar", "");
	}

	/** older downloads of the same module that never got used */
	static void deleteOthers(Path mods, String stem, Path keep) throws IOException {
		try (var s = Files.list(mods)) {
			for (Path p : (Iterable<Path>) s::iterator) {
				String n = p.getFileName().toString();
				if (n.startsWith(stem) && (n.endsWith(".jar.pending") || n.endsWith(".jar.part")) && !p.equals(keep)) Files.deleteIfExists(p);
			}
		}
	}

	/** the build number at the end of a version / file name like 1.0.83 or AuthorityMod-1.0.83.jar.pending */
	static int build(String s) {
		Matcher m = Pattern.compile("(\\d+)(?:\\.jar)?(?:\\.pending)?$").matcher(s);
		return m.find() ? Integer.parseInt(m.group(1)) : 0;
	}

	/** a pending jar left from last time gets swapped in when this game closes */
	static void recoverPending() throws IOException {
		Path mods = modsDir();
		if (!Files.isDirectory(mods)) return;
		Map<String, Local> loc = locals();
		try (var s = Files.list(mods)) {
			for (Path p : (Iterable<Path>) s::iterator) {
				String n = p.getFileName().toString();
				if (!n.endsWith(".jar.pending")) continue;
				String stem = stem(n.substring(0, n.length() - ".pending".length()));
				for (Local l : loc.values()) {
					if (l.jar() == null || !l.jar().getFileName().toString().startsWith(stem)) continue;
					if (build(n) > l.build()) swapOnExit(l.jar(), p);
					else Files.deleteIfExists(p);
				}
			}
		}
	}

	/** old jar -> the pending one that replaces it when the game closes */
	static final Map<Path, Path> SWAPS = new LinkedHashMap<>();
	static boolean hooked;

	/**
	 * When the game closes: remove each running jar and rename its pending one to a .jar. Windows keeps the running
	 * jars locked until the game has fully exited, so there a small Java process ({@link Swap}) waits for that first.
	 */
	static synchronized void swapOnExit(Path old, Path pending) {
		SWAPS.put(old, pending);
		if (hooked) return;
		hooked = true;
		Runtime.getRuntime().addShutdownHook(new Thread(() -> {
			Map<Path, Path> all;
			synchronized (NexusClient.class) { all = new LinkedHashMap<>(SWAPS); }
			java.util.List<String> args = new java.util.ArrayList<>();
			for (var e : all.entrySet()) {
				Path pend = e.getValue();
				String name = pend.getFileName().toString();
				args.add(e.getKey().toAbsolutePath().toString());
				args.add(pend.toAbsolutePath().toString());
				args.add(pend.resolveSibling(name.substring(0, name.length() - ".pending".length())).toAbsolutePath().toString());
			}
			if (args.isEmpty()) return;
			if (!System.getProperty("os.name", "").toLowerCase().contains("win")) {
				// nothing is locked here: swap straight away
				try { Swap.main(args.toArray(String[]::new)); } catch (Exception ignored) {}
				return;
			}
			try {
				// a copy of the Swap class outside the mods folder (this jar may be one of the ones being replaced)
				Path dir = Path.of(System.getProperty("java.io.tmpdir"), "nexus-swap");
				Path cls = dir.resolve("dev/nexus/mod/Swap.class");
				Files.createDirectories(cls.getParent());
				try (var in = NexusClient.class.getResourceAsStream("/dev/nexus/mod/Swap.class")) {
					if (in == null) return;
					Files.write(cls, in.readAllBytes());
				}
				String exe = ProcessHandle.current().info().command()
						.orElse(Path.of(System.getProperty("java.home"), "bin", "javaw.exe").toString());
				java.util.List<String> cmd = new java.util.ArrayList<>(java.util.List.of(exe, "-cp", dir.toString(), "dev.nexus.mod.Swap"));
				cmd.addAll(args);
				new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
			} catch (Exception ignored) {
				// the pending jars just stay put (the game ignores them) and get swapped next time
			}
		}, "Nexus update swap"));
	}

	/** a little popup in the corner of the screen */
	static void toast(String title, String text) {
		try {
			net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
			mc.execute(() -> {
				try {
					Object tm = null;
					for (Object owner : new Object[]{mc, mc.gui}) {
						for (java.lang.reflect.Method m : owner.getClass().getMethods())
							if (m.getParameterCount() == 0 && m.getReturnType().getSimpleName().equals("ToastManager")) { tm = m.invoke(owner); break; }
						if (tm != null) break;
					}
					if (tm == null) return;
					for (java.lang.reflect.Method m : net.minecraft.client.gui.components.toasts.SystemToast.class.getMethods()) {
						if (!m.getName().equals("add") || m.getParameterCount() != 4 || !m.getParameterTypes()[0].isInstance(tm)) continue;
						m.invoke(null, tm, net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
								net.minecraft.network.chat.Component.literal(title), net.minecraft.network.chat.Component.literal(text));
						break;
					}
				} catch (Throwable ignored) {}
			});
		} catch (Throwable ignored) {}
	}
}
