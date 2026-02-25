package com.realburn2.real2.controller;

import com.realburn2.real2.entity.DailyLog;
import com.realburn2.real2.repository.DailyLogRepository;
import com.realburn2.real2.service.BurnoutService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/burnout")
@RequiredArgsConstructor
public class BurnoutController {

    private final DailyLogRepository repository;
    private final BurnoutService burnoutService;

    @PostMapping("/analyze")
    public DailyLog analyze(@RequestBody DailyLog log) {
        DailyLog analyzedLog = burnoutService.analyzeAndFill(log);
        return repository.save(analyzedLog);
    }

    @GetMapping("/history")
    public List<DailyLog> getHistory() {
        return repository.findAll();
    }
}