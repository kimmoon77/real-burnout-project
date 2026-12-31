package com.realburn2.real2.controller;

import com.realburn2.real2.dto.AnalyzeRequest;
import com.realburn2.real2.dto.DailyLogResponse;
import com.realburn2.real2.service.BurnoutService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/burnout")
@RequiredArgsConstructor
public class BurnoutController {

    private final BurnoutService burnoutService;

    @PostMapping("/analyze")
    public DailyLogResponse analyze(@Valid @RequestBody AnalyzeRequest request, Principal principal) {
        return burnoutService.analyze(principal.getName(), request);
    }

    @GetMapping("/history")
    public List<DailyLogResponse> getHistory(Principal principal) {
        return burnoutService.getHistory(principal.getName());
    }
}
