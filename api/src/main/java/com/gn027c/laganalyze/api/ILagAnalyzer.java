package com.gn027c.laganalyze.api;

import java.util.concurrent.CompletableFuture;

/**
 * Interface cho các trình phân tích.
 */
public interface ILagAnalyzer {

    /** Tên của trình phân tích */
    String getName();

    /** Thực hiện phân tích */
    CompletableFuture<AnalysisResult> analyze();

    /** Loại lag mà trình phân tích này đảm nhận */
    LagType getTargetType();
}
