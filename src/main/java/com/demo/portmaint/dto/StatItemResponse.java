package com.demo.portmaint.dto;

public class StatItemResponse {

    private final String label;
    private final long value;

    public StatItemResponse(String label, long value) {
        this.label = label;
        this.value = value;
    }

    public String getLabel() {
        return label;
    }

    public long getValue() {
        return value;
    }
}
