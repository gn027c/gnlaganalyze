package com.gn027c.laganalyze.core.scoring;

import com.gn027c.laganalyze.api.AnalysisResult;
import com.gn027c.laganalyze.api.LagType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Engine tính toán điểm số và tìm ra nguyên nhân gốc rễ.
 */
public class ScoringEngine {

    public double calculateGlobalScore(List<AnalysisResult> results) {
        if (results.isEmpty()) return 0;
        
        double totalScore = 0;
        for (AnalysisResult result : results) {
            totalScore += result.getScore();
        }
        
        return Math.min(100, totalScore / results.size());
    }

    public LagType findRootCause(List<AnalysisResult> results) {
        AnalysisResult highest = null;
        for (AnalysisResult result : results) {
            if (highest == null || result.getScore() > highest.getScore()) {
                highest = result;
            }
        }
        return highest != null ? highest.getType() : LagType.OTHER;
    }
}
