package fixture.probe;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

final class StartupLog {
    private static final String SCENARIO = "paper-native-probe-v1";
    private static final String PROPERTY_PREFIX = "paperprobe.lifecycle.";
    private static final String RUN_ID =
            ProcessHandle.current().pid()
                    + "-"
                    + ManagementFactory.getRuntimeMXBean().getStartTime();
    private static final Path FILE =
            Path.of("plugins", "PaperProbe", "observations-" + RUN_ID + ".jsonl");

    private StartupLog() {}

    static Path reportPath() {
        return FILE;
    }

    static void record(String phase) {
        int count = increment("PaperProbe", phase);
        boolean ordered =
                switch (phase) {
                    case "classloader" -> true;
                    case "bootstrap" ->
                            count("PaperBase", "bootstrap") == 1
                                    && count("PaperProbe", "classloader") == 1;
                    case "createPlugin" -> count("PaperProbe", "bootstrap") == 1;
                    case "onLoad" -> count("PaperProbe", "createPlugin") == 1;
                    case "onEnable" -> count("PaperProbe", "onLoad") == 1;
                    case "onDisable" -> count("PaperProbe", "onEnable") == 1;
                    default -> false;
                };
        append("PaperProbe", phase, "count=" + count + ";ordered=" + ordered);
        System.out.println("PAPER_PROBE PaperProbe " + phase);
        if (count != 1 || !ordered) {
            throw new IllegalStateException(
                    "Invalid PaperProbe lifecycle phase: "
                            + phase
                            + " count="
                            + count
                            + " ordered="
                            + ordered);
        }
    }

    private static int count(String plugin, String phase) {
        return Integer.parseInt(System.getProperty(PROPERTY_PREFIX + plugin + "." + phase, "0"));
    }

    private static int increment(String plugin, String phase) {
        int next = count(plugin, phase) + 1;
        System.setProperty(PROPERTY_PREFIX + plugin + "." + phase, Integer.toString(next));
        return next;
    }

    private static void append(String plugin, String phase, String observed) {
        appendRecord("startup." + plugin + "." + phase, "lifecycle", "phase", observed);
    }

    static void assertObserved(String scenarioId, String input, String observed, boolean passed) {
        appendRecord("assertion." + scenarioId + ".observed", scenarioId, input, observed);
        appendRecord(
                "assertion." + scenarioId + ".result",
                scenarioId,
                "assertion",
                Boolean.toString(passed));
        if (!passed)
            throw new IllegalStateException(
                    "PAPER_PROBE_ASSERTION_FAILED scenario="
                            + scenarioId
                            + " input="
                            + input
                            + " observed="
                            + observed);
    }

    private static void appendRecord(String step, String id, String input, String observed) {
        String line =
                "{\"scenario\":\""
                        + escape(SCENARIO)
                        + "\",\"step\":\""
                        + escape(step)
                        + "\",\"id\":\""
                        + escape(id)
                        + "\",\"input\":\""
                        + escape(input)
                        + "\",\"observed\":\""
                        + escape(observed)
                        + "\"}"
                        + System.lineSeparator();
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(
                    FILE,
                    line,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE,
                    StandardOpenOption.APPEND);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot write lifecycle observation", exception);
        }
    }

    private static String escape(String value) {
        StringBuilder escaped = new StringBuilder(value.length());
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            switch (character) {
                case '\\' -> escaped.append("\\\\");
                case '"' -> escaped.append("\\\"");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (character < 0x20) escaped.append(String.format("\\u%04x", (int) character));
                    else escaped.append(character);
                }
            }
        }
        return escaped.toString();
    }
}
