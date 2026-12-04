package com.example.agendasaas.service;

import com.example.agendasaas.domain.Company;
import com.example.agendasaas.domain.Customer;
import com.example.agendasaas.domain.Membership;
import com.example.agendasaas.domain.User;
import com.example.agendasaas.domain.enumeration.MemberRole;
import com.example.agendasaas.repository.AuthorityRepository;
import com.example.agendasaas.repository.CustomerRepository;
import com.example.agendasaas.repository.MembershipRepository;
import com.example.agendasaas.repository.UserRepository;
import com.example.agendasaas.security.AuthoritiesConstants;
import com.example.agendasaas.service.dto.SignupRequest;
import jakarta.persistence.EntityManager;
import java.util.HashSet;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creates the three rows of a new customer in one transaction: account, membership and customer. */
@Service
@Transactional
public class CustomerAccountCreator {

    private final UserRepository users;
    private final AuthorityRepository authorities;
    private final MembershipRepository memberships;
    private final CustomerRepository customers;
    private final PasswordEncoder encoder;
    private final EntityManager em;

    public CustomerAccountCreator(
        UserRepository users,
        AuthorityRepository authorities,
        MembershipRepository memberships,
        CustomerRepository customers,
        PasswordEncoder encoder,
        EntityManager em
    ) {
        this.users = users;
        this.authorities = authorities;
        this.memberships = memberships;
        this.customers = customers;
        this.encoder = encoder;
        this.em = em;
    }

    public void create(Long companyId, SignupRequest request) {
        String login = request.login().toLowerCase();
        String email = request.email().toLowerCase();
        if (users.findOneByLogin(login).isPresent()) {
            throw new UsernameAlreadyUsedException();
        }
        if (users.findOneByEmailIgnoreCase(email).isPresent()) {
            throw new EmailAlreadyUsedException();
        }
        User user = new User();
        user.setLogin(login);
        user.setEmail(email);
        user.setFirstName(request.fullName());
        user.setPassword(encoder.encode(request.password()));
        user.setLangKey("es");
        // MVP: no e-mail verification for customers. The README says so.
        user.setActivated(true);
        user.setAuthorities(new HashSet<>());
        authorities.findById(AuthoritiesConstants.USER).ifPresent(user.getAuthorities()::add);
        users.save(user);

        Company company = em.getReference(Company.class, companyId);
        memberships.save(new Membership().role(MemberRole.CUSTOMER).active(true).company(company).user(user));
        customers.save(new Customer().fullName(request.fullName()).email(email).phone(request.phone()).company(company).user(user));
    }
}
