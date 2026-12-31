package com.realburn2.real2.controller;

import com.realburn2.real2.dto.AnalyzeRequest;
import com.realburn2.real2.dto.DailyLogResponse;
import com.realburn2.real2.dto.TrendResponse;
import com.realburn2.real2.service.BurnoutService;
import com.realburn2.real2.service.TrendService;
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
    private final TrendService trendService;

    @PostMapping("/analyze")
    public DailyLogResponse analyze(@Valid @RequestBody AnalyzeRequest request, Principal principal) {
        return burnoutService.analyze(principal.getName(), request);
    }

    @PostMapping("/{id}/recommend")
    public DailyLogResponse recommendAgain(@PathVariable Long id, Principal principal) {
        return burnoutService.recommendAgain(principal.getName(), id);
    }

    @GetMapping("/trend")
    public TrendResponse getTrend(Principal principal) {
        return trendService.getTrend(principal.getName());
    }

    @GetMapping("/history")
    public List<DailyLogResponse> getHistory(Principal principal) {
        return burnoutService.getHistory(principal.getName());
    }
}
