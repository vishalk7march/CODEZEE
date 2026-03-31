package com.codejudge.dto;
import lombok.*;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProblemDetailDto {
    private Long id;
    private String title;
    private String difficulty;
    private String description;
    private String constraints;
    private String examples;
    private String starterCode;
    private List<SampleTestCase> sampleTestCases;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class SampleTestCase {
        private String input;
        private String expectedOutput;
    }
}
