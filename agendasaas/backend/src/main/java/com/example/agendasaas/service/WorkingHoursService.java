package com.example.agendasaas.service;

import com.example.agendasaas.domain.WorkingHours;
import com.example.agendasaas.domain.Employee;
import com.example.agendasaas.repository.WorkingHoursRepository;
import com.example.agendasaas.service.dto.WorkingHoursDTO;
import com.example.agendasaas.service.mapper.WorkingHoursMapper;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.example.agendasaas.domain.WorkingHours}.
 */
@Service
@Transactional
public class WorkingHoursService {

    private static final Logger LOG = LoggerFactory.getLogger(WorkingHoursService.class);

    private final WorkingHoursRepository workingHoursRepository;

    private final WorkingHoursMapper workingHoursMapper;

    private final TenantGuard guard;

    public WorkingHoursService(TenantGuard guard, WorkingHoursRepository workingHoursRepository, WorkingHoursMapper workingHoursMapper) {
        this.workingHoursRepository = workingHoursRepository;
        this.workingHoursMapper = workingHoursMapper;
        this.guard = guard;
    }

    private void checkTenant(com.example.agendasaas.service.dto.WorkingHoursDTO dto) {
        guard.companyFor(dto.getCompany());
        guard.requireOwn(Employee.class, dto.getEmployee() == null ? null : dto.getEmployee().getId(), "workingHours", "employee");
    }


    /**
     * Save a workingHours.
     *
     * @param workingHoursDTO the entity to save.
     * @return the persisted entity.
     */
    public WorkingHoursDTO save(WorkingHoursDTO workingHoursDTO) {
        LOG.debug("Request to save WorkingHours : {}", workingHoursDTO);
        checkTenant(workingHoursDTO);
        WorkingHours workingHours = workingHoursMapper.toEntity(workingHoursDTO);
        workingHours.setCompany(guard.companyReference(guard.companyFor(workingHoursDTO.getCompany())));
        workingHours = workingHoursRepository.save(workingHours);
        return workingHoursMapper.toDto(workingHours);
    }

    /**
     * Update a workingHours.
     *
     * @param workingHoursDTO the entity to save.
     * @return the persisted entity.
     */
    public WorkingHoursDTO update(WorkingHoursDTO workingHoursDTO) {
        LOG.debug("Request to update WorkingHours : {}", workingHoursDTO);
        checkTenant(workingHoursDTO);
        WorkingHours workingHours = workingHoursMapper.toEntity(workingHoursDTO);
        workingHours.setCompany(guard.companyReference(guard.companyFor(workingHoursDTO.getCompany())));
        workingHours = workingHoursRepository.save(workingHours);
        return workingHoursMapper.toDto(workingHours);
    }

    /**
     * Partially update a workingHours.
     *
     * @param workingHoursDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<WorkingHoursDTO> partialUpdate(WorkingHoursDTO workingHoursDTO) {
        LOG.debug("Request to partially update WorkingHours : {}", workingHoursDTO);

        checkTenant(workingHoursDTO);
        return workingHoursRepository
            .findById(workingHoursDTO.getId())
            .map(existingWorkingHours -> {
                workingHoursMapper.partialUpdate(existingWorkingHours, workingHoursDTO);

                return existingWorkingHours;
            })
            .map(workingHoursRepository::save)
            .map(workingHoursMapper::toDto);
    }

    /**
     * Get all the workingHourses.
     *
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public List<WorkingHoursDTO> findAll() {
        LOG.debug("Request to get all WorkingHourses");
        return workingHoursRepository.findAll().stream().map(workingHoursMapper::toDto).collect(Collectors.toCollection(LinkedList::new));
    }

    /**
     * Get all the workingHourses with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    public List<WorkingHoursDTO> findAllWithEagerRelationships() {
        return workingHoursRepository
            .findAllWithEagerRelationships()
            .stream()
            .map(workingHoursMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    /**
     * Get one workingHours by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<WorkingHoursDTO> findOne(Long id) {
        LOG.debug("Request to get WorkingHours : {}", id);
        return workingHoursRepository.findOneWithEagerRelationships(id).map(workingHoursMapper::toDto);
    }

    /**
     * Delete the workingHours by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete WorkingHours : {}", id);
        workingHoursRepository.deleteById(id);
    }
}
