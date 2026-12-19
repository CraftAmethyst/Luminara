package org.craftamethyst.luminara.build

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

import java.util.regex.Pattern

abstract class ComparePaperRuns extends DefaultTask {
    @InputFile @Optional @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getReferenceReport()

    @InputFile @Optional @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getForgeReport()

    @InputFile @Optional @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getFabricReport()

    private static final Pattern UUID_PATTERN = Pattern.compile('(?i)\\b[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}\\b')
    private static final Set<String> IGNORED_KEYS = ['timestamp', 'timeMillis', 'absoluteTime', 'uuid', 'brand', 'loaderRegistrations'] as Set

    @TaskAction
    void compareReports() {
        Map<String, File> reports = [
                Paper196: referenceReport.orNull?.asFile,
                Forge: forgeReport.orNull?.asFile,
                Fabric: fabricReport.orNull?.asFile
        ]
        List<String> missing = reports.findAll { name, file -> file == null || !file.isFile() }.keySet().toList()
        if (!missing.isEmpty()) throw new GradleException("Missing Paper run reports: ${missing}; set -PpaperReference, -PpaperForge and -PpaperFabric")
        Map<String, Map<String, String>> parsed = [:]
        for (Map.Entry<String, File> entry : reports.entrySet()) {
            parsed.put(entry.getKey(), ComparePaperRuns.readReport(entry.getValue()))
        }
        List<String> identities = parsed.values().collectMany { it.keySet() }.unique().sort()
        for (String identity : identities) {
            Map<String, String> seen = parsed.collectEntries { name, records -> [(name): records.get(identity)] }
            List<String> absent = seen.findAll { name, value -> value == null }.keySet().toList()
            if (!absent.isEmpty()) throw new GradleException("First Paper run divergence at ${identity}: missing from ${absent}")
            String baseline = seen.get('Paper196')
            String different = seen.find { name, value -> value != baseline }?.key
            if (different != null) throw new GradleException("First Paper run divergence at ${identity}: ${different} differs from Paper196\nPaper196: ${baseline}\n${different}: ${seen.get(different)}")
        }
    }

    private static Map<String, String> readReport(File report) {
        Map<String, String> records = [:]
        report.eachLine('UTF-8') { String line, int lineNumber ->
            if (!line.trim()) return
            Object parsed
            try { parsed = new JsonSlurper().parseText(line) }
            catch (Exception error) { throw new GradleException("Invalid JSON in ${report}:${lineNumber}: ${error.message}", error) }
            if (!(parsed instanceof Map) || !(parsed.scenario instanceof String)
                    || !(parsed.id instanceof String) || !(parsed.step instanceof String)) {
                throw new GradleException("Report record requires string scenario, id and step in ${report}:${lineNumber}")
            }
            String identity = "${parsed.scenario}/${parsed.id}/${parsed.step}"
            if (records.containsKey(identity)) throw new GradleException("Duplicate Paper run record ${identity} in ${report}:${lineNumber}")
            records[identity] = JsonOutput.toJson(ComparePaperRuns.normalize(parsed))
        }
        if (records.isEmpty()) throw new GradleException("No Paper run records in ${report}")
        records
    }

    private static Object normalize(Object value) {
        if (value instanceof Map) {
            return value.findAll { key, ignored -> !IGNORED_KEYS.contains(key.toString()) }
                    .collectEntries { key, nested -> [(key.toString()): ComparePaperRuns.normalize(nested)] }
                    .sort { left, right -> left.key <=> right.key }
        }
        if (value instanceof List) return value.collect { ComparePaperRuns.normalize(it) }
        if (value instanceof String) return UUID_PATTERN.matcher(value).replaceAll('<UUID>')
        value
    }
}
