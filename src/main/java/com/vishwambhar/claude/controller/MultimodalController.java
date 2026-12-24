package com.vishwambhar.claude.controller;

import com.vishwambhar.claude.dto.MultimodalResponse;
import com.vishwambhar.claude.service.MultimodalService;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/claude/multimodal")
public class MultimodalController {

    private final MultimodalService multimodalService;

    public MultimodalController(
            MultimodalService multimodalService) {

        this.multimodalService = multimodalService;
    }

    @PostMapping(
            value = "/image",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public MultimodalResponse analyzeImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam("prompt") String prompt) {

        return multimodalService.analyzeImage(file, prompt);
    }

    @PostMapping(
            value = "/pdf",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public MultimodalResponse analyzePdf(
            @RequestParam("file") MultipartFile file,
            @RequestParam("prompt") String prompt) {

        return multimodalService.analyzePdf(file, prompt);
    }
}