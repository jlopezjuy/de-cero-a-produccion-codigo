package com.example.agendasaas.service;

import com.example.agendasaas.domain.Membership;
import com.example.agendasaas.repository.MembershipRepository;
import com.example.agendasaas.service.dto.MembershipDTO;
import com.example.agendasaas.service.mapper.MembershipMapper;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.example.agendasaas.domain.Membership}.
 */
@Service
@Transactional
public class MembershipService {

    private static final Logger LOG = LoggerFactory.getLogger(MembershipService.class);

    private final MembershipRepository membershipRepository;

    private final MembershipMapper membershipMapper;

    public MembershipService(MembershipRepository membershipRepository, MembershipMapper membershipMapper) {
        this.membershipRepository = membershipRepository;
        this.membershipMapper = membershipMapper;
    }

    /**
     * Save a membership.
     *
     * @param membershipDTO the entity to save.
     * @return the persisted entity.
     */
    public MembershipDTO save(MembershipDTO membershipDTO) {
        LOG.debug("Request to save Membership : {}", membershipDTO);
        Membership membership = membershipMapper.toEntity(membershipDTO);
        membership = membershipRepository.save(membership);
        return membershipMapper.toDto(membership);
    }

    /**
     * Update a membership.
     *
     * @param membershipDTO the entity to save.
     * @return the persisted entity.
     */
    public MembershipDTO update(MembershipDTO membershipDTO) {
        LOG.debug("Request to update Membership : {}", membershipDTO);
        Membership membership = membershipMapper.toEntity(membershipDTO);
        membership = membershipRepository.save(membership);
        return membershipMapper.toDto(membership);
    }

    /**
     * Partially update a membership.
     *
     * @param membershipDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<MembershipDTO> partialUpdate(MembershipDTO membershipDTO) {
        LOG.debug("Request to partially update Membership : {}", membershipDTO);

        return membershipRepository
            .findById(membershipDTO.getId())
            .map(existingMembership -> {
                membershipMapper.partialUpdate(existingMembership, membershipDTO);

                return existingMembership;
            })
            .map(membershipRepository::save)
            .map(membershipMapper::toDto);
    }

    /**
     * Get all the memberships.
     *
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public List<MembershipDTO> findAll() {
        LOG.debug("Request to get all Memberships");
        return membershipRepository.findAll().stream().map(membershipMapper::toDto).collect(Collectors.toCollection(LinkedList::new));
    }

    /**
     * Get all the memberships with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    public List<MembershipDTO> findAllWithEagerRelationships() {
        return membershipRepository
            .findAllWithEagerRelationships()
            .stream()
            .map(membershipMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    /**
     * Get one membership by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<MembershipDTO> findOne(Long id) {
        LOG.debug("Request to get Membership : {}", id);
        return membershipRepository.findOneWithEagerRelationships(id).map(membershipMapper::toDto);
    }

    /**
     * Delete the membership by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete Membership : {}", id);
        membershipRepository.deleteById(id);
    }
}
