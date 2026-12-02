package com.furbo.service.admin;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

@Component
public class DefaultProcessRunner implements ProcessRunner {

    @Override
    public Process start(List<String> command, Path workDir) throws IOException {
        ProcessBuilder pb = new ProcessBuilder(command);
        if (workDir != null) {
            pb.directory(workDir.toFile());
        }
        pb.redirectErrorStream(true);
        return pb.start();
    }

    @Override
    public boolean isAlive(Process process) {
        return process != null && process.isAlive();
    }

    @Override
    public void destroy(Process process) {
        if (process != null && process.isAlive()) {
            try {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly();
                process.waitFor(2, java.util.concurrent.TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                // ignore
            }
        }
    }
}
