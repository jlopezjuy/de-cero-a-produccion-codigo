package com.example.agendasaas.web.rest;

import com.example.agendasaas.service.CustomerSignupService;
import com.example.agendasaas.service.PublicCompanyService;
import com.example.agendasaas.service.dto.PublicCompanyDTO;
import com.example.agendasaas.service.dto.SignupRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The two calls a person can make before they have an account: see the company, and sign up in it. */
@RestController
@RequestMapping("/api/public/companies")
public class PublicCompanyResource {

    private final PublicCompanyService companies;
    private final CustomerSignupService signup;

    public PublicCompanyResource(PublicCompanyService companies, CustomerSignupService signup) {
        this.companies = companies;
        this.signup = signup;
    }

    /** {@code GET /api/public/companies/{slug}}: name, time zone and brand; 404 for an unknown or inactive company. */
    @GetMapping("/{slug}")
    public PublicCompanyDTO get(@PathVariable String slug) {
        return companies.bySlug(slug);
    }

    /** {@code POST /api/public/companies/{slug}/signup}: 201, 400 for a bad body or a taken login, 404 for an unknown company. */
    @PostMapping("/{slug}/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public void signUp(@PathVariable String slug, @Valid @RequestBody SignupRequest request) {
        signup.signUp(slug, request);
    }
}
