package com.campania.ai.dto;

import java.util.List;

public record ChartData(String type, String title, List<String> labels, List<ChartDataset> datasets) {
}
