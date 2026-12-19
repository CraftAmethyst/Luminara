package fixture.base;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

final class StartupLog {
    private StartupLog() {}

    static void recordBootstrap() {
        String key = "paperprobe.lifecycle.PaperBase.bootstrap";
        int count = Integer.parseInt(System.getProperty(key, "0")) + 1;
        System.setProperty(key, Integer.toString(count));
        String runId =
                ProcessHandle.current().pid()
                        + "-"
                        + ManagementFactory.getRuntimeMXBean().getStartTime();
        Path file = Path.of("plugins", "PaperProbe", "observations-" + runId + ".jsonl");
        String line =
                "{\"scenario\":\"paper-native-probe-v1\",\"step\":\"startup.PaperBase.bootstrap\","
                        + "\"id\":\"lifecycle\",\"input\":\"phase\",\"observed\":\"bootstrap;count="
                        + count
                        + "\"}"
                        + System.lineSeparator();
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(
                    file,
                    line,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE,
                    StandardOpenOption.APPEND);
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Cannot write PaperBase bootstrap observation", exception);
        }
        System.out.println("PAPER_PROBE PaperBase bootstrap");
        if (count != 1)
            throw new IllegalStateException("PaperBase bootstrap ran more than once: " + count);
    }
}
