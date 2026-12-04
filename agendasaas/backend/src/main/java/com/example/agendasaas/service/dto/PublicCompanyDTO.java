package com.example.agendasaas.service.dto;

/** What anyone may know about a company before signing in: its name and how it looks. No ids. */
public record PublicCompanyDTO(String name, String slug, String timezone, String brandColor, Integer radiusPx) {}
