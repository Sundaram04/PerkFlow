package com.perkflow.customer.dto;

import java.util.List;

public record CustomerPageResponse(
        List<CustomerResponse> content,
        int currentPage,
        int pageSize,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last) {
}
