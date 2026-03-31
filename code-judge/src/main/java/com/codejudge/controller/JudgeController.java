package com.codejudge.controller;

import com.codejudge.dto.*;
import com.codejudge.service.JudgeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class JudgeController {

    private final JudgeService judgeService;

    // ── Problems ─────────────────────────────────────────────────────────────

    /**
     * GET /api/problems?username=alice
     * Returns all problems with solved flag for the given user.
     */
    @GetMapping("/problems")
    public ResponseEntity<List<ProblemSummaryDto>> getProblems(
            @RequestParam(required = false) String username) {
        return ResponseEntity.ok(judgeService.getAllProblems(username));
    }

    /**
     * GET /api/problems/{id}?language=java
     * Returns full problem detail + starter code for selected language.
     */
    @GetMapping("/problems/{id}")
    public ResponseEntity<ProblemDetailDto> getProblem(
            @PathVariable Long id,
            @RequestParam(defaultValue = "java") String language) {
        return ResponseEntity.ok(judgeService.getProblem(id, language));
    }

    // ── Code execution ───────────────────────────────────────────────────────

    /**
     * POST /api/run
     * Runs code against sample (non-hidden) test cases only.
     */
    @PostMapping("/run")
    public ResponseEntity<JudgeResponse> runCode(@RequestBody @Valid CodeSubmitRequest request) {
        request.setRunOnly(true);
        return ResponseEntity.ok(judgeService.runCode(request));
    }

    /**
     * POST /api/submit
     * Runs code against all test cases (including hidden) and saves the submission.
     */
    @PostMapping("/submit")
    public ResponseEntity<JudgeResponse> submit(@RequestBody @Valid CodeSubmitRequest request) {
        request.setRunOnly(false);
        return ResponseEntity.ok(judgeService.submit(request));
    }

    // ── Submissions ──────────────────────────────────────────────────────────

    /**
     * GET /api/submissions?username=alice
     * Returns submission history for a user.
     */
    @GetMapping("/submissions")
    public ResponseEntity<List<SubmissionDto>> getSubmissions(
            @RequestParam String username) {
        return ResponseEntity.ok(judgeService.getSubmissions(username));
    }

    // ── Health check ─────────────────────────────────────────────────────────

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Judge0 is running!");
    }
}
