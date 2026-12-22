package coursach.polling;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.util.List;
import java.util.Map;

@ConfigurationProperties("polling")
public record Settings(int n, int t, String path, String format, String mode,
                       Map<String, List<Map<String, String>>> sources) {

    public record Request(Integer n, Integer t, String format, String mode,
                          Map<String, List<Map<String, String>>> sources) {}

    public Settings apply(Request req) {
        if (req == null) return this;
        return new Settings(
                req.n() == null ? n : req.n(),
                req.t() == null ? t : req.t(),
                path,
                req.format() == null ? format : req.format(),
                req.mode() == null ? mode : req.mode(),
                req.sources() == null ? sources : req.sources());
    }
}
