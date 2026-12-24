package com.mom.manufacturing.persistence.supplier;

public record SupplierReceipt(long id, long tenantId, String supplierCode, String supplierName,
        String supplierStatus, String contactName, String contactPhone, String email, String address,
        int paymentTermsDays, String currencyCode, String remark) { }
