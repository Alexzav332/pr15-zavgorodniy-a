package ru.edu.pr12;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

/**
 * Точка входа.
 *   java ru.edu.pr12.Main data              – data-driven режим (data/sample.csv)
 *   java ru.edu.pr12.Main data email-down   – то же, но канал EMAIL «недоступен» (демонстрация резервного канала)
 *   java ru.edu.pr12.Main                   – интерактивный режим (путь вводится с клавиатуры)
 */
public class Main {

    /** Канал EMAIL с имитацией сбоя доставки (для демонстрации политики резервирования). */
    static class UnavailableEmailChannel extends EmailChannel {
        @Override
        public NotificationResult send(NotificationRequest r) {
            return new NotificationResult(false, "EMAIL gateway unavailable");
        }
    }

    public static void main(String[] args) throws IOException {
        boolean emailDown = args.length > 1 && args[1].equals("email-down");
        ChannelFactory factory = emailDown
                ? new ChannelFactory() {
                    @Override
                    public NotificationChannel get(ChannelType t) {
                        return t == ChannelType.EMAIL ? new UnavailableEmailChannel() : super.get(t);
                    }
                }
                : new ChannelFactory();
        CsvRunner runner = new CsvRunner(new NotificationService(factory), System.out);

        if (args.length > 0 && args[0].equals("data")) {
            runner.run(Path.of("data", "sample.csv"));
            return;
        }
        System.out.print("Введите путь к CSV-файлу: ");
        Scanner scanner = new Scanner(System.in);
        String line = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
        if (line.isEmpty()) {
            System.out.println("Путь не указан.");
            return;
        }
        Path path = Path.of(line);
        if (!Files.isReadable(path)) {
            System.out.println("Файл не найден или недоступен: " + path);
            return;
        }
        runner.run(path);
    }
}
