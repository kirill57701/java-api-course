package coursach.core;

import java.io.IOException;

public class ApiExcept extends IOException {
    private static final long serialVersionUID = 1L;

    public ApiExcept(String m) {
        super(m);
    }
}
