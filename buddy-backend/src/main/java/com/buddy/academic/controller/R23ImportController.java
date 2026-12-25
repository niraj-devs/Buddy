package com.buddy.academic.controller;

import com.buddy.academic.dto.r23.R23PreviewResponse;
import com.buddy.academic.service.R23ImportService;
import com.buddy.academic.service.R23ImportWriter;
import jakarta.validation.constraints.Positive;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/academic/r23")
@Validated
public class R23ImportController {
    private final R23ImportService service;
    private final R23ImportWriter writer;

    public R23ImportController(R23ImportService service, R23ImportWriter writer) {
        this.service = service;
        this.writer = writer;
    }

    @PostMapping(value="/preview", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public R23PreviewResponse preview(
            @RequestParam @Positive Long collegeId,
            @RequestPart("file") MultipartFile file) {
        return service.preview(collegeId, file);
    }

    @PostMapping(value="/import", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String,Object> importR23(
            @RequestParam @Positive Long collegeId,
            @RequestPart("file") MultipartFile file) {
        return writer.importR23(collegeId, file);
    }
}
