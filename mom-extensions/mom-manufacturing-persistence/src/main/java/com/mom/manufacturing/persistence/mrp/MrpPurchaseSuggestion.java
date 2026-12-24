package com.mom.manufacturing.persistence.mrp;
import java.math.BigDecimal;
import java.time.LocalDate;
public record MrpPurchaseSuggestion(String materialCode,String unit,BigDecimal suggestedQuantity,LocalDate requiredDate) { }
