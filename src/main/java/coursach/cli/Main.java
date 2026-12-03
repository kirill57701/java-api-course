
package coursach.cli;

import coursach.config.AppFactory;
import coursach.core.DataRecord;
import coursach.storage.Storage;

import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import coursach.core.ApiException;

public class Main {
    private static final Logger LOGGER =
            Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {
        try {
            run(args);
        } catch (IllegalArgumentException e) {
            LOGGER.log(Level.WARNING, "Неверные аргументы", e);
            System.exit(1);
        } catch (HttpTimeoutException e) {
            LOGGER.log(Level.SEVERE, "Превышено время ожидания API", e);
            System.exit(1);
        } catch (ApiException e) {
            LOGGER.log(Level.SEVERE, "Ошибка внешнего API", e);
            System.exit(1);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Ошибка HTTP или файла", e);
            System.exit(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.log(Level.SEVERE, "Запрос прерван", e);
            System.exit(1);
        }
    }

    private static void run(String[] args)
            throws IOException, InterruptedException {

        if (args.length == 0) {
            help();
            return;
        }

        switch (args[0]) {
            case "collect" -> {
                if (args.length < 4 || args.length > 5 ||
                        (!args[3].equals("new") && !args[3].equals("append"))) {
                    help();
                    throw new IllegalArgumentException("Неверная команда collect");
                }

                String format = args[2];
                Path path = Path.of(args.length == 5 ? args[4] : "data." + format);
                Storage storage = AppFactory.storage(format, path);
                List<String> names = Arrays.asList(args[1].split(","));

                List<DataRecord> records = AppFactory.aggregator().collect(names);
                storage.save(records, args[3].equals("append"));

                LOGGER.info("Сохранено записей: " + records.size() + ". Файл: " + path);
            }

            case "read" -> {
                if (args.length < 2 || args.length > 4) {
                    help();
                    throw new IllegalArgumentException("Неверная команда read");
                }

                String format = args[1];
                String source = args.length >= 3 ? args[2] : "all";
                Path path = Path.of(args.length == 4 ? args[3] : "data." + format);
                Storage storage = AppFactory.storage(format, path);

                for (DataRecord record : storage.load()) {
                    if (source.equals("all") || record.source().equals(source)) {
                        LOGGER.info(record.toString());
                    }
                }
            }

            default -> {
                help();
                throw new IllegalArgumentException("Неизвестная команда: " + args[0]);
            }
        }
    }

    private static void help() {
        System.out.println("""
                Команды:
                  collect <weather,jokes,books> <json|csv> <new|append> [файл]
                  read <json|csv> [all|weather|jokes|books] [файл]""");
    }
}
