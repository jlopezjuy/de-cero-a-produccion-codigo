package com.example.agendasaas.web.rest;

import com.example.agendasaas.service.MyCompanyService;
import com.example.agendasaas.service.dto.BrandRequest;
import com.example.agendasaas.service.dto.MyCompanyDTO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for the company of the signed-in user. Any member reads it; only the owner changes the brand
 * (rule in {@code SecurityConfiguration}). The platform administrator still manages companies through /api/companies (RF4).
 */
@RestController
@RequestMapping("/api/my-company")
public class MyCompanyResource {

    private final MyCompanyService service;

    public MyCompanyResource(MyCompanyService service) {
        this.service = service;
    }

    /** {@code GET /api/my-company}: name, timezone and brand of the company of the token. */
    @GetMapping("")
    public MyCompanyDTO get() {
        return service.get();
    }

    /** {@code PUT /api/my-company/brand}: 200, or 400 when the colour is unreadable or the radius is out of range. */
    @PutMapping("/brand")
    public MyCompanyDTO updateBrand(@RequestBody BrandRequest request) {
        return service.updateBrand(request);
    }
}
