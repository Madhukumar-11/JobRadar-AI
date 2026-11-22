package com.madhu.jobintelligenceplatformspringboot.DTOs;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
public class ATSResponseDTO {
    private int score;
    private List<String> improvements;
}
