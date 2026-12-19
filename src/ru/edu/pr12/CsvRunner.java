package ru.edu.pr12;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Чтение CSV (type;recipient;message) и отправка каждой строки через NotificationService.
 * Пробелы вокруг полей не допускаются; строки, начинающиеся с «#», – комментарии.
 */
public class CsvRunner {

    public record Result(int sent, int rejected, int malformed, int fallbacks) { }

    private final NotificationService service;
    private final PrintStream out;

    public CsvRunner(NotificationService service, PrintStream out) {
        this.service = service;
        this.out = out;
    }

    public Result run(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        int sent = 0, rejected = 0, malformed = 0, fallbacks = 0;
        boolean headerSkipped = false;

        for (int i = 0; i < lines.size(); i++) {
            int lineNo = i + 1;
            String line = lines.get(i);
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (!headerSkipped) {
                headerSkipped = true;
                if (line.equals("type;recipient;message")) {
                    continue;
                }
            }
            String[] f = line.split(";", -1);
            if (f.length != 3) {
                out.printf("line %d: MALFORMED (expected 3 fields, got %d)%n", lineNo, f.length);
                malformed++;
                continue;
            }
            if (!f[0].equals(f[0].trim()) || !f[1].equals(f[1].trim()) || !f[2].equals(f[2].trim())) {
                out.printf("line %d: MALFORMED (spaces around fields are not allowed)%n", lineNo);
                malformed++;
                continue;
            }
            ChannelType type;
            try {
                type = ChannelType.valueOf(f[0]);
            } catch (IllegalArgumentException e) {
                out.printf("line %d: MALFORMED (unknown channel type '%s')%n", lineNo, f[0]);
                malformed++;
                continue;
            }
            NotificationResult res = service.notify(new NotificationRequest(type, f[1], f[2]));
            if (res.details().contains(NotificationService.FALLBACK_MARK)) {
                fallbacks++;
            }
            if (res.success()) {
                sent++;
                out.printf("line %d: OK    %s %s -> %s%n", lineNo, type, f[1], res.details());
            } else {
                rejected++;
                out.printf("line %d: FAIL  %s '%s' -> %s%n", lineNo, type, f[1], res.details());
            }
        }
        out.printf("Sent: %d, rejected: %d, malformed: %d, fallbacks: %d%n", sent, rejected, malformed, fallbacks);
        return new Result(sent, rejected, malformed, fallbacks);
    }
}
