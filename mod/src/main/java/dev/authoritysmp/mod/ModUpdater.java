package dev.authoritysmp.mod;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Keeps the mod up to date for whoever has a GitHub token in config/authoritysmp-updater.properties (the repo is
 * private, so without one this does nothing). At launch it checks the repo's latest "build-N" release; a newer
 * AuthorityMod jar is downloaded next to this one as "*.jar.pending" (the game ignores that name), and when the game
 * closes the old jar is swapped for it. So: a new build comes out, you relaunch, and you're on it.
 */
final class ModUpdater {
	private ModUpdater() {}

	static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15))
			.followRedirects(HttpClient.Redirect.NEVER).build();

	static void start() {
		Thread t = new Thread(ModUpdater::run, "AuthoritySMP updater");
		t.setDaemon(true);
		t.start();
	}

	static void log(String s) { System.out.println("[AuthoritySMP updater] " + s); }

	static void run() {
		try {
			Optional<ModContainer> me = FabricLoader.getInstance().getModContainer(AuthorityMod.ID);
			if (me.isEmpty()) return;
			List<Path> paths = me.get().getOrigin().getPaths();
			if (paths.isEmpty()) return;
			Path jar = paths.get(0);
			// only a real jar in a mods folder (not when running from the dev environment)
			if (!Files.isRegularFile(jar) || !jar.getFileName().toString().endsWith(".jar")) return;
			Path mods = jar.getParent();
			int mine = build(me.get().getMetadata().getVersion().getFriendlyString());

			// a build downloaded last time that didn't get swapped in yet (the game crashed or was killed)
			Path pending = newestPending(mods);
			if (pending != null && build(pending.getFileName().toString()) > mine) {
				swapOnExit(jar, pending);
				return;
			}

			Path cfgFile = FabricLoader.getInstance().getConfigDir().resolve("authoritysmp-updater.properties");
			java.util.Properties cfg = new java.util.Properties();
			if (Files.exists(cfgFile)) try (var in = Files.newBufferedReader(cfgFile, StandardCharsets.UTF_8)) { cfg.load(in); }
			else {
				Files.writeString(cfgFile, """
						# Authority SMP mod auto-update. Paste a GitHub token that can read the repo after token=
						# (github.com > Settings > Developer settings > Fine-grained tokens > only this repository >
						#  Repository permissions: Contents = Read-only). Leave it empty to turn updating off.
						repo=Superdanielguy/authority-smp-plugin
						token=
						""", StandardCharsets.UTF_8);
				return;
			}
			String token = cfg.getProperty("token", "").trim(), repo = cfg.getProperty("repo", "Superdanielguy/authority-smp-plugin").trim();
			if (token.isEmpty()) return;

			HttpResponse<String> res = HTTP.send(api("https://api.github.com/repos/" + repo + "/releases/latest", token)
					.header("Accept", "application/vnd.github+json").build(), HttpResponse.BodyHandlers.ofString());
			if (res.statusCode() != 200) { log("GitHub said " + res.statusCode() + " (check the token)"); return; }
			String body = res.body();
			Matcher tag = Pattern.compile("\"tag_name\"\\s*:\\s*\"build-(\\d+)\"").matcher(body);
			if (!tag.find()) return;
			int latest = Integer.parseInt(tag.group(1));
			if (latest <= mine) { log("up to date (build " + mine + ")"); return; }
			Matcher asset = Pattern.compile("\"url\"\\s*:\\s*\"(https://api\\.github\\.com/repos/[^\"]+/releases/assets/\\d+)\"[^{}]*?\"name\"\\s*:\\s*\"(AuthorityMod-[^\"]+\\.jar)\"").matcher(body);
			if (!asset.find()) { log("build " + latest + " has no mod jar"); return; }
			Path part = mods.resolve(asset.group(2) + ".part"), ready = mods.resolve(asset.group(2) + ".pending");
			if (!download(asset.group(1), token, part)) { Files.deleteIfExists(part); log("download failed"); return; }
			Files.move(part, ready, StandardCopyOption.REPLACE_EXISTING);
			log("build " + latest + " downloaded; it will be used the next time the game starts");
			swapOnExit(jar, ready);
		} catch (Exception e) {
			log("couldn't check for updates: " + e);
		}
	}

	/** the build number at the end of a version / file name like 1.0.83 or AuthorityMod-1.0.83.jar.pending */
	static int build(String s) {
		Matcher m = Pattern.compile("(\\d+)(?:\\.jar)?(?:\\.pending)?$").matcher(s);
		return m.find() ? Integer.parseInt(m.group(1)) : 0;
	}

	static Path newestPending(Path mods) throws IOException {
		Path best = null;
		try (var s = Files.list(mods)) {
			for (Path p : (Iterable<Path>) s::iterator) {
				String n = p.getFileName().toString();
				if (n.startsWith("AuthorityMod-") && n.endsWith(".jar.pending") && (best == null || build(n) > build(best.getFileName().toString()))) best = p;
			}
		}
		return best;
	}

	static HttpRequest.Builder api(String url, String token) {
		return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30))
				.header("Authorization", "Bearer " + token)
				.header("X-GitHub-Api-Version", "2022-11-28")
				.header("User-Agent", "AuthoritySMP-mod-updater");
	}

	static boolean download(String assetUrl, String token, Path to) throws Exception {
		HttpResponse<Path> res = HTTP.send(api(assetUrl, token).header("Accept", "application/octet-stream").build(), HttpResponse.BodyHandlers.ofFile(to));
		if (res.statusCode() / 100 == 3) {
			String loc = res.headers().firstValue("location").orElse(null);
			if (loc == null) return false;
			res = HTTP.send(HttpRequest.newBuilder(URI.create(loc)).timeout(Duration.ofMinutes(2)).header("User-Agent", "AuthoritySMP-mod-updater").build(),
					HttpResponse.BodyHandlers.ofFile(to));
		}
		if (res.statusCode() != 200 || Files.size(to) < 1000) return false;
		try (var in = Files.newInputStream(to)) {
			byte[] sig = in.readNBytes(2);
			return sig.length == 2 && sig[0] == 'P' && sig[1] == 'K';
		}
	}

	static boolean hooked;

	/**
	 * When the game closes: remove the running jar and rename the pending one to a .jar. Windows keeps the running
	 * jar locked until the game has fully exited, so there a small hidden PowerShell waits for that first.
	 */
	static synchronized void swapOnExit(Path old, Path pending) {
		if (hooked) return;
		hooked = true;
		String name = pending.getFileName().toString();
		Path fresh = pending.resolveSibling(name.substring(0, name.length() - ".pending".length()));
		Runtime.getRuntime().addShutdownHook(new Thread(() -> {
			try {
				if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
					String ps = "$o='" + q(old) + "';$p='" + q(pending) + "';$n='" + q(fresh) + "';"
							+ "for($i=0;$i -lt 120;$i++){try{Remove-Item -LiteralPath $o -Force -ErrorAction Stop;break}catch{Start-Sleep -Milliseconds 500}};"
							+ "if(-not (Test-Path -LiteralPath $o)){Move-Item -LiteralPath $p -Destination $n -Force}";
					new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-WindowStyle", "Hidden", "-Command", ps)
							.redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
				} else {
					Files.deleteIfExists(old);
					Files.move(pending, fresh, StandardCopyOption.REPLACE_EXISTING);
				}
			} catch (Exception ignored) {
				// the pending jar just stays put (the game ignores it) and the swap is tried again next time
			}
		}, "AuthoritySMP update swap"));
	}

	static String q(Path p) { return p.toAbsolutePath().toString().replace("'", "''"); }
}
