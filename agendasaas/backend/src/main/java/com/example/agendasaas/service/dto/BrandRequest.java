package com.example.agendasaas.service.dto;

/**
 * What an owner may change about their company: the brand. Null means "use the default".
 */
public record BrandRequest(String brandColor, Integer radiusPx) {}
