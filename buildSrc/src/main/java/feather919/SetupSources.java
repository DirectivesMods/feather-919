package feather919;

import com.github.difflib.UnifiedDiffUtils;
import com.github.difflib.patch.PatchFailedException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

@DisableCachingByDefault(because = "Writes the code people edit")
public abstract class SetupSources extends DefaultTask {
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

        for (String name : Sources.list(decompiled)) Sources.write(sources.resolve(name), Files.readAllLines(decompiled.resolve(name)));

        List<String> failed = new ArrayList<>();
        List<String> names = Sources.list(patches);
        for (String name : names) {
            List<String> lines = Files.readAllLines(patches.resolve(name));
            if (!name.endsWith(Sources.PATCH)) {
                Sources.write(sources.resolve(name), lines);
                continue;
            }
            Path target = sources.resolve(name.substring(0, name.length() - Sources.PATCH.length()));
            try {
                Sources.write(target, UnifiedDiffUtils.parseUnifiedDiff(lines).applyTo(Files.readAllLines(target)));
            } catch (PatchFailedException | IOException e) {
                failed.add(name + ": " + e.getMessage());
            }
        }
        if (!failed.isEmpty()) throw new GradleException("These patches didn't apply:\n" + String.join("\n", failed));
        getLogger().lifecycle("The code is in src/main/java, with {} patches applied", names.size());
    }
}
