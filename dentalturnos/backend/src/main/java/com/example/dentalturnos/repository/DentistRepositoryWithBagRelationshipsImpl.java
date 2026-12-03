package com.example.dentalturnos.repository;

import com.example.dentalturnos.domain.Dentist;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

/**
 * Utility repository to load bag relationships based on https://vladmihalcea.com/hibernate-multiplebagfetchexception/
 */
public class DentistRepositoryWithBagRelationshipsImpl implements DentistRepositoryWithBagRelationships {

    private static final String ID_PARAMETER = "id";
    private static final String DENTISTS_PARAMETER = "dentists";

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Optional<Dentist> fetchBagRelationships(Optional<Dentist> dentist) {
        return dentist.map(this::fetchSpecialtieses);
    }

    @Override
    public Page<Dentist> fetchBagRelationships(Page<Dentist> dentists) {
        return new PageImpl<>(fetchBagRelationships(dentists.getContent()), dentists.getPageable(), dentists.getTotalElements());
    }

    @Override
    public List<Dentist> fetchBagRelationships(List<Dentist> dentists) {
        return Optional.of(dentists).map(this::fetchSpecialtieses).orElse(List.of());
    }

    Dentist fetchSpecialtieses(Dentist result) {
        return entityManager
            .createQuery("select dentist from Dentist dentist left join fetch dentist.specialtieses where dentist.id = :id", Dentist.class)
            .setParameter(ID_PARAMETER, result.getId())
            .getSingleResult();
    }

    List<Dentist> fetchSpecialtieses(List<Dentist> dentists) {
        HashMap<Object, Integer> order = new HashMap<>();
        IntStream.range(0, dentists.size()).forEach(index -> order.put(dentists.get(index).getId(), index));
        List<Dentist> result = entityManager
            .createQuery(
                "select dentist from Dentist dentist left join fetch dentist.specialtieses where dentist in :dentists",
                Dentist.class
            )
            .setParameter(DENTISTS_PARAMETER, dentists)
            .getResultList();
        result.sort((o1, o2) -> Integer.compare(order.get(o1.getId()), order.get(o2.getId())));
        return result;
    }
}
