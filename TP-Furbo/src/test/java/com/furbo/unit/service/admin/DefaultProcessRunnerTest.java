package com.furbo.unit.service.admin;

import com.furbo.service.admin.DefaultProcessRunner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DefaultProcessRunnerTest {

    private DefaultProcessRunner processRunner;

    @BeforeEach
    void setUp() {
        processRunner = new DefaultProcessRunner();
    }

    @Test
    void isAlive_withNull_returnsFalse() {
        assertFalse(processRunner.isAlive(null));
    }

    @Test
    void destroy_withNull_doesNotThrow() {
        assertDoesNotThrow(() -> processRunner.destroy(null));
    }

    @Test
    void start_andDestroy_process() throws IOException, InterruptedException {
        List<String> cmd = System.getProperty("os.name").toLowerCase().contains("win")
                ? List.of("cmd.exe", "/c", "ping 127.0.0.1 -n 10")
                : List.of("sleep", "10");

        Process process = processRunner.start(cmd, Path.of("."));
        assertNotNull(process);
        assertTrue(processRunner.isAlive(process));

        processRunner.destroy(process);
        process.waitFor(3, java.util.concurrent.TimeUnit.SECONDS);
        assertFalse(processRunner.isAlive(process));
    }

    @Test
    void destroy_interrupted_setsInterruptFlag() throws Exception {
        Process mockProcess = mock(Process.class);
        when(mockProcess.isAlive()).thenReturn(true);
        when(mockProcess.waitFor(anyLong(), any())).thenThrow(new InterruptedException("Interrupted"));

        processRunner.destroy(mockProcess);
        assertTrue(Thread.currentThread().isInterrupted());
        Thread.interrupted(); // clear interrupted flag for other tests
    }
}
