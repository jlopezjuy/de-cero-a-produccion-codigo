package com.example.agendasaas.web.rest;

import static com.example.agendasaas.domain.WorkingHoursAsserts.*;
import static com.example.agendasaas.web.rest.TestUtil.createUpdateProxyForBean;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.agendasaas.IntegrationTest;
import com.example.agendasaas.domain.Company;
import com.example.agendasaas.domain.Employee;
import com.example.agendasaas.domain.WorkingHours;
import com.example.agendasaas.domain.enumeration.Weekday;
import com.example.agendasaas.repository.WorkingHoursRepository;
import com.example.agendasaas.service.WorkingHoursService;
import com.example.agendasaas.service.dto.WorkingHoursDTO;
import com.example.agendasaas.service.mapper.WorkingHoursMapper;
import jakarta.persistence.EntityManager;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * Integration tests for the {@link WorkingHoursResource} REST controller.
 */
@IntegrationTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc
@WithMockUser(authorities = { "ROLE_ADMIN", "ROLE_OWNER", "ROLE_USER" })
class WorkingHoursResourceIT {

    private static final DateTimeFormatter LOCAL_DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private static final Weekday DEFAULT_WEEKDAY = Weekday.MONDAY;
    private static final Weekday UPDATED_WEEKDAY = Weekday.TUESDAY;

    private static final LocalTime DEFAULT_START_TIME = LocalTime.NOON;
    private static final LocalTime UPDATED_START_TIME = LocalTime.MAX.withNano(0);

    private static final LocalTime DEFAULT_END_TIME = LocalTime.NOON;
    private static final LocalTime UPDATED_END_TIME = LocalTime.MAX.withNano(0);

    private static final String ENTITY_API_URL = "/api/working-hours";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private WorkingHoursRepository workingHoursRepository;

    @Mock
    private WorkingHoursRepository workingHoursRepositoryMock;

    @Autowired
    private WorkingHoursMapper workingHoursMapper;

    @Mock
    private WorkingHoursService workingHoursServiceMock;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restWorkingHoursMockMvc;

    private WorkingHours workingHours;

    private WorkingHours insertedWorkingHours;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static WorkingHours createEntity(EntityManager em) {
        WorkingHours workingHours = new WorkingHours().weekday(DEFAULT_WEEKDAY).startTime(DEFAULT_START_TIME).endTime(DEFAULT_END_TIME);
        // Add required entity
        Company company;
        if (TestUtil.findAll(em, Company.class).isEmpty()) {
            company = CompanyResourceIT.createEntity();
            em.persist(company);
            em.flush();
        } else {
            company = TestUtil.findAll(em, Company.class).getFirst();
        }
        workingHours.setCompany(company);
        // Add required entity
        Employee employee;
        if (TestUtil.findAll(em, Employee.class).isEmpty()) {
            employee = EmployeeResourceIT.createEntity(em);
            em.persist(employee);
            em.flush();
        } else {
            employee = TestUtil.findAll(em, Employee.class).getFirst();
        }
        workingHours.setEmployee(employee);
        return workingHours;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static WorkingHours createUpdatedEntity(EntityManager em) {
        WorkingHours updatedWorkingHours = new WorkingHours()
            .weekday(UPDATED_WEEKDAY)
            .startTime(UPDATED_START_TIME)
            .endTime(UPDATED_END_TIME);
        // Add required entity
        Company company;
        if (TestUtil.findAll(em, Company.class).isEmpty()) {
            company = CompanyResourceIT.createUpdatedEntity();
            em.persist(company);
            em.flush();
        } else {
            company = TestUtil.findAll(em, Company.class).getFirst();
        }
        updatedWorkingHours.setCompany(company);
        // Add required entity
        Employee employee;
        if (TestUtil.findAll(em, Employee.class).isEmpty()) {
            employee = EmployeeResourceIT.createUpdatedEntity(em);
            em.persist(employee);
            em.flush();
        } else {
            employee = TestUtil.findAll(em, Employee.class).getFirst();
        }
        updatedWorkingHours.setEmployee(employee);
        return updatedWorkingHours;
    }

    @BeforeEach
    void initTest() {
        workingHours = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedWorkingHours != null) {
            workingHoursRepository.delete(insertedWorkingHours);
            insertedWorkingHours = null;
        }
    }

    @Test
    @Transactional
    void createWorkingHours() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the WorkingHours
        WorkingHoursDTO workingHoursDTO = workingHoursMapper.toDto(workingHours);
        var returnedWorkingHoursDTO = om.readValue(
            restWorkingHoursMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(workingHoursDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            WorkingHoursDTO.class
        );

        // Validate the WorkingHours in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedWorkingHours = workingHoursMapper.toEntity(returnedWorkingHoursDTO);
        assertWorkingHoursUpdatableFieldsEquals(returnedWorkingHours, getPersistedWorkingHours(returnedWorkingHours));

        insertedWorkingHours = returnedWorkingHours;
    }

    @Test
    @Transactional
    void createWorkingHoursWithExistingId() throws Exception {
        // Create the WorkingHours with an existing ID
        workingHours.setId(1L);
        WorkingHoursDTO workingHoursDTO = workingHoursMapper.toDto(workingHours);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restWorkingHoursMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(workingHoursDTO)))
            .andExpect(status().isBadRequest());

        // Validate the WorkingHours in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkWeekdayIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        workingHours.setWeekday(null);

        // Create the WorkingHours, which fails.
        WorkingHoursDTO workingHoursDTO = workingHoursMapper.toDto(workingHours);

        restWorkingHoursMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(workingHoursDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkStartTimeIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        workingHours.setStartTime(null);

        // Create the WorkingHours, which fails.
        WorkingHoursDTO workingHoursDTO = workingHoursMapper.toDto(workingHours);

        restWorkingHoursMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(workingHoursDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkEndTimeIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        workingHours.setEndTime(null);

        // Create the WorkingHours, which fails.
        WorkingHoursDTO workingHoursDTO = workingHoursMapper.toDto(workingHours);

        restWorkingHoursMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(workingHoursDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllWorkingHourses() throws Exception {
        // Initialize the database
        insertedWorkingHours = workingHoursRepository.saveAndFlush(workingHours);

        // Get all the workingHoursList
        restWorkingHoursMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(workingHours.getId().intValue())))
            .andExpect(jsonPath("$.[*].weekday").value(hasItem(DEFAULT_WEEKDAY.toString())))
            .andExpect(jsonPath("$.[*].startTime").value(hasItem(DEFAULT_START_TIME.format(LOCAL_DATE_TIME_FORMAT))))
            .andExpect(jsonPath("$.[*].endTime").value(hasItem(DEFAULT_END_TIME.format(LOCAL_DATE_TIME_FORMAT))));
    }

    @SuppressWarnings({ "unchecked" })
    void getAllWorkingHoursesWithEagerRelationshipsIsEnabled() throws Exception {
        when(workingHoursServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restWorkingHoursMockMvc.perform(get(ENTITY_API_URL + "?eagerload=true")).andExpect(status().isOk());

        verify(workingHoursServiceMock, times(1)).findAllWithEagerRelationships();
    }

    @SuppressWarnings({ "unchecked" })
    void getAllWorkingHoursesWithEagerRelationshipsIsNotEnabled() throws Exception {
        when(workingHoursServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restWorkingHoursMockMvc.perform(get(ENTITY_API_URL + "?eagerload=false")).andExpect(status().isOk());
        verify(workingHoursRepositoryMock, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @Transactional
    void getWorkingHours() throws Exception {
        // Initialize the database
        insertedWorkingHours = workingHoursRepository.saveAndFlush(workingHours);

        // Get the workingHours
        restWorkingHoursMockMvc
            .perform(get(ENTITY_API_URL_ID, workingHours.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(workingHours.getId().intValue()))
            .andExpect(jsonPath("$.weekday").value(DEFAULT_WEEKDAY.toString()))
            .andExpect(jsonPath("$.startTime").value(DEFAULT_START_TIME.format(LOCAL_DATE_TIME_FORMAT)))
            .andExpect(jsonPath("$.endTime").value(DEFAULT_END_TIME.format(LOCAL_DATE_TIME_FORMAT)));
    }

    @Test
    @Transactional
    void getNonExistingWorkingHours() throws Exception {
        // Get the workingHours
        restWorkingHoursMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingWorkingHours() throws Exception {
        // Initialize the database
        insertedWorkingHours = workingHoursRepository.saveAndFlush(workingHours);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the workingHours
        WorkingHours updatedWorkingHours = workingHoursRepository.findById(workingHours.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedWorkingHours are not directly saved in db
        em.detach(updatedWorkingHours);
        updatedWorkingHours.weekday(UPDATED_WEEKDAY).startTime(UPDATED_START_TIME).endTime(UPDATED_END_TIME);
        WorkingHoursDTO workingHoursDTO = workingHoursMapper.toDto(updatedWorkingHours);

        restWorkingHoursMockMvc
            .perform(
                put(ENTITY_API_URL_ID, workingHoursDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(workingHoursDTO))
            )
            .andExpect(status().isOk());

        // Validate the WorkingHours in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedWorkingHoursToMatchAllProperties(updatedWorkingHours);
    }

    @Test
    @Transactional
    void putNonExistingWorkingHours() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        workingHours.setId(longCount.incrementAndGet());

        // Create the WorkingHours
        WorkingHoursDTO workingHoursDTO = workingHoursMapper.toDto(workingHours);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restWorkingHoursMockMvc
            .perform(
                put(ENTITY_API_URL_ID, workingHoursDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(workingHoursDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the WorkingHours in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchWorkingHours() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        workingHours.setId(longCount.incrementAndGet());

        // Create the WorkingHours
        WorkingHoursDTO workingHoursDTO = workingHoursMapper.toDto(workingHours);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restWorkingHoursMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(workingHoursDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the WorkingHours in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamWorkingHours() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        workingHours.setId(longCount.incrementAndGet());

        // Create the WorkingHours
        WorkingHoursDTO workingHoursDTO = workingHoursMapper.toDto(workingHours);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restWorkingHoursMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(workingHoursDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the WorkingHours in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateWorkingHoursWithPatch() throws Exception {
        // Initialize the database
        insertedWorkingHours = workingHoursRepository.saveAndFlush(workingHours);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the workingHours using partial update
        WorkingHours partialUpdatedWorkingHours = new WorkingHours();
        partialUpdatedWorkingHours.setId(workingHours.getId());

        partialUpdatedWorkingHours.weekday(UPDATED_WEEKDAY).startTime(UPDATED_START_TIME).endTime(UPDATED_END_TIME);

        restWorkingHoursMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedWorkingHours.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedWorkingHours))
            )
            .andExpect(status().isOk());

        // Validate the WorkingHours in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertWorkingHoursUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedWorkingHours, workingHours),
            getPersistedWorkingHours(workingHours)
        );
    }

    @Test
    @Transactional
    void fullUpdateWorkingHoursWithPatch() throws Exception {
        // Initialize the database
        insertedWorkingHours = workingHoursRepository.saveAndFlush(workingHours);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the workingHours using partial update
        WorkingHours partialUpdatedWorkingHours = new WorkingHours();
        partialUpdatedWorkingHours.setId(workingHours.getId());

        partialUpdatedWorkingHours.weekday(UPDATED_WEEKDAY).startTime(UPDATED_START_TIME).endTime(UPDATED_END_TIME);

        restWorkingHoursMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedWorkingHours.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedWorkingHours))
            )
            .andExpect(status().isOk());

        // Validate the WorkingHours in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertWorkingHoursUpdatableFieldsEquals(partialUpdatedWorkingHours, getPersistedWorkingHours(partialUpdatedWorkingHours));
    }

    @Test
    @Transactional
    void patchNonExistingWorkingHours() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        workingHours.setId(longCount.incrementAndGet());

        // Create the WorkingHours
        WorkingHoursDTO workingHoursDTO = workingHoursMapper.toDto(workingHours);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restWorkingHoursMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, workingHoursDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(workingHoursDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the WorkingHours in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchWorkingHours() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        workingHours.setId(longCount.incrementAndGet());

        // Create the WorkingHours
        WorkingHoursDTO workingHoursDTO = workingHoursMapper.toDto(workingHours);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restWorkingHoursMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(workingHoursDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the WorkingHours in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamWorkingHours() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        workingHours.setId(longCount.incrementAndGet());

        // Create the WorkingHours
        WorkingHoursDTO workingHoursDTO = workingHoursMapper.toDto(workingHours);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restWorkingHoursMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(workingHoursDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the WorkingHours in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteWorkingHours() throws Exception {
        // Initialize the database
        insertedWorkingHours = workingHoursRepository.saveAndFlush(workingHours);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the workingHours
        restWorkingHoursMockMvc
            .perform(delete(ENTITY_API_URL_ID, workingHours.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return workingHoursRepository.count();
    }

    protected void assertIncrementedRepositoryCount(long countBefore) {
        assertThat(countBefore + 1).isEqualTo(getRepositoryCount());
    }

    protected void assertDecrementedRepositoryCount(long countBefore) {
        assertThat(countBefore - 1).isEqualTo(getRepositoryCount());
    }

    protected void assertSameRepositoryCount(long countBefore) {
        assertThat(countBefore).isEqualTo(getRepositoryCount());
    }

    protected WorkingHours getPersistedWorkingHours(WorkingHours workingHours) {
        return workingHoursRepository.findById(workingHours.getId()).orElseThrow();
    }

    protected void assertPersistedWorkingHoursToMatchAllProperties(WorkingHours expectedWorkingHours) {
        assertWorkingHoursAllPropertiesEquals(expectedWorkingHours, getPersistedWorkingHours(expectedWorkingHours));
    }

    protected void assertPersistedWorkingHoursToMatchUpdatableProperties(WorkingHours expectedWorkingHours) {
        assertWorkingHoursAllUpdatablePropertiesEquals(expectedWorkingHours, getPersistedWorkingHours(expectedWorkingHours));
    }
}
