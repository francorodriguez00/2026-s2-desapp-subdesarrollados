package com.furbo.service.admin;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public interface ProcessRunner {
    Process start(List<String> command, Path workDir) throws IOException;
    boolean isAlive(Process process);
    void destroy(Process process);
}
