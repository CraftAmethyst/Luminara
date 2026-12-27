package org.craftamethyst.luminara.build

import com.github.difflib.DiffUtils
import com.github.difflib.UnifiedDiffUtils
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.zip.ZipFile

abstract class GeneratePaperPatch extends DefaultTask {
    @InputFiles
    @PathSensitive(PathSensitivity.NONE)
    abstract ConfigurableFileCollection getBundleFiles()

    @Input
    abstract Property<String> getSourcePath()

    @InputFile
    @PathSensitive(PathSensitivity.RELATIVE)
    abstract RegularFileProperty getEditedSourceFile()

    @OutputFile
    abstract RegularFileProperty getPatchFile()

    @TaskAction
    void generate() {
        String path = sourcePath.get()
        PreparePaperSources.validateRelativeJavaPath(path, "-PpaperSourcePath")
        if (bundleFiles.files.size() != 1 || !bundleFiles.singleFile.isFile()) {
            throw new GradleException("Expected exactly one verified Paper dev-bundle ZIP, got: ${bundleFiles.files}")
        }

        List<String> original
        ZipFile zip = new ZipFile(bundleFiles.singleFile, StandardCharsets.UTF_8)
        try {
            String entryName = "patches/${path}"
            def entry = zip.getEntry(entryName)
            if (entry == null || entry.directory) throw new GradleException("Missing source in Paper dev-bundle: ${entryName}")
            original = zip.getInputStream(entry).withCloseable { stream ->
                stream.getText('UTF-8').replace('\r\n', '\n').replace('\r', '\n').readLines()
            }
        } finally {
            zip.close()
        }

        File output = patchFile.get().asFile
        generatePatch(original, editedSourceFile.get().asFile, output, path, true)
        logger.lifecycle("Generated exact Paper patch: ${project.relativePath(output)}")
    }

    static boolean generatePatch(List<String> original, File editedSourceFile, File output, String path, boolean failOnNoChanges) {
        List<String> edited = editedSourceFile.readLines('UTF-8').collect { it.replace('\r\n', '\n').replace('\r', '\n') }
        List<String> patchTarget = restoreCraftBukkitVersion(edited)
        if (original == patchTarget) {
            Files.deleteIfExists(output.toPath())
            if (failOnNoChanges) throw new GradleException("No changes to generate for Paper source: ${path}")
            return false
        }

        String sourceName = "a/patches/${path}"
        String targetName = "b/patches/${path}"
        List<String> generated = UnifiedDiffUtils.generateUnifiedDiff(
                sourceName, targetName, original, DiffUtils.diff(original, patchTarget), 3)
        def parsed = UnifiedDiffUtils.parseUnifiedDiff(generated)
        List<String> applied = PreparePaperSources.applyExactly(original, parsed, output)
        if (applied != patchTarget || normalizeCraftBukkitVersion(applied) != edited) {
            throw new GradleException("Generated Paper patch did not reproduce prepared source: ${path}")
        }

        Files.createDirectories(output.toPath().parent)
        Path temporary = Files.createTempFile(output.toPath().parent, output.name + '.', '.tmp')
        try {
            Files.write(temporary, (String.join('\n', generated) + '\n').getBytes(StandardCharsets.UTF_8))
            moveAtomically(temporary, output.toPath())
        } finally {
            Files.deleteIfExists(temporary)
        }
        return true
    }

    static void moveAtomically(Path source, Path target) {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (AtomicMoveNotSupportedException ignored) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING)
        }
    }

    static List<String> restoreCraftBukkitVersion(List<String> lines) {
        return lines.collect { String line ->
            line.replaceAll('org\\.bukkit\\.craftbukkit\\.v(?=[.;/])', 'org.bukkit.craftbukkit.v1_20_R1')
                    .replaceAll('org/bukkit/craftbukkit/v(?=[/;])', 'org/bukkit/craftbukkit/v1_20_R1')
        }
    }

    static List<String> normalizeCraftBukkitVersion(List<String> lines) {
        return lines.collect { String line ->
            line.replaceAll('org\\.bukkit\\.craftbukkit\\.v1_20_R1(?=[.;/])', 'org.bukkit.craftbukkit.v')
                    .replaceAll('org/bukkit/craftbukkit/v1_20_R1(?=[/;])', 'org/bukkit/craftbukkit/v')
        }
    }
}
