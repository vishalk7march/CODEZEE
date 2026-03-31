package com.codejudge.dto;
import lombok.*;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProblemSummaryDto {
    private Long id;
    private String title;
    private String difficulty;
    private boolean solved;
    private int acceptanceRate;
}
