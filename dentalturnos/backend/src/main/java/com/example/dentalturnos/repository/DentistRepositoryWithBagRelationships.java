package com.example.dentalturnos.repository;

import com.example.dentalturnos.domain.Dentist;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;

public interface DentistRepositoryWithBagRelationships {
    Optional<Dentist> fetchBagRelationships(Optional<Dentist> dentist);

    List<Dentist> fetchBagRelationships(List<Dentist> dentists);

    Page<Dentist> fetchBagRelationships(Page<Dentist> dentists);
}
