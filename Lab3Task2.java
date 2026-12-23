import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

public class Lab3Task2 {
    public static void main(String[] args) {
        BankAccount account;
        try {
            account = new BankAccount("Алексей", findSourceDirectory().resolve("history.txt"));
            account.loadHistory();
        } catch (IOException | URISyntaxException e) {
            System.err.println("Ошибка загрузки истории: " + e.getMessage());
            return;
        }

        if (account.isHistoryEmpty()) {
            account.deposit(1000);
            account.withdraw(250);
            account.printHistory();
        }

        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                System.out.print("""

                        1 - Пополнить счёт
                        2 - Снять средства
                        3 - Показать баланс
                        4 - Показать историю операций
                        5 - Сохранить историю в файл
                        6 - Загрузить историю из файла
                        0 - Выход
                        """);
                System.out.print("Выберите действие: ");

                if (!scanner.hasNextLine()) {
                    save(account);
                    return;
                }

                switch (scanner.nextLine().strip()) {
                    case "1" -> changeBalance(scanner, account, true);
                    case "2" -> changeBalance(scanner, account, false);
                    case "3" -> System.out.printf(Locale.ROOT, "Текущий баланс: %.2f%n", account.getBalance());
                    case "4" -> account.printHistory();
                    case "5" -> save(account);
                    case "6" -> {
                        try {
                            System.out.println(account.loadHistory()
                                    ? "История загружена." : "Файл истории ещё не создан.");
                        } catch (IOException e) {
                            System.err.println("Ошибка загрузки истории: " + e.getMessage());
                        }
                    }
                    case "0" -> {
                        if (save(account)) {
                            return;
                        }
                    }
                    default -> System.out.println("Выберите пункт меню от 0 до 6.");
                }
            }
        }
    }

    private static Path findSourceDirectory() throws IOException, URISyntaxException {
        // При обычной компиляции файл .class лежит рядом с исходником.
        Path location = Path.of(Lab3Task2.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path classDirectory = Files.isDirectory(location) ? location : location.getParent();
        if (Files.isRegularFile(classDirectory.resolve("Task2.java"))) {
            return classDirectory;
        }

        // VS Code может компилировать в отдельную папку и запускать из корня рабочей области.
        Path labPath = Path.of("1 семестр", "Объектно-ориентированное программирование", "Лабораторная работа №3");
        Path workingDirectory = Path.of("").toAbsolutePath();
        for (Path parent = workingDirectory; parent != null; parent = parent.getParent()) {
            Path candidate = parent.resolve(labPath);
            if (Files.isRegularFile(candidate.resolve("Lab3Task2.java"))) {
                return candidate;
            }
        }
        if (Files.isRegularFile(workingDirectory.resolve("Lab3Task2.java"))) {
            return workingDirectory;
        }
        throw new IOException("Не удалось найти папку с Lab3Task2.java.");
    }

    private static void changeBalance(Scanner scanner, BankAccount account, boolean deposit) {
        System.out.print("Введите сумму: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        try {
            double amount = Double.parseDouble(scanner.nextLine().strip().replace(',', '.'));
            if (deposit) {
                account.deposit(amount);
            } else {
                account.withdraw(amount);
            }
            System.out.printf(Locale.ROOT, "Текущий баланс: %.2f%n", account.getBalance());
        } catch (NumberFormatException e) {
            System.out.println("Введите число, например 250,50.");
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    private static boolean save(BankAccount account) {
        try {
            account.saveHistory();
            System.out.println("История сохранена.");
            return true;
        } catch (IOException e) {
            System.err.println("Ошибка сохранения истории: " + e.getMessage());
            return false;
        }
    }
}

class BankAccount {
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    private final String owner;
    private final Path historyFile;
    private List<String> operations = new ArrayList<>();
    private double balance;

    public BankAccount(String owner, Path historyFile) {
        this.owner = owner;
        this.historyFile = historyFile.toAbsolutePath();
    }

    public void deposit(double amount) {
        validateAmount(amount);
        double newBalance = balance + amount;
        if (!Double.isFinite(newBalance)) {
            throw new IllegalArgumentException("Пополнение превышает допустимый баланс.");
        }
        balance = newBalance;
        recordOperation("Пополнение", amount);
    }

    public void withdraw(double amount) {
        validateAmount(amount);
        if (amount > balance) {
            throw new IllegalArgumentException("Недостаточно средств.");
        }
        balance -= amount;
        recordOperation("Снятие", amount);
    }

    public double getBalance() {
        return balance;
    }

    public boolean isHistoryEmpty() {
        return operations.isEmpty();
    }

    public void printHistory() {
        System.out.println("История операций. Владелец: " + owner);
        if (operations.isEmpty()) {
            System.out.println("Операций пока нет.");
        }
        operations.forEach(System.out::println);
    }

    public void saveHistory() throws IOException {
        // Записываем файл целиком перед заменой предыдущей сохранённой истории.
        Path temporaryFile = Files.createTempFile(historyFile.getParent(), "history-", ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temporaryFile, StandardCharsets.UTF_8)) {
                // Первая строка хранит баланс, следующие строки содержат журнал операций.
                writer.write(Double.toString(balance));
                writer.newLine();
                for (String operation : operations) {
                    writer.write(operation);
                    writer.newLine();
                }
            }
            try {
                Files.move(temporaryFile, historyFile, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, historyFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    public boolean loadHistory() throws IOException {
        List<String> loadedOperations = new ArrayList<>();
        double loadedBalance = 0;
        try (BufferedReader reader = Files.newBufferedReader(historyFile, StandardCharsets.UTF_8)) {
            String firstLine = reader.readLine();
            if (firstLine != null) {
                try {
                    loadedBalance = Double.parseDouble(firstLine);
                } catch (NumberFormatException e) {
                    throw new IOException("Некорректный баланс в первой строке файла.", e);
                }
                if (!Double.isFinite(loadedBalance) || loadedBalance < 0) {
                    throw new IOException("Некорректный баланс в первой строке файла.");
                }
            }
            String operation;
            while ((operation = reader.readLine()) != null) {
                loadedOperations.add(operation);
            }
        } catch (NoSuchFileException e) {
            return false;
        }
        // Обновляем счёт после успешного чтения файла целиком.
        balance = loadedBalance;
        operations = loadedOperations;
        return true;
    }

    private static void validateAmount(double amount) {
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Сумма должна быть конечным числом больше нуля.");
        }
    }

    private void recordOperation(String type, double amount) {
        operations.add(String.format(Locale.ROOT, "%s | %s: %.2f | Баланс: %.2f",
                LocalDateTime.now().format(TIMESTAMP), type, amount, balance));
    }
}
