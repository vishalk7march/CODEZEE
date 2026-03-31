package com.codejudge.service;

import com.codejudge.dto.*;
import com.codejudge.model.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class JudgeService {

    private final CodeExecutionEngine engine;
    private final ProblemRepository problemRepo;
    private final TestCaseRepository testCaseRepo;
    private final SubmissionRepository submissionRepo;

    // ── Run against sample test cases only ──────────────────────────────────

    @Transactional
    public JudgeResponse runCode(CodeSubmitRequest request) {
        Problem problem = problemRepo.findById(request.getProblemId())
                .orElseThrow(() -> new IllegalArgumentException("Problem not found"));

        List<TestCase> sampleCases = testCaseRepo
                .findByProblemIdAndHidden(problem.getId(), false);

        return judge(request.getCode(), request.getLanguage(), sampleCases, false, null);
    }

    // ── Full submission: run all test cases, persist result ─────────────────

    @Transactional
    public JudgeResponse submit(CodeSubmitRequest request) {
        Problem problem = problemRepo.findById(request.getProblemId())
                .orElseThrow(() -> new IllegalArgumentException("Problem not found"));

        List<TestCase> allCases = testCaseRepo.findByProblemId(problem.getId());

        JudgeResponse response = judge(request.getCode(), request.getLanguage(), allCases, true, null);

        // Persist submission
        Submission submission = Submission.builder()
                .problem(problem)
                .username(request.getUsername() != null ? request.getUsername() : "anonymous")
                .code(request.getCode())
                .language(request.getLanguage())
                .status(mapStatus(response.getStatus()))
                .runtimeMs(response.getRuntimeMs())
                .memoryKb(response.getMemoryKb())
                .testsPassed(response.getTestsPassed())
                .totalTests(response.getTotalTests())
                .build();

        Submission saved = submissionRepo.save(submission);
        response.setSubmissionId(saved.getId());

        return response;
    }

    // ── Core judge loop ─────────────────────────────────────────────────────

    private JudgeResponse judge(String code, String language,
                                List<TestCase> cases, boolean includeHidden,
                                String username) {
        List<JudgeResponse.TestCaseResult> results = new ArrayList<>();
        int passed = 0;
        long totalRuntime = 0;
        long maxMemory = 0;

        for (int i = 0; i < cases.size(); i++) {
            TestCase tc = cases.get(i);
            CodeExecutionEngine.ExecutionResult execResult =
                    engine.execute(code, language, tc.getInput());

            boolean ok = false;
            String actualOutput = null;

            if (execResult.isSuccess()) {
                actualOutput = normalise(execResult.output());
                ok = actualOutput.equals(normalise(tc.getExpectedOutput()));
                totalRuntime += execResult.runtimeMs();
                maxMemory = Math.max(maxMemory, execResult.memoryKb());
            }

            if (!execResult.isSuccess() && "COMPILE_ERROR".equals(execResult.status())) {
                return JudgeResponse.builder()
                        .status("COMPILE_ERROR")
                        .compileError(execResult.errorMessage())
                        .testsPassed(0)
                        .totalTests(cases.size())
                        .results(Collections.emptyList())
                        .build();
            }

            if (passed == i) passed += ok ? 1 : 0; // stop counting after first failure

            results.add(JudgeResponse.TestCaseResult.builder()
                    .caseNumber(i + 1)
                    .input(tc.isHidden() ? "Hidden" : tc.getInput())
                    .expectedOutput(tc.isHidden() ? "Hidden" : tc.getExpectedOutput())
                    .actualOutput(tc.isHidden() && !ok ? "Wrong" : actualOutput)
                    .passed(ok)
                    .runtimeMs(execResult.runtimeMs())
                    .hidden(tc.isHidden())
                    .build());

            if (!ok) break; // short-circuit on first failure
        }

        boolean allPassed = results.stream().allMatch(r -> r.isPassed());
        long avgRuntime = cases.isEmpty() ? 0 : totalRuntime / Math.max(1, results.size());

        String status = allPassed ? "ACCEPTED" :
                results.stream().anyMatch(r -> !r.isPassed() && r.getActualOutput() == null)
                        ? "RUNTIME_ERROR" : "WRONG_ANSWER";

        return JudgeResponse.builder()
                .status(status)
                .testsPassed((int) results.stream().filter(r -> r.isPassed()).count())
                .totalTests(cases.size())
                .runtimeMs(avgRuntime)
                .memoryKb(maxMemory)
                .results(results)
                .build();
    }

    // ── Problem queries ──────────────────────────────────────────────────────

    public List<ProblemSummaryDto> getAllProblems(String username) {
        List<Long> solvedIds = username != null
                ? submissionRepo.findSolvedProblemIdsByUsername(username)
                : Collections.emptyList();

        return problemRepo.findAll().stream().map(p -> ProblemSummaryDto.builder()
                .id(p.getId())
                .title(p.getTitle())
                .difficulty(p.getDifficulty().name())
                .solved(solvedIds.contains(p.getId()))
                .acceptanceRate(60 + new Random(p.getId()).nextInt(35))
                .build()).collect(Collectors.toList());
    }

    public ProblemDetailDto getProblem(Long id, String language) {
        Problem p = problemRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Problem not found"));

        List<TestCase> samples = testCaseRepo.findByProblemIdAndHidden(id, false);

        String starter = switch (language != null ? language.toLowerCase() : "java") {
            case "python" -> p.getStarterCodePython();
            case "cpp"    -> p.getStarterCodeCpp();
            default       -> p.getStarterCodeJava();
        };

        return ProblemDetailDto.builder()
                .id(p.getId())
                .title(p.getTitle())
                .difficulty(p.getDifficulty().name())
                .description(p.getDescription())
                .constraints(p.getConstraints())
                .examples(p.getExamples())
                .starterCode(starter)
                .sampleTestCases(samples.stream().map(tc ->
                        new ProblemDetailDto.SampleTestCase(tc.getInput(), tc.getExpectedOutput()))
                        .collect(Collectors.toList()))
                .build();
    }

    public List<SubmissionDto> getSubmissions(String username) {
        return submissionRepo.findByUsernameOrderBySubmittedAtDesc(username)
                .stream().map(s -> SubmissionDto.builder()
                        .id(s.getId())
                        .problemTitle(s.getProblem().getTitle())
                        .status(s.getStatus().name())
                        .language(s.getLanguage())
                        .runtimeMs(s.getRuntimeMs())
                        .memoryKb(s.getMemoryKb())
                        .submittedAt(s.getSubmittedAt())
                        .build())
                .collect(Collectors.toList());
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private String normalise(String s) {
        if (s == null) return "";
        return s.trim().replaceAll("\\r\\n", "\n").replaceAll("\\s+$", "");
    }

    private Submission.Status mapStatus(String s) {
        return switch (s) {
            case "ACCEPTED"            -> Submission.Status.ACCEPTED;
            case "WRONG_ANSWER"        -> Submission.Status.WRONG_ANSWER;
            case "COMPILE_ERROR"       -> Submission.Status.COMPILE_ERROR;
            case "RUNTIME_ERROR"       -> Submission.Status.RUNTIME_ERROR;
            case "TIME_LIMIT_EXCEEDED" -> Submission.Status.TIME_LIMIT_EXCEEDED;
            default                    -> Submission.Status.PENDING;
        };
    }
}
