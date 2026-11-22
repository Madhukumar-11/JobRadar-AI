package com.madhu.jobintelligenceplatformspringboot.DTOs;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class ATSCheckDTO {
    private String name;
    private int points;
    private boolean passed;
    private String tip;
}
