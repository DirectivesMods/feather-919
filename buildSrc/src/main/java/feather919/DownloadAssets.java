package feather919;

import groovy.json.JsonSlurper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

@DisableCachingByDefault(because = "Too big to be worth copying")
public abstract class DownloadAssets extends DefaultTask {
    private final HttpClient client = HttpClient.newHttpClient();

    @Input
    public abstract Property<String> getIndexUrl();

    @OutputDirectory
    public abstract DirectoryProperty getAssets();

    @TaskAction
    void run() throws Exception {
        Path assets = getAssets().get().getAsFile().toPath();
        URI url = URI.create(getIndexUrl().get());
        String[] path = url.getPath().split("/");
        Path index = assets.resolve("indexes").resolve(path[path.length - 1]);
        download(url, index, path[path.length - 2]);

        Map<?, ?> objects = (Map<?, ?>) ((Map<?, ?>) new JsonSlurper().parse(index.toFile())).get("objects");
        List<String> hashes = objects.values().stream().map(object -> (String) ((Map<?, ?>) object).get("hash")).distinct().toList();
        getLogger().lifecycle("Checking {} assets", hashes.size());
        try (ExecutorService threads = Executors.newFixedThreadPool(16)) {
            List<Future<?>> downloads = hashes.stream().<Future<?>>map(hash -> threads.submit(() -> {
                String name = hash.substring(0, 2) + "/" + hash;
                download(URI.create("https://resources.download.minecraft.net/" + name), assets.resolve("objects").resolve(name), hash);
                return null;
            })).toList();
            for (Future<?> download : downloads) download.get();
        }
    }

    private void download(URI url, Path file, String sha1) throws Exception {
        if (Files.exists(file) && sha1(Files.readAllBytes(file)).equals(sha1)) return;
        HttpResponse<byte[]> response = client.send(HttpRequest.newBuilder(url).build(), HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() != 200 || !sha1(response.body()).equals(sha1)) {
            throw new IOException("Bad download from " + url + " (status " + response.statusCode() + ")");
        }
        Files.createDirectories(file.getParent());
        Path partial = file.resolveSibling(file.getFileName() + ".part");
        Files.write(partial, response.body());
        Files.move(partial, file, StandardCopyOption.REPLACE_EXISTING);
    }

    private static String sha1(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(bytes));
    }
}
