package com.vishwambhar.claude.controller;

import com.vishwambhar.claude.dto.BatchDtos.*;
import com.vishwambhar.claude.service.BatchService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/claude/batches")
public class BatchController {

    private final BatchService batchService;

    public BatchController(BatchService batchService) {
        this.batchService = batchService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public BatchStatusResponse create(
            @RequestBody BatchRequest request
    ) {
        return batchService.createBatch(request);
    }

    @GetMapping("/{batchId}")
    public BatchStatusResponse getStatus(
            @PathVariable String batchId
    ) {
        return batchService.getStatus(batchId);
    }

    @GetMapping("/{batchId}/results")
    public List<BatchItemResponse> getResults(
            @PathVariable String batchId
    ) {
        return batchService.getResults(batchId);
    }
}