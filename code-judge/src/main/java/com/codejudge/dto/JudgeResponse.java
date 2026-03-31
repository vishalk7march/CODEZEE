package com.codejudge.dto;
import lombok.*;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JudgeResponse {
    private String status;          // ACCEPTED | WRONG_ANSWER | COMPILE_ERROR | etc.
    private int testsPassed;
    private int totalTests;
    private long runtimeMs;
    private long memoryKb;
    private String compileError;
    private List<TestCaseResult> results;
    private Long submissionId;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TestCaseResult {
        private int caseNumber;
        private String input;
        private String expectedOutput;
        private String actualOutput;
        private boolean passed;
        private long runtimeMs;
        private boolean hidden;
    }
}
