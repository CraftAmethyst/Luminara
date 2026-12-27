package org.craftamethyst.luminara.build

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

import java.security.MessageDigest

abstract class VerifyPaperInputs extends DefaultTask {
    @InputFiles
    @PathSensitive(PathSensitivity.NAME_ONLY)
    abstract ConfigurableFileCollection getPaperFiles()

    @Input
    abstract MapProperty<String, String> getExpectedSha256()



    @OutputDirectory
    abstract DirectoryProperty getVerifiedDirectory()
    @TaskAction
    void verify() {
        Map<String, File> filesByName = [:]
        paperFiles.files.each { File file ->
            if (!file.isFile()) {
                throw new GradleException("Missing pinned Paper input: ${file}")
            }
            if (filesByName.put(file.name, file) != null) {
                throw new GradleException("Duplicate pinned Paper input filename: ${file.name}")
            }
        }
        Map<String, String> expected = expectedSha256.get()
        if (filesByName.keySet() != expected.keySet()) {
            def missing = expected.keySet() - filesByName.keySet()
            def unexpected = filesByName.keySet() - expected.keySet()
            throw new GradleException("Pinned Paper input set mismatch; missing=${missing}, unexpected=${unexpected}")
        }
        expected.each { String name, String digest ->
            File file = filesByName.get(name)
            MessageDigest sha256 = MessageDigest.getInstance('SHA-256')
            file.withInputStream { input ->
                byte[] buffer = new byte[65536]
                for (int count = input.read(buffer); count >= 0; count = input.read(buffer)) {
                    if (count > 0) sha256.update(buffer, 0, count)
                }
            }
            String actual = sha256.digest().encodeHex().toString()
            if (actual != digest) {
                throw new GradleException("SHA-256 mismatch for ${file}: expected ${digest}, got ${actual}")
            }
        }
        File output = verifiedDirectory.get().asFile
        if (output.exists()) project.delete(output)
        if (!output.mkdirs() && !output.isDirectory()) {
            throw new GradleException("Cannot create verified Paper input directory: ${output}")
        }
        filesByName.each { String name, File file ->
            java.nio.file.Files.copy(file.toPath(), new File(output, name).toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING)
        }
    }

}
