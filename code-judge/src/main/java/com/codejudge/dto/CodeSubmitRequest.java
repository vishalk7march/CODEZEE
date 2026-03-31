package com.codejudge.dto;

import lombok.*;




@Data
@NoArgsConstructor
@AllArgsConstructor
public class CodeSubmitRequest {
    private Long problemId;
    private String code;
    private String language;   // java | python | cpp
    private String username;
    private boolean runOnly;   // true = run sample tests only, false = full submit
}
