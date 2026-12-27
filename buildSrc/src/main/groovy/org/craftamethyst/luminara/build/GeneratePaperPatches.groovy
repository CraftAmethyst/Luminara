package org.craftamethyst.luminara.build

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Comparator
import java.util.zip.ZipFile

abstract class GeneratePaperPatches extends DefaultTask {
    @InputFiles
    @PathSensitive(PathSensitivity.NONE)
    abstract ConfigurableFileCollection getBundleFiles()

    @InputFile
    @PathSensitive(PathSensitivity.RELATIVE)
    abstract RegularFileProperty getManifestFile()

    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    abstract DirectoryProperty getEditedSourceDirectory()

    @Internal
    abstract DirectoryProperty getPatchDirectory()

    @TaskAction
    void generate() {
        File manifest = manifestFile.get().asFile
        if (!manifest.isFile()) throw new GradleException("Missing Paper source manifest: ${manifest}")
        List<String> paths = manifest.readLines('UTF-8').collect { it.trim() }.findAll { it && !it.startsWith('#') }
        if (paths.isEmpty()) throw new GradleException("Paper source manifest is empty: ${manifest}")
        if (paths != paths.toSet().toList().sort()) {
            throw new GradleException("Paper source manifest must be sorted and duplicate-free: ${manifest}")
        }
        paths.each { PreparePaperSources.validateRelativeJavaPath(it, "manifest ${manifest}") }

        if (bundleFiles.files.size() != 1 || !bundleFiles.singleFile.isFile()) {
            throw new GradleException("Expected exactly one verified Paper dev-bundle ZIP, got: ${bundleFiles.files}")
        }
        File sourceDirectory = editedSourceDirectory.get().asFile
        if (!sourceDirectory.isDirectory()) throw new GradleException("Missing prepared Paper source directory: ${sourceDirectory}")
        File outputDirectory = patchDirectory.get().asFile
        Files.createDirectories(outputDirectory.toPath())
        File stagingDirectory = Files.createTempDirectory(
                outputDirectory.toPath().toAbsolutePath().parent, '.paper-patches-').toFile()
        int generated = 0
        int unchanged = 0
        try {
            ZipFile zip = new ZipFile(bundleFiles.singleFile, StandardCharsets.UTF_8)
        try {
            paths.each { String path ->
                String entryName = "patches/${path}"
                def entry = zip.getEntry(entryName)
                if (entry == null || entry.directory) throw new GradleException("Missing source in Paper dev-bundle: ${entryName}")
                List<String> original = zip.getInputStream(entry).withCloseable { stream ->
                    stream.getText('UTF-8').replace('\r\n', '\n').replace('\r', '\n').readLines()
                }

                String editedPath = PreparePaperSources.preparedSourcePath(path)
                File editedSource = new File(sourceDirectory, editedPath)
                if (!editedSource.isFile()) throw new GradleException("Missing prepared Paper source ${editedPath} for ${path}")
                File output = new File(stagingDirectory, "${path}.patch")
                if (GeneratePaperPatch.generatePatch(original, editedSource, output, path, false)) {
                    generated++
                    logger.lifecycle("Generated exact Paper patch: ${project.relativePath(output)}")
                } else {
                    unchanged++
                }
            }
        } finally {
            zip.close()
        }
        publishAtomically(outputDirectory, stagingDirectory)
        logger.lifecycle("Paper patches generated: ${generated}; unchanged sources: ${unchanged}")
        } finally {
            if (stagingDirectory.isDirectory()) {
                Files.walk(stagingDirectory.toPath()).withCloseable { stream ->
                    stream.sorted(Comparator.reverseOrder()).forEach { Files.deleteIfExists(it) }
                }
            }
        }
    }

    private static void publishAtomically(File outputDirectory, File stagingDirectory) {
        java.nio.file.Path output = outputDirectory.toPath().toAbsolutePath().normalize()
        java.nio.file.Path staging = stagingDirectory.toPath().toAbsolutePath().normalize()
        java.nio.file.Path backup = Files.createTempDirectory(output.parent, '.paper-patches-backup-')
        Files.deleteIfExists(backup)
        boolean oldOutputMoved = false
        try {
            moveDirectory(output, backup)
            oldOutputMoved = true
            moveDirectory(staging, output)
            deleteRecursively(backup)
            oldOutputMoved = false
        } catch (Exception failure) {
            if (oldOutputMoved) {
                try {
                    deleteRecursively(output)
                    moveDirectory(backup, output)
                    oldOutputMoved = false
                } catch (Exception rollbackFailure) {
                    rollbackFailure.addSuppressed(failure)
                    throw new GradleException(
                            "Could not publish Paper patches; previous output was retained at "
                                    + backup,
                            rollbackFailure)
                }
            } else {
                deleteRecursively(backup)
            }
            throw failure
        }
    }

    private static void moveDirectory(java.nio.file.Path source, java.nio.file.Path target) {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE)
        } catch (AtomicMoveNotSupportedException ignored) {
            Files.move(source, target)
        }
    }

    private static void deleteRecursively(java.nio.file.Path directory) {
        if (!Files.exists(directory, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            return
        }
        Files.walk(directory).withCloseable { stream ->
            stream.sorted(Comparator.reverseOrder()).forEach { Files.deleteIfExists(it) }
        }
    }
}
