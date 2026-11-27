package com.madhu.jobintelligenceplatformspringboot.Service;

import com.madhu.jobintelligenceplatformspringboot.DTOs.ATSCheckDTO;
import com.madhu.jobintelligenceplatformspringboot.DTOs.ATSResponseDTO;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ATSService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    private static final Pattern PHONE_PATTERN = Pattern.compile("(\\+?\\d{1,3}[ -]?)?(\\d{10}|\\d{5}[ -]\\d{5})");
    private static final List<String> ACTION_VERBS = List.of("developed", "built", "designed",
                                                    "implemented", "created", "led", "managed", "optimized", "improved", "automated",
                                                    "deployed", "tested", "integrated", "analyzed", "delivered", "collaborated",
                                                    "reduced", "increased", "maintained", "configured");

    private static final Pattern METRIC_PATTERN
            = Pattern.compile("\\d+(\\.\\d+)?\\s?%|[₹$]\\s?\\d|\\b\\d+\\+?\\s(users|projects|apis|endpoints|students|customers|requests|records)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern REPEATED_WORD = Pattern.compile("\\b(\\w+)\\s+\\1\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern LOWERCASE_I = Pattern.compile("(?<![\\w.])i(?![\\w.'])");
    private static final List<String> MISSPELLINGS = List.of("recieve", "experiance",
                                                    "managment", "developement", "sucess", "langauge", "enviroment", "seperate", "definately", "acheivement",
                                                    "occured", "adress", "thier", "untill", "wierd", "goverment", "neccessary", "publically", "concious", "embarass",
                                                    "javascipt", "pyhton", "phython", "sofware", "softwere", "devlopment",
                                                    "aplication", "applicaton", "intergrated", "integreted", "implemeted",
                                                    "implimented", "algorithim", "algorithum", "databse", "framwork", "programing",
                                                    "analize", "anaylsis");


    private ATSCheckDTO check(String name, int points, boolean passed, String tip){
        return new ATSCheckDTO(name, points, passed, passed ? "" : tip);
    }

    private boolean hasHeading(String[] lines, String... keywords) {
        for (String line : lines) {
            String l = line.trim().toLowerCase();
            if (l.length() < 40) {
                for (String k : keywords) {
                    if (l.startsWith(k)) return true;
                }
            }
        }
        return false;
    }

    public ATSResponseDTO atsScore(String text) {
        String[] lines = text.split("\\R");
        String lower = text.toLowerCase();
        int words = text.trim().split("\\s+").length;
        List<ATSCheckDTO> checks = new ArrayList<>();
        List<String> improvements = new ArrayList<>();

        checks.add(check("Email", 5, EMAIL_PATTERN.matcher(text).find(), "Add a professional email address."));
        checks.add(check("Phone", 5, PHONE_PATTERN.matcher(text).find(), "Add your phone number."));
        checks.add(check("GitHub link", 3, lower.contains("github"), "Add your GitHub link."));
        checks.add(check("LinkedIn link", 3, lower.contains("linkedin"), "Add your LinkedIn link."));
        checks.add(check("Skills section", 8, hasHeading(lines, "skills", "competencies","technical skills"), "Add a skills section."));
        checks.add(check("Projects or Experience", 15, hasHeading(lines, "projects", "personal projects", "project experience","academic projects","experience","internship","work experience"), "Add a projects section or Add a experience section."));
        checks.add(check("Education", 8, hasHeading(lines, "education"), "Add an education section."));
        checks.add(check("Professional Summary", 2, hasHeading(lines, "professional summary","summary", "profile"), "Add a professional summary."));
        checks.add(check("Certifications", 1, hasHeading(lines, "certifications"), "Add your certifications."));
        checks.add(check("Achievements", 1, hasHeading(lines, "achievements"), "Add your achievements."));
        checks.add(check("Action verbs", 12, distinctActionVerbs(lower) >= 4, "Use at least 4 action verbs in your resume (e.g., 'Developed', 'Built', 'Designed')."));
        checks.add(check("File and Parseability", 12, words >= 250 && words <= 800, "Word count should be between 250 and 800."));
        checks.add(check("Writing issues", 8, writingIssues(text) <= 2, "Avoid repeated words, lowercase 'i', and common misspellings."));
        checks.add(check("Quantified results", 10, countMatches(METRIC_PATTERN, lower) >= 2, "Include quantified results in your resume " + "(e.g., 'Increased speed by 20%')."));
        checks.add(check(
                "ATS Formatting & Readability",
                7,
                isATSFriendly(text),
                "Use clear section headings, simple formatting, and readable text."
        ));
        int score = 0;
        for (ATSCheckDTO c : checks) {
            if (c.isPassed()) {
                score += c.getPoints();
            }else{
                improvements.add(c.getTip());
            }
        }
        return new ATSResponseDTO(score, improvements);
    }

    private int countMatches(Pattern p, String text) {
        int n = 0;
        Matcher m = p.matcher(text);
        while (m.find()) n++;
        return n;
    }

    private int distinctActionVerbs(String lower) {
        int n = 0;
        for (String v : ACTION_VERBS) {
            if (Pattern.compile("\\b" + v + "\\b").matcher(lower).find()) n++;
        }
        return n;
    }

    private int writingIssues(String text) {
        int issues = countMatches(REPEATED_WORD, text) + countMatches(LOWERCASE_I, text);
        String lower = text.toLowerCase();
        for (String w : MISSPELLINGS) {
            if (Pattern.compile("\\b" + w + "\\b").matcher(lower).find()) issues++;
        }
        return issues;
    }

    private boolean isATSFriendly(String text) {

        if (text == null || text.isBlank()) {
            return false;
        }

        String lower = text.toLowerCase();

        int score = 0;

        // 1. Check for standard section headings
        String[] headings = {
                "education",
                "skills",
                "projects",
                "experience",
                "certifications"
        };
        int headingCount = 0;

        for (String heading : headings) {
            if (lower.contains(heading)) {
                headingCount++;
            }
        }
        if (headingCount >= 3) {
            score++;
        }
        // 2. Check for readable text
        if (text.length() >= 500) {
            score++;
        }
        // 3. Check for excessive special characters
        long specialCharacters = text.chars()
                .filter(c -> !Character.isLetterOrDigit(c)
                        && !Character.isWhitespace(c)
                        && !".,@:/()%+-".contains(String.valueOf((char)c)))
                .count();

        double specialRatio =
                (double) specialCharacters / text.length();
        if (specialRatio <= 0.10) {
            score++;
        }
        // 4. Check for excessive consecutive spaces
        if (!text.matches("(?s).* {4,}.*")) {
            score++;
        }

        return score >= 3;
    }
}
