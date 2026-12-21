
package coursach.cli;

import coursach.config.AppFactory;
import coursach.core.DataRecord;
import coursach.storage.Storage;

import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import coursach.core.ApiException;

public class Main {
    public static void main(String[] args) {
        try {
            run(args);
        } catch (IllegalArgumentException e) {
            System.err.println("Err args: " + e.getMessage());
            System.exit(1);
        } catch (HttpTimeoutException e) {
            System.err.println("api time err:" + e.getMessage());
            System.exit(1);
        } catch (ApiException e) {
            System.err.println("out api err: " + e.getMessage());
            System.exit(1);
        } catch (IOException e) {
            System.err.println("io err: " + e.getMessage());
            System.exit(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("req err: " + e.getMessage());
            System.exit(1);
        }
    }
    private static void run(String[] args) throws IOException, InterruptedException {
        if (args.length == 0) {
            return;
        }
        if (args[0].equals("collect")) {
            if (args.length < 4 || args.length > 5 || (!args[3].equals("new") && !args[3].equals("append"))) {
                throw new IllegalArgumentException("collect error");
            }
            String fmt = args[2];
            Path pth;
            if (args.length == 5) {
                pth = Path.of(args[4]);
            } else {
                pth = Path.of("data." + fmt);
            }
            Storage strg = AppFactory.storage(fmt, pth);
            List<String> nam = Arrays.asList(args[1].split(","));
            List<DataRecord> recs = AppFactory.aggregator().collect(nam);
            strg.save(recs, args[3].equals("append"));
        } else if (args[0].equals("read")) {
            if (args.length < 2 || args.length > 4) {
                throw new IllegalArgumentException("Неверная команда read");
            }
            String fmt = args[1];
            String src;
            if (args.length >= 3) {
                src = args[2];
            } else {
                src = "all";
            }
            Path pth;
            if (args.length == 4) {
                pth = Path.of(args[3]);
            } else {
                pth = Path.of("data." + fmt);
            }
            Storage strg = AppFactory.storage(fmt, pth);
            for (DataRecord rec : strg.load()) {
                if (src.equals("all") || rec.source().equals(src)) {
                    System.out.println(rec);
                }
            }
        } else {
            throw new IllegalArgumentException("command eror: " + args[0]);
        }
        System.out.println("end");
    }
}
