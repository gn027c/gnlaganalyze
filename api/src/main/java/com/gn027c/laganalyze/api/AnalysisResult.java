package com.gn027c.laganalyze.api;

import java.util.Map;

/**
 * Kết quả phân tích cho một loại cụ thể.
 */
public interface AnalysisResult {

    /** Loại phân tích */
    LagType getType();

    /** Điểm số từ 0-100 (càng cao càng lag) */
    double getScore();

    /** Thông báo chi tiết */
    String getMessage();

    /** Các dữ liệu bổ sung (ví dụ: top chunks, top plugins) */
    Map<String, Object> getMetadata();
}
