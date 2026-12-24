package com.mom.manufacturing.persistence.customer;

public record CustomerReceipt(long id,long tenantId,String customerCode,String customerName,String customerStatus,
        String region,int creditDays,String contactName,String contactPhone,String email,String address,String remark) { }
