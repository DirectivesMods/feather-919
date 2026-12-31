package feather919;

import com.github.difflib.DiffUtils;
import com.github.difflib.UnifiedDiffUtils;
import com.github.difflib.patch.Patch;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

@DisableCachingByDefault(because = "Fast, and people expect it to run every time")
public abstract class GeneratePatches extends DefaultTask {
    @InputDirectory
    public abstract DirectoryProperty getDecompiled();

    @Internal
    public abstract DirectoryProperty getPatches();

    @Internal
    public abstract DirectoryProperty getSources();

    @TaskAction
    void run() throws IOException {
        Path decompiled = getDecompiled().get().getAsFile().toPath();
        Path patches = getPatches().get().getAsFile().toPath();
        Path sources = getSources().get().getAsFile().toPath();
        List<String> names = Sources.list(sources);
        if (names.isEmpty()) throw new GradleException("src/main/java is empty, so there's nothing to save. Run ./gradlew setup first.");

        Set<String> current = new HashSet<>();
        for (String name : names) {
            Path original = decompiled.resolve(name);
            List<String> after = Files.readAllLines(sources.resolve(name));
            if (!Files.exists(original)) {
                Sources.write(patches.resolve(name), after);
                current.add(name);
                continue;
            }
            List<String> before = Files.readAllLines(original);
            Patch<String> patch = DiffUtils.diff(before, after);
            if (patch.getDeltas().isEmpty()) continue;
            Sources.write(patches.resolve(name + Sources.PATCH), UnifiedDiffUtils.generateUnifiedDiff("a/" + name, "b/" + name, before, patch, 3));
            current.add(name + Sources.PATCH);
        }
        for (String name : Sources.list(patches)) if (!current.contains(name)) Files.delete(patches.resolve(name));
        getLogger().lifecycle("{} patches saved", current.size());
    }
}
