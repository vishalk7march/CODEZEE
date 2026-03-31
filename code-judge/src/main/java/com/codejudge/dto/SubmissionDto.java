package com.codejudge.dto;
import lombok.*;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubmissionDto {
    private Long id;
    private String problemTitle;
    private String status;
    private String language;
    private long runtimeMs;
    private long memoryKb;
    private LocalDateTime submittedAt;
}
