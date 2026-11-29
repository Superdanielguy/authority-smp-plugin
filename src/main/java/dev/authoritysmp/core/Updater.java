package dev.authoritysmp.core;

import dev.authoritysmp.AuthorityPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.io.File;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Keeps the plugin up to date by itself: every build of the repo is published as a GitHub release
 * ("build-N" with AuthoritySMP.jar attached). This checks for a newer one, downloads it into the server's update
 * folder (plugins/update), and the server swaps it in on its next restart. Works on any host, no files to touch.
 */
public final class Updater {
    private Updater() {}

    static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NEVER).build();
    /** the build waiting in the update folder (so it isn't downloaded twice) */
    static volatile int pending = -1;

    public static void enable(AuthorityPlugin pl) {
        var cfg = pl.getConfig();
        Cmd.register("authupdate", List.of(), true, (s, a) -> {
            Txt.send(s, "&7Checking for a new Authority SMP build...");
            Bukkit.getScheduler().runTaskAsynchronously(pl, () -> {
                String r = check(pl);
                Bukkit.getScheduler().runTask(pl, () -> Txt.send(s, r));
            });
        }, null);
        if (!cfg.getBoolean("auto-update.enabled", true)) return;
        long every = Math.max(5, cfg.getLong("auto-update.check-minutes", 30)) * 60 * 20;
        Bukkit.getScheduler().runTaskTimerAsynchronously(pl, () -> {
            String r = check(pl);
            pl.getLogger().info("auto-update: " + Txt.plain(Txt.c(r)));
        }, 20 * 30, every);
    }

    /** this jar's build number (the version is 1.0.N, N = the GitHub build it came from) */
    static int myBuild(AuthorityPlugin pl) {
        String v = pl.getPluginMeta().getVersion();
        Matcher m = Pattern.compile("(\\d+)$").matcher(v);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    /** checks GitHub and downloads a newer build if there is one; returns a message for whoever asked */
    static synchronized String check(AuthorityPlugin pl) {
        var cfg = pl.getConfig();
        String repo = cfg.getString("auto-update.repo", "Superdanielguy/authority-smp-plugin");
        // the repo was called "nexus" for a while
        if (repo == null || repo.isBlank() || repo.equalsIgnoreCase("Superdanielguy/nexus")) repo = "Superdanielguy/authority-smp-plugin";
        String token = cfg.getString("auto-update.token", "");
        if (token == null || token.isBlank()) return "&cAuto-update has no GitHub token yet: put one in config.yml under auto-update.token.";
        try {
            HttpResponse<String> res = HTTP.send(api("https://api.github.com/repos/" + repo + "/releases/latest", token)
                    .header("Accept", "application/vnd.github+json").build(), HttpResponse.BodyHandlers.ofString());
            // a renamed repo answers with a redirect to its new address
            for (int i = 0; i < 3 && res.statusCode() / 100 == 3; i++) {
                String loc = res.headers().firstValue("location").orElse("");
                if (!loc.startsWith("https://api.github.com/")) break;
                res = HTTP.send(api(loc, token).header("Accept", "application/vnd.github+json").build(), HttpResponse.BodyHandlers.ofString());
            }
            if (res.statusCode() == 401 || res.statusCode() == 403) return "&cGitHub refused the token (" + res.statusCode() + "): check auto-update.token.";
            if (res.statusCode() == 404) return "&cNo release found (or the token can't see " + repo + ").";
            if (res.statusCode() != 200) return "&cGitHub said " + res.statusCode() + ".";
            String body = res.body();
            Matcher tag = Pattern.compile("\"tag_name\"\\s*:\\s*\"build-(\\d+)\"").matcher(body);
            if (!tag.find()) return "&cThe latest release isn't a build-N release.";
            int latest = Integer.parseInt(tag.group(1)), mine = myBuild(pl);
            if (latest <= mine) return "&aUp to date &7(build " + mine + ").";
            if (latest == pending) return "&eBuild " + latest + " is downloaded already: &frestart the server &eto use it.";
            // the asset's API url (downloadable with the token): the one named AuthoritySMP.jar
            Matcher asset = Pattern.compile("\"url\"\\s*:\\s*\"(https://api\\.github\\.com/repos/[^\"]+/releases/assets/\\d+)\"[^{}]*?\"name\"\\s*:\\s*\"AuthoritySMP\\.jar\"").matcher(body);
            if (!asset.find()) return "&cBuild " + latest + " has no AuthoritySMP.jar attached.";
            File folder = Bukkit.getUpdateFolderFile();
            folder.mkdirs();
            File out = new File(folder, pl.jarFile().getName()), tmp = new File(folder, out.getName() + ".part");
            if (!download(asset.group(1), token, tmp)) return "&cDownloading build " + latest + " failed.";
            Files.move(tmp.toPath(), out.toPath(), StandardCopyOption.REPLACE_EXISTING);
            pending = latest;
            String msg = "&eAuthority SMP build " + latest + " downloaded &7(running " + mine + ")&e: &frestart the server &eto update.";
            Bukkit.getScheduler().runTask(pl, () -> {
                for (Player p : Bukkit.getOnlinePlayers()) if (p.isOp()) Txt.send(p, msg);
            });
            return msg;
        } catch (Exception e) {
            return "&cCouldn't reach GitHub: " + e.getMessage();
        }
    }

    static HttpRequest.Builder api(String url, String token) {
        return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30))
                .header("Authorization", "Bearer " + token.trim())
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "AuthoritySMP-updater");
    }

    /** GitHub answers an asset download with a redirect to its file store, which must be fetched without the token */
    static boolean download(String assetUrl, String token, File to) throws Exception {
        HttpResponse<java.nio.file.Path> res = HTTP.send(api(assetUrl, token).header("Accept", "application/octet-stream").build(),
                HttpResponse.BodyHandlers.ofFile(to.toPath()));
        if (res.statusCode() == 302 || res.statusCode() == 301 || res.statusCode() == 307) {
            String loc = res.headers().firstValue("location").orElse(null);
            if (loc == null) return false;
            res = HTTP.send(HttpRequest.newBuilder(URI.create(loc)).timeout(Duration.ofMinutes(2))
                    .header("User-Agent", "AuthoritySMP-updater").build(), HttpResponse.BodyHandlers.ofFile(to.toPath()));
        }
        // a real jar starts with the zip signature
        if (res.statusCode() != 200 || to.length() < 1000) return false;
        try (var in = Files.newInputStream(to.toPath())) {
            byte[] sig = in.readNBytes(2);
            return sig.length == 2 && sig[0] == 'P' && sig[1] == 'K';
        }
    }
}
