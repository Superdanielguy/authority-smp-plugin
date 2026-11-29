package dev.nexus;

import java.io.File;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The repo's releases: every build is "build-N" with the jars of Nexus, each module and the client mods attached. */
final class Github {
    private Github() {}

    static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NEVER).build();

    /** the latest build: its number and its assets (name -> API url) */
    record Release(int build, Map<String, String> assets, String error) {}

    static final String REPO = "Superdanielguy/nexus", OLD_REPO = "Superdanielguy/authority-smp-plugin";

    /** the repo the modules come from (the old name, from before it was renamed, means the new one) */
    static String repo() {
        String r = Nexus.get().getConfig().getString("github.repo", REPO);
        return r == null || r.isBlank() || r.equalsIgnoreCase(OLD_REPO) ? REPO : r.trim();
    }

    static String token() { return Nexus.get().getConfig().getString("github.token", ""); }

    static HttpRequest.Builder api(String url) {
        return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30))
                .header("Authorization", "Bearer " + token().trim())
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "Nexus");
    }

    static Release latest() {
        if (token() == null || token().isBlank()) return new Release(0, Map.of(), "no GitHub token yet: put one in plugins/Nexus/config.yml under github.token");
        try {
            HttpResponse<String> res = HTTP.send(api("https://api.github.com/repos/" + repo() + "/releases/latest")
                    .header("Accept", "application/vnd.github+json").build(), HttpResponse.BodyHandlers.ofString());
            // a renamed repo answers with a redirect to its new address
            for (int i = 0; i < 3 && res.statusCode() / 100 == 3; i++) {
                String loc = res.headers().firstValue("location").orElse("");
                if (!loc.startsWith("https://api.github.com/")) break;
                res = HTTP.send(api(loc).header("Accept", "application/vnd.github+json").build(), HttpResponse.BodyHandlers.ofString());
            }
            if (res.statusCode() == 401 || res.statusCode() == 403) return new Release(0, Map.of(), "GitHub refused the token (" + res.statusCode() + ")");
            if (res.statusCode() != 200) return new Release(0, Map.of(), "GitHub said " + res.statusCode());
            String body = res.body();
            Matcher tag = Pattern.compile("\"tag_name\"\\s*:\\s*\"build-(\\d+)\"").matcher(body);
            if (!tag.find()) return new Release(0, Map.of(), "the latest release isn't a build-N release");
            Map<String, String> assets = new LinkedHashMap<>();
            Matcher a = Pattern.compile("\"url\"\\s*:\\s*\"(https://api\\.github\\.com/repos/[^\"]+/releases/assets/\\d+)\"[^{}]*?\"name\"\\s*:\\s*\"([^\"]+)\"").matcher(body);
            while (a.find()) assets.put(a.group(2), a.group(1));
            return new Release(Integer.parseInt(tag.group(1)), assets, null);
        } catch (Exception e) {
            return new Release(0, Map.of(), "couldn't reach GitHub: " + e.getMessage());
        }
    }

    /** downloads an asset to a file (GitHub redirects to its file store, fetched without the token) */
    static boolean download(String assetUrl, File to, boolean jar) throws Exception {
        HttpResponse<java.nio.file.Path> res = HTTP.send(api(assetUrl).header("Accept", "application/octet-stream").build(),
                HttpResponse.BodyHandlers.ofFile(to.toPath()));
        if (res.statusCode() / 100 == 3) {
            String loc = res.headers().firstValue("location").orElse(null);
            if (loc == null) return false;
            res = HTTP.send(HttpRequest.newBuilder(URI.create(loc)).timeout(Duration.ofMinutes(2)).header("User-Agent", "Nexus").build(),
                    HttpResponse.BodyHandlers.ofFile(to.toPath()));
        }
        if (res.statusCode() != 200 || to.length() < (jar ? 1000 : 2)) return false;
        if (!jar) return true;
        try (var in = Files.newInputStream(to.toPath())) {
            byte[] sig = in.readNBytes(2);
            return sig.length == 2 && sig[0] == 'P' && sig[1] == 'K';
        }
    }

    static String text(String assetUrl) throws Exception {
        File f = File.createTempFile("nexus", ".txt");
        try {
            if (!download(assetUrl, f, false)) return null;
            return Files.readString(f.toPath());
        } finally {
            f.delete();
        }
    }
}
