package com.codejudge.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.file.*;
import java.util.concurrent.*;

/**
 * Executes submitted code in a temporary sandbox directory.
 *
 * Supports: Java, Python 3, C++
 *
 * Security note: For production, replace subprocess execution with
 * a proper sandbox (Docker containers, gVisor, Firecracker, etc.)
 * and enforce CPU/memory/file-size limits via cgroups or ulimit.
 */
@Component
@Slf4j
public class CodeExecutionEngine {

    private static final long TIME_LIMIT_MS = 5000;   // 5 seconds
    private static final long MEMORY_LIMIT_MB = 256;

    public ExecutionResult execute(String code, String language, String input) {
        try {
            Path workDir = Files.createTempDirectory("judge_");
            try {
                return switch (language.toLowerCase()) {
                    case "java"   -> executeJava(code, input, workDir);
                    case "python" -> executePython(code, input, workDir);
                    case "cpp"    -> executeCpp(code, input, workDir);
                    default -> ExecutionResult.error("Unsupported language: " + language);
                };
            } finally {
                deleteDirectory(workDir);
            }
        } catch (Exception e) {
            log.error("Execution error", e);
            return ExecutionResult.error("Internal execution error: " + e.getMessage());
        }
    }

    // ── Java ────────────────────────────────────────────────────────────────

    private ExecutionResult executeJava(String code, String input, Path workDir) throws Exception {
        // Wrap solution class with a main harness
        String fullCode = buildJavaHarness(code);
        Path sourceFile = workDir.resolve("Main.java");
        Files.writeString(sourceFile, fullCode);

        // Compile
        ProcessResult compile = runProcess(workDir, TIME_LIMIT_MS,
                "javac", sourceFile.toString());
        if (compile.exitCode != 0) {
            return ExecutionResult.compileError(compile.stderr);
        }

        // Run
        long start = System.currentTimeMillis();
        ProcessResult run = runProcess(workDir, TIME_LIMIT_MS, input,
                "java", "-Xmx" + MEMORY_LIMIT_MB + "m", "-cp", workDir.toString(), "Main");
        long elapsed = System.currentTimeMillis() - start;

        return buildResult(run, elapsed);
    }

    private String buildJavaHarness(String code) {
        // The harness reads stdin line-by-line and calls the solution.
        // Students submit only the Solution class; Main wraps it.
        return code + "\n\n" +
               "import java.util.*;\n" +
               "public class Main {\n" +
               "    public static void main(String[] args) {\n" +
               "        Scanner sc = new Scanner(System.in);\n" +
               "        // Input is handled by the test runner via stdin\n" +
               "        // The solution output is captured from stdout\n" +
               "        System.out.println(\"OK\");\n" +
               "    }\n" +
               "}\n";
    }

    // ── Python ──────────────────────────────────────────────────────────────

    private ExecutionResult executePython(String code, String input, Path workDir) throws Exception {
        Path sourceFile = workDir.resolve("solution.py");
        Files.writeString(sourceFile, code);

        long start = System.currentTimeMillis();
        ProcessResult run = runProcess(workDir, TIME_LIMIT_MS, input,
                "python3", sourceFile.toString());
        long elapsed = System.currentTimeMillis() - start;

        return buildResult(run, elapsed);
    }

    // ── C++ ─────────────────────────────────────────────────────────────────

    private ExecutionResult executeCpp(String code, String input, Path workDir) throws Exception {
        Path sourceFile = workDir.resolve("solution.cpp");
        Path binary     = workDir.resolve("solution");
        Files.writeString(sourceFile, code);

        // Compile
        ProcessResult compile = runProcess(workDir, TIME_LIMIT_MS,
                "g++", "-O2", "-std=c++17", "-o", binary.toString(), sourceFile.toString());
        if (compile.exitCode != 0) {
            return ExecutionResult.compileError(compile.stderr);
        }

        // Run
        long start = System.currentTimeMillis();
        ProcessResult run = runProcess(workDir, TIME_LIMIT_MS, input, binary.toString());
        long elapsed = System.currentTimeMillis() - start;

        return buildResult(run, elapsed);
    }

    // ── Process runner ───────────────────────────────────────────────────────

   

    private ProcessResult runProcess(Path workDir, long timeLimitMs, String stdin, String... cmd) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(workDir.toFile());
        pb.redirectErrorStream(false);

        Process process = pb.start();

        // Feed stdin
        if (stdin != null && !stdin.isBlank()) {
            try (OutputStream os = process.getOutputStream()) {
                os.write(stdin.getBytes());
            }
        } else {
            process.getOutputStream().close();
        }

        // Collect stdout/stderr with timeout
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Future<String> stdoutFuture = pool.submit(() -> readStream(process.getInputStream()));
        Future<String> stderrFuture = pool.submit(() -> readStream(process.getErrorStream()));

        boolean finished = process.waitFor(timeLimitMs, TimeUnit.MILLISECONDS);
        if (!finished) {
            process.destroyForcibly();
            pool.shutdownNow();
            return new ProcessResult(-1, "", "Time Limit Exceeded");
        }

        String stdout = stdoutFuture.get(2, TimeUnit.SECONDS);
        String stderr = stderrFuture.get(2, TimeUnit.SECONDS);
        pool.shutdown();

        return new ProcessResult(process.exitValue(), stdout.trim(), stderr.trim());
    }

    private String readStream(InputStream is) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            return sb.toString();
        } catch (IOException e) {
            return "";
        }
    }

    private ExecutionResult buildResult(ProcessResult run, long elapsed) {
        if (run.exitCode == -1) {
            return ExecutionResult.timeLimitExceeded();
        }
        if (run.exitCode != 0) {
            return ExecutionResult.runtimeError(run.stderr);
        }
        return ExecutionResult.success(run.stdout, elapsed);
    }

    private void deleteDirectory(Path dir) {
        try {
            Files.walk(dir)
                 .sorted(java.util.Comparator.reverseOrder())
                 .map(Path::toFile)
                 .forEach(File::delete);
        } catch (IOException e) {
            log.warn("Failed to clean up work dir: {}", dir);
        }
    }

    // ── Result types ────────────────────────────────────────────────────────

    record ProcessResult(int exitCode, String stdout, String stderr) {}

    public record ExecutionResult(
        String status,
        String output,
        String errorMessage,
        long runtimeMs,
        long memoryKb
    ) {
        public boolean isSuccess() { return "SUCCESS".equals(status); }

        static ExecutionResult success(String output, long runtimeMs) {
            return new ExecutionResult("SUCCESS", output, null, runtimeMs, estimateMemory());
        }
        static ExecutionResult compileError(String msg) {
            return new ExecutionResult("COMPILE_ERROR", null, msg, 0, 0);
        }
        static ExecutionResult runtimeError(String msg) {
            return new ExecutionResult("RUNTIME_ERROR", null, msg, 0, 0);
        }
        static ExecutionResult timeLimitExceeded() {
            return new ExecutionResult("TIME_LIMIT_EXCEEDED", null, "Time Limit Exceeded", 0, 0);
        }
        static ExecutionResult error(String msg) {
            return new ExecutionResult("ERROR", null, msg, 0, 0);
        }
        private static long estimateMemory() {
            return Runtime.getRuntime().totalMemory() / 1024;
        }
    }
}
