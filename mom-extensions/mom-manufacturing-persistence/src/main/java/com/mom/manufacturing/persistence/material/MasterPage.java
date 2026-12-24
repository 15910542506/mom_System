package com.mom.manufacturing.persistence.material;

import java.util.List;

public record MasterPage<T>(List<T> records, long total, int pageNum, int pageSize) {
    public MasterPage {
        records = List.copyOf(records);
    }
}
