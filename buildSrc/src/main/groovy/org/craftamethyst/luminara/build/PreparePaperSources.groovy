package org.craftamethyst.luminara.build

import com.github.difflib.UnifiedDiffUtils
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.util.PatternFilterable

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipFile

abstract class PreparePaperSources extends DefaultTask {
    @InputFiles
    @PathSensitive(PathSensitivity.NONE)
    abstract ConfigurableFileCollection getBundleFiles()

    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    abstract ConfigurableFileCollection getManifestAndPatches()

    @Input
    abstract ListProperty<String> getIncludedSources()

    @Internal
    abstract RegularFileProperty getManifestFile()

    @OutputDirectory
    abstract DirectoryProperty getOutputDirectory()

    @TaskAction
    void prepare() {
        File manifest = manifestFile.get().asFile
        if (!manifest.isFile()) throw new GradleException("Missing Paper source manifest: ${manifest}")
        List<String> listed = manifest.readLines('UTF-8').collect { it.trim() }.findAll { it && !it.startsWith('#') }
        if (listed.isEmpty()) throw new GradleException("Paper source manifest is empty: ${manifest}")
        if (listed != listed.toSet().toList().sort()) {
            throw new GradleException("Paper source manifest must be sorted and duplicate-free: ${manifest}")
        }
        listed.each { this.validateRelativeJavaPath(it, "manifest ${manifest}") }
        if (listed != includedSources.get()) throw new GradleException("Paper source manifest changed during task configuration: ${manifest}")

        Set<String> listedPatches = listed.collect { it + '.patch' } as Set
        Set<String> actualPatches = new LinkedHashSet<>()
        manifestAndPatches.files.findAll { it != manifest }.each { File file ->
            String relative = project.relativePath(file).replace('\\', '/')
            String prefix = project.relativePath(manifest.parentFile).replace('\\', '/') + '/patches/'
            if (!relative.startsWith(prefix)) throw new GradleException("Patch input is outside ${prefix}: ${file}")
            String patch = relative.substring(prefix.length())
            if (!patch.endsWith('.java.patch')) throw new GradleException("Unexpected Paper patch file: ${file}")
            this.validateRelativeJavaPath(patch.substring(0, patch.length() - '.patch'.length()), "patch ${file}")
            if (!actualPatches.add(patch)) throw new GradleException("Duplicate Paper patch path: ${patch}")
        }
        Set<String> orphanedPatches = actualPatches.findAll { String patch -> !listedPatches.contains(patch) } as Set
        if (!orphanedPatches.isEmpty()) {
            throw new GradleException("Orphaned Paper patches: ${orphanedPatches}")
        }
        if (bundleFiles.files.size() != 1 || !bundleFiles.singleFile.isFile()) {
            throw new GradleException("Expected exactly one verified Paper dev-bundle ZIP, got: ${bundleFiles.files}")
        }

        File outDir = outputDirectory.get().asFile
        if (outDir.exists()) project.delete(outDir)
        if (!outDir.mkdirs() && !outDir.isDirectory()) throw new GradleException("Cannot create Paper source output: ${outDir}")

        ZipFile zip = new ZipFile(bundleFiles.singleFile, StandardCharsets.UTF_8)
        try {
            Map<String, String> outputs = new LinkedHashMap<>()
            listed.each { String sourcePath ->
                String entryName = "patches/${sourcePath}"
                def entry = zip.getEntry(entryName)
                if (entry == null || entry.directory) throw new GradleException("Missing source in Paper dev-bundle: ${entryName}")
                List<String> lines = zip.getInputStream(entry).withCloseable { stream ->
                    stream.getText('UTF-8').replace('\r\n', '\n').replace('\r', '\n').readLines()
                }
                String patchPath = "${sourcePath}.patch"
                List<String> patched = lines
                if (actualPatches.contains(patchPath)) {
                    File patchFile = new File(manifest.parentFile, "patches/${patchPath}")
                    if (patchFile.length() == 0) throw new GradleException("Empty Paper patch: ${patchFile}")
                    List<String> patchLines = patchFile.readLines('UTF-8').collect { it.replace('\r\n', '\n').replace('\r', '\n') }
                    try {
                        def parsed = UnifiedDiffUtils.parseUnifiedDiff(patchLines)
                        if (parsed == null || parsed.deltas == null || parsed.deltas.isEmpty()) {
                            throw new GradleException("Paper patch contains no deltas: ${patchFile}")
                        }
                        patched = this.applyExactly(lines, parsed, patchFile)
                    } catch (GradleException e) {
                        throw e
                    } catch (Exception e) {
                        throw new GradleException("Cannot apply Paper patch ${patchFile} to ${entryName}: ${e.message}", e)
                    }
                }
                String targetPath = preparedSourcePath(sourcePath)
                String text = patched.join('\n') + (patched.isEmpty() ? '' : '\n')
                text = text.replaceAll('org\\.bukkit\\.craftbukkit\\.v1_20_R1(?=[.;/])', 'org.bukkit.craftbukkit.v')
                        .replaceAll('org/bukkit/craftbukkit/v1_20_R1(?=[/;])', 'org/bukkit/craftbukkit/v')
                // 1.20.1 LogUtils lacks Paper's getClassLogger; use its caller's simple-name logger category.
                text = text.replace('LogUtils.getClassLogger()', 'org.slf4j.LoggerFactory.getLogger(java.lang.invoke.MethodHandles.lookup().lookupClass().getSimpleName())')
                if (outputs.put(targetPath, text) != null) throw new GradleException("Paper source output path collision: ${targetPath}")
            }
            outputs.each { String relative, String text ->
                Path target = outDir.toPath().resolve(relative).normalize()
                if (!target.startsWith(outDir.toPath().normalize())) throw new GradleException("Paper source output escapes destination: ${relative}")
                Files.createDirectories(target.parent)
                Files.write(target, text.getBytes(StandardCharsets.UTF_8))
            }
        } finally {
            zip.close()
        }
    }

static void validateRelativeJavaPath(String path, String origin) {
        if (!path.endsWith('.java') || path.startsWith('/') || path.contains('\\') || path.split('/').any { it in ['', '.', '..'] }) {
            throw new GradleException("Invalid relative Paper Java path in ${origin}: ${path}")
        }
    }

    static String preparedSourcePath(String sourcePath) {
        return sourcePath
                .replace('org/bukkit/craftbukkit/v1_20_R1/', 'org/bukkit/craftbukkit/v/')
                .replace('org/bukkit/craftbukkit/v1_20_R1', 'org/bukkit/craftbukkit/v')
    }

static List<String> applyExactly(List<String> original, def patch, File patchFile) {
        List<String> result = new ArrayList<>(original)
        int shift = 0
        patch.deltas.each { delta ->
            int position = delta.source.position
            List<String> expected = delta.source.lines
            int actualPosition = position + shift
            if (actualPosition < 0 || actualPosition + expected.size() > result.size() || result.subList(actualPosition, actualPosition + expected.size()) != expected) {
                throw new GradleException("Paper patch context mismatch in ${patchFile} at original line ${position + 1}")
            }
            result.subList(actualPosition, actualPosition + expected.size()).clear()
            result.addAll(actualPosition, delta.target.lines)
            shift += delta.target.lines.size() - expected.size()
        }
        result
    }
}
