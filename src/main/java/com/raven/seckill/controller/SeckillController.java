package com.raven.seckill.controller;

import com.raven.seckill.domain.SeckillRequest;
import com.raven.seckill.domain.SeckillResult;
import com.raven.seckill.service.SeckillService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/seckill")
public class SeckillController {

    private final SeckillService seckillService;

    public SeckillController(SeckillService seckillService) {
        this.seckillService = seckillService;
    }

    @PostMapping("/{activityId}/request")
    public SeckillResult request(@PathVariable Long activityId, @Valid @RequestBody SeckillRequest request) {
        return seckillService.request(activityId, request);
    }

    @GetMapping("/{activityId}/result")
    public SeckillResult queryResult(@PathVariable Long activityId, @RequestParam Long userId) {
        return seckillService.queryResult(activityId, userId);
    }
}
