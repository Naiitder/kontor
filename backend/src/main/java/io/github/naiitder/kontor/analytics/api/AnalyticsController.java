package io.github.naiitder.kontor.analytics.api;


import io.github.naiitder.kontor.analytics.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Tag(name = "Analytics", description = "Bank-wide metrics and ledger integrity checks")
@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private static final Duration DEFAULT_PERIOD = Duration.ofDays(30);

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService){
        this.analyticsService = analyticsService;
    }

    @Operation(summary = "Overview KPIs and ledger health")
    @GetMapping("/overview")
    public OverviewResponse overview(){
        return OverviewResponse.from(analyticsService.overview());
    }

    @Operation(summary = "Operation volume over time")
    @GetMapping("/volume")
    public List<VolumePoint> volume(
            @RequestParam(defaultValue = "DAY")Granularity granularity,
            @RequestParam(required = false)Instant from,
            @RequestParam(required = false)Instant to
            ){
        Instant effectiveTo = (to != null) ? to : Instant.now();
        Instant effectiveFrom = (from != null) ? from : effectiveTo.minus(DEFAULT_PERIOD);
        return analyticsService.volume(granularity,effectiveFrom,effectiveTo);
    }

    @Operation(summary = "Accounts with the highest volume")
    @GetMapping("/top-accounts")
    public List<TopAccount> topAccounts(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "5") @Min(1) @Max(50) int limit
    ){
        Instant effectiveTo = (to != null) ? to : Instant.now();
        Instant effectiveFrom = (from != null) ? from : effectiveTo.minus(DEFAULT_PERIOD);
        return analyticsService.topAccounts(effectiveFrom,effectiveTo,limit);
    }

    @Operation(summary = "Accounts whose cached balance differs from the ledger")
    @GetMapping("/out-of-sync")
    public List<OutOfSyncAccount> outOfSyncAccounts(){
        return analyticsService.outOfSyncAccounts();
    }
}
