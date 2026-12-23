import java.io.BufferedReader;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Scanner;
import java.util.regex.Pattern;

public class Lab3Task1 {
    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            System.out.print("Введите путь к файлу (Enter - использовать sample.txt): ");
            String input = scanner.hasNextLine() ? scanner.nextLine().strip() : "";
            Path file;
            if (input.isEmpty()) {
                file = findSourceDirectory().resolve("sample.txt");
                createSample(file);
            } else {
                file = Path.of(input);
            }

            FileStatistics statistics = new FileStatistics(file);
            System.out.println("Файл: " + file);
            System.out.println("Количество строк: " + statistics.countLines());
            System.out.println("Количество слов: " + statistics.countWords());
            System.out.println("Количество символов: " + statistics.countCharacters());
        } catch (InvalidPathException e) {
            System.err.println("Некорректный путь: " + e.getInput());
        } catch (NoSuchFileException e) {
            System.err.println("Файл не найден: " + e.getFile());
        } catch (IOException | URISyntaxException e) {
            System.err.println("Ошибка работы с файлом: " + e.getMessage());
        }
    }

    private static Path findSourceDirectory() throws IOException, URISyntaxException {
        // При обычной компиляции файл .class лежит рядом с исходником.
        Path location = Path.of(Lab3Task1.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path classDirectory = Files.isDirectory(location) ? location : location.getParent();
        if (Files.isRegularFile(classDirectory.resolve("Task1.java"))) {
            return classDirectory;
        }

        // VS Code может компилировать в отдельную папку и запускать из корня рабочей области.
        Path labPath = Path.of("1 семестр", "Объектно-ориентированное программирование", "Лабораторная работа №3");
        Path workingDirectory = Path.of("").toAbsolutePath();
        for (Path parent = workingDirectory; parent != null; parent = parent.getParent()) {
            Path candidate = parent.resolve(labPath);
            if (Files.isRegularFile(candidate.resolve("Lab3Task1.java"))) {
                return candidate;
            }
        }
        if (Files.isRegularFile(workingDirectory.resolve("Lab3Task1.java"))) {
            return workingDirectory;
        }
        throw new IOException("Не удалось найти папку с Lab3Task1.java.");
    }

    private static void createSample(Path sample) throws IOException {
        try {
            Files.writeString(sample, """
                    Привет мир
                    Java reads files
                    """, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        } catch (FileAlreadyExistsException e) {
            // Существующий sample.txt можно использовать повторно.
        }
    }
}

class FileStatistics {
    private static final Pattern WORD = Pattern.compile("\\S+", Pattern.UNICODE_CHARACTER_CLASS);

    private final long lines;
    private final long words;
    private final long characters;

    public FileStatistics(Path file) throws IOException {
        long lineCount = 0;
        long wordCount = 0;
        long characterCount = 0;
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                lineCount++;
                // Считаем пробелы, исключаем переводы строк и учитываем каждый символ Unicode один раз.
                characterCount += line.codePointCount(0, line.length());
                // Словом считаем последовательность непробельных символов.
                wordCount += WORD.matcher(line).results().count();
            }
        }
        lines = lineCount;
        words = wordCount;
        characters = characterCount;
    }

    public long countLines() {
        return lines;
    }

    public long countWords() {
        return words;
    }

    public long countCharacters() {
        return characters;
    }
}
