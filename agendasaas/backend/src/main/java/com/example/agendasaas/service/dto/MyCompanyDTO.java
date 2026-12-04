package com.example.agendasaas.service.dto;

/**
 * The company of the signed-in user, with the brand always filled (default colour and radius when none was chosen).
 */
public record MyCompanyDTO(Long id, String name, String slug, String timezone, String brandColor, Integer radiusPx) {}
