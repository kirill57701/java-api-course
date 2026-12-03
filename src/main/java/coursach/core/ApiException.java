package coursach.core;

import java.io.IOException;

public class ApiException extends IOException {
    public ApiException(String m) {
        super(m);
    }
}
