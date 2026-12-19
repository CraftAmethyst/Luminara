package org.craftamethyst.luminara.build

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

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
        project.delete(output)
        indexes.each { String relativePath, LinkedHashSet<String> lines ->
            File index = new File(output, relativePath)
            index.parentFile.mkdirs()
            index.setText(lines.join('\n') + '\n', 'UTF-8')
        }
    }
}
