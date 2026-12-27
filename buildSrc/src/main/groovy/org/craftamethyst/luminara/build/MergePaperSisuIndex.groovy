package org.craftamethyst.luminara.build

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.util.zip.ZipFile

abstract class MergePaperSisuIndex extends DefaultTask {
    private static final String INDEX_PREFIX = 'META-INF/sisu/'

    @InputFiles
    @PathSensitive(PathSensitivity.NONE)
    abstract ConfigurableFileCollection getArchives()

    @OutputDirectory
    abstract DirectoryProperty getOutputDirectory()

    @TaskAction
    void mergeIndexes() {
        Map<String, LinkedHashSet<String>> indexes = new TreeMap<>()
        archives.files.sort { it.absolutePath }.each { File archive ->
            ZipFile zip = new ZipFile(archive)
            try {
                zip.entries().each { entry ->
                    if (!entry.isDirectory() && entry.name.startsWith(INDEX_PREFIX)) {
                        String relativePath = entry.name.substring(INDEX_PREFIX.length())
                        LinkedHashSet<String> lines = indexes.get(relativePath)
                        if (lines == null) {
                            lines = new LinkedHashSet<>()
                            indexes.put(relativePath, lines)
                        }
                        zip.getInputStream(entry).withCloseable { stream ->
                            stream.newReader('UTF-8').withCloseable { reader ->
                                reader.eachLine { String line ->
                                    if (!line.isBlank()) {
                                        lines.add(line)
                                    }
                                }
                            }
                        }
                    }
                }
            } finally {
                zip.close()
            }
        }

        File output = outputDirectory.get().asFile
        Path outputPath = output.toPath().toAbsolutePath().normalize()
        if (Files.isSymbolicLink(outputPath)) {
            throw new GradleException("Sisu output directory must not be a symbolic link: ${output}")
        }
        project.delete(output)
        Files.createDirectories(outputPath)
        Path realOutput = outputPath.toRealPath()
        indexes.each { String relativePath, LinkedHashSet<String> lines ->
            MergePaperSisuIndex.validateRelativeIndexPath(relativePath)
            Path index = outputPath.resolve(relativePath).normalize()
            if (!index.startsWith(outputPath)) {
                throw new GradleException("Sisu index escapes output directory: ${relativePath}")
            }
            Path parent = index.parent
            MergePaperSisuIndex.ensureNoSymbolicLinks(outputPath, parent)
            Files.createDirectories(parent)
            if (!parent.toRealPath().startsWith(realOutput)) {
                throw new GradleException("Sisu index parent escapes output directory: ${relativePath}")
            }
            if (Files.isSymbolicLink(index) || Files.exists(index, LinkOption.NOFOLLOW_LINKS)) {
                throw new GradleException("Sisu index output already exists or is a symbolic link: ${relativePath}")
            }
            List<String> sortedLines = lines.toList().sort()
            Files.write(
                    index,
                    (sortedLines.join('\n') + '\n').getBytes('UTF-8'),
                    StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE)
        }
    }

    private static void validateRelativeIndexPath(String relativePath) {
        if (!relativePath || relativePath.startsWith('/') || relativePath.contains('\\') ||
                relativePath.split('/').any { it in ['', '.', '..'] }) {
            throw new GradleException("Invalid relative Sisu index path: ${relativePath}")
        }
    }

    private static void ensureNoSymbolicLinks(Path root, Path target) {
        Path normalizedRoot = root.toAbsolutePath().normalize()
        Path normalizedTarget = target.toAbsolutePath().normalize()
        if (!normalizedTarget.startsWith(normalizedRoot)) {
            throw new GradleException("Sisu index parent escapes output directory: ${target}")
        }
        Path current = normalizedRoot
        for (int i = 0; i < normalizedRoot.relativize(normalizedTarget).nameCount; i++) {
            current = current.resolve(normalizedRoot.relativize(normalizedTarget).getName(i).toString())
            if (Files.isSymbolicLink(current)) {
                throw new GradleException("Sisu output contains a symbolic link: ${current}")
            }
        }
    }
}
