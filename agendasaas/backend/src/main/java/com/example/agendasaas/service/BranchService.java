package com.example.agendasaas.service;

import com.example.agendasaas.domain.Branch;
import com.example.agendasaas.repository.BranchRepository;
import com.example.agendasaas.service.dto.BranchDTO;
import com.example.agendasaas.service.mapper.BranchMapper;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.example.agendasaas.domain.Branch}.
 */
@Service
@Transactional
public class BranchService {

    private static final Logger LOG = LoggerFactory.getLogger(BranchService.class);

    private final BranchRepository branchRepository;

    private final BranchMapper branchMapper;

    private final TenantGuard guard;

    public BranchService(TenantGuard guard, BranchRepository branchRepository, BranchMapper branchMapper) {
        this.branchRepository = branchRepository;
        this.branchMapper = branchMapper;
        this.guard = guard;
    }

    private void checkTenant(com.example.agendasaas.service.dto.BranchDTO dto) {
        guard.companyFor(dto.getCompany());
    }


    /**
     * Save a branch.
     *
     * @param branchDTO the entity to save.
     * @return the persisted entity.
     */
    public BranchDTO save(BranchDTO branchDTO) {
        LOG.debug("Request to save Branch : {}", branchDTO);
        checkTenant(branchDTO);
        Branch branch = branchMapper.toEntity(branchDTO);
        branch.setCompany(guard.companyReference(guard.companyFor(branchDTO.getCompany())));
        branch = branchRepository.save(branch);
        return branchMapper.toDto(branch);
    }

    /**
     * Update a branch.
     *
     * @param branchDTO the entity to save.
     * @return the persisted entity.
     */
    public BranchDTO update(BranchDTO branchDTO) {
        LOG.debug("Request to update Branch : {}", branchDTO);
        checkTenant(branchDTO);
        Branch branch = branchMapper.toEntity(branchDTO);
        branch.setCompany(guard.companyReference(guard.companyFor(branchDTO.getCompany())));
        branch = branchRepository.save(branch);
        return branchMapper.toDto(branch);
    }

    /**
     * Partially update a branch.
     *
     * @param branchDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<BranchDTO> partialUpdate(BranchDTO branchDTO) {
        LOG.debug("Request to partially update Branch : {}", branchDTO);

        checkTenant(branchDTO);
        return branchRepository
            .findById(branchDTO.getId())
            .map(existingBranch -> {
                branchMapper.partialUpdate(existingBranch, branchDTO);

                return existingBranch;
            })
            .map(branchRepository::save)
            .map(branchMapper::toDto);
    }

    /**
     * Get all the branches.
     *
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public List<BranchDTO> findAll() {
        LOG.debug("Request to get all Branches");
        return branchRepository.findAll().stream().map(branchMapper::toDto).collect(Collectors.toCollection(LinkedList::new));
    }

    /**
     * Get all the branches with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    public List<BranchDTO> findAllWithEagerRelationships() {
        return branchRepository
            .findAllWithEagerRelationships()
            .stream()
            .map(branchMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    /**
     * Get one branch by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<BranchDTO> findOne(Long id) {
        LOG.debug("Request to get Branch : {}", id);
        return branchRepository.findOneWithEagerRelationships(id).map(branchMapper::toDto);
    }

    /**
     * Delete the branch by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete Branch : {}", id);
        branchRepository.deleteById(id);
    }
}
