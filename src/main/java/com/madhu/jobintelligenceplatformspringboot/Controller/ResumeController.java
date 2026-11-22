package com.madhu.jobintelligenceplatformspringboot.Controller;

import com.madhu.jobintelligenceplatformspringboot.DTOs.ATSResponseDTO;
import com.madhu.jobintelligenceplatformspringboot.DTOs.JobMatchResponseDTO;
import com.madhu.jobintelligenceplatformspringboot.Service.JobMatchService;
import com.madhu.jobintelligenceplatformspringboot.Service.ResumeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/resume")
public class ResumeController {
    @Autowired
    ResumeService resumeService;

    @PostMapping("upload")
    public List<JobMatchResponseDTO> upload(@RequestParam("file") MultipartFile file) throws IOException {
        return resumeService.analyzeResume(file);
    }

    @PostMapping("/ats-score")
    public ATSResponseDTO atsScore(@RequestParam("file") MultipartFile file) throws IOException {
        return resumeService.checkATS(file);
    }

//    @GetMapping("/match")
//    public List<JobMatchResponseDTO> getMatchAlljobs(){
//        List<String> resumeSkills = List.of("Java","Spring Boot","MYSQL");
//        return jobMatchService.matchAlljobs(resumeSkills);
//    }
}
