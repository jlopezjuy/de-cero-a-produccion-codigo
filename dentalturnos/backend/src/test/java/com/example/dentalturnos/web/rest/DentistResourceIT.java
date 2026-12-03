package com.example.dentalturnos.web.rest;

import static com.example.dentalturnos.domain.DentistAsserts.*;
import static com.example.dentalturnos.web.rest.TestUtil.createUpdateProxyForBean;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.dentalturnos.IntegrationTest;
import com.example.dentalturnos.domain.Dentist;
import com.example.dentalturnos.repository.DentistRepository;
import com.example.dentalturnos.service.DentistService;
import com.example.dentalturnos.service.dto.DentistDTO;
import com.example.dentalturnos.service.mapper.DentistMapper;
import jakarta.persistence.EntityManager;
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
 * Integration tests for the {@link DentistResource} REST controller.
 */
@IntegrationTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc
@WithMockUser(authorities = "ROLE_ADMIN")
class DentistResourceIT {

    private static final String DEFAULT_FIRST_NAME = "AAAAAAAAAA";
    private static final String UPDATED_FIRST_NAME = "BBBBBBBBBB";

    private static final String DEFAULT_LAST_NAME = "AAAAAAAAAA";
    private static final String UPDATED_LAST_NAME = "BBBBBBBBBB";

    private static final String DEFAULT_LICENSE_NUMBER = "AAAAAAAAAA";
    private static final String UPDATED_LICENSE_NUMBER = "BBBBBBBBBB";

    private static final Boolean DEFAULT_ACTIVE = false;
    private static final Boolean UPDATED_ACTIVE = true;

    private static final String ENTITY_API_URL = "/api/dentists";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private DentistRepository dentistRepository;

    @Mock
    private DentistRepository dentistRepositoryMock;

    @Autowired
    private DentistMapper dentistMapper;

    @Mock
    private DentistService dentistServiceMock;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restDentistMockMvc;

    private Dentist dentist;

    private Dentist insertedDentist;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Dentist createEntity() {
        return new Dentist()
            .firstName(DEFAULT_FIRST_NAME)
            .lastName(DEFAULT_LAST_NAME)
            .licenseNumber(DEFAULT_LICENSE_NUMBER)
            .active(DEFAULT_ACTIVE);
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Dentist createUpdatedEntity() {
        return new Dentist()
            .firstName(UPDATED_FIRST_NAME)
            .lastName(UPDATED_LAST_NAME)
            .licenseNumber(UPDATED_LICENSE_NUMBER)
            .active(UPDATED_ACTIVE);
    }

    @BeforeEach
    void initTest() {
        dentist = createEntity();
    }

    @AfterEach
    void cleanup() {
        if (insertedDentist != null) {
            dentistRepository.delete(insertedDentist);
            insertedDentist = null;
        }
    }

    @Test
    @Transactional
    void createDentist() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the Dentist
        DentistDTO dentistDTO = dentistMapper.toDto(dentist);
        var returnedDentistDTO = om.readValue(
            restDentistMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(dentistDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            DentistDTO.class
        );

        // Validate the Dentist in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedDentist = dentistMapper.toEntity(returnedDentistDTO);
        assertDentistUpdatableFieldsEquals(returnedDentist, getPersistedDentist(returnedDentist));

        insertedDentist = returnedDentist;
    }

    @Test
    @Transactional
    void createDentistWithExistingId() throws Exception {
        // Create the Dentist with an existing ID
        dentist.setId(1L);
        DentistDTO dentistDTO = dentistMapper.toDto(dentist);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restDentistMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(dentistDTO)))
            .andExpect(status().isBadRequest());

        // Validate the Dentist in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkFirstNameIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        dentist.setFirstName(null);

        // Create the Dentist, which fails.
        DentistDTO dentistDTO = dentistMapper.toDto(dentist);

        restDentistMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(dentistDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkLastNameIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        dentist.setLastName(null);

        // Create the Dentist, which fails.
        DentistDTO dentistDTO = dentistMapper.toDto(dentist);

        restDentistMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(dentistDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkLicenseNumberIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        dentist.setLicenseNumber(null);

        // Create the Dentist, which fails.
        DentistDTO dentistDTO = dentistMapper.toDto(dentist);

        restDentistMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(dentistDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkActiveIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        dentist.setActive(null);

        // Create the Dentist, which fails.
        DentistDTO dentistDTO = dentistMapper.toDto(dentist);

        restDentistMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(dentistDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllDentists() throws Exception {
        // Initialize the database
        insertedDentist = dentistRepository.saveAndFlush(dentist);

        // Get all the dentistList
        restDentistMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(dentist.getId().intValue())))
            .andExpect(jsonPath("$.[*].firstName").value(hasItem(DEFAULT_FIRST_NAME)))
            .andExpect(jsonPath("$.[*].lastName").value(hasItem(DEFAULT_LAST_NAME)))
            .andExpect(jsonPath("$.[*].licenseNumber").value(hasItem(DEFAULT_LICENSE_NUMBER)))
            .andExpect(jsonPath("$.[*].active").value(hasItem(DEFAULT_ACTIVE)));
    }

    @SuppressWarnings({ "unchecked" })
    void getAllDentistsWithEagerRelationshipsIsEnabled() throws Exception {
        when(dentistServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restDentistMockMvc.perform(get(ENTITY_API_URL + "?eagerload=true")).andExpect(status().isOk());

        verify(dentistServiceMock, times(1)).findAllWithEagerRelationships();
    }

    @SuppressWarnings({ "unchecked" })
    void getAllDentistsWithEagerRelationshipsIsNotEnabled() throws Exception {
        when(dentistServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restDentistMockMvc.perform(get(ENTITY_API_URL + "?eagerload=false")).andExpect(status().isOk());
        verify(dentistRepositoryMock, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @Transactional
    void getDentist() throws Exception {
        // Initialize the database
        insertedDentist = dentistRepository.saveAndFlush(dentist);

        // Get the dentist
        restDentistMockMvc
            .perform(get(ENTITY_API_URL_ID, dentist.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(dentist.getId().intValue()))
            .andExpect(jsonPath("$.firstName").value(DEFAULT_FIRST_NAME))
            .andExpect(jsonPath("$.lastName").value(DEFAULT_LAST_NAME))
            .andExpect(jsonPath("$.licenseNumber").value(DEFAULT_LICENSE_NUMBER))
            .andExpect(jsonPath("$.active").value(DEFAULT_ACTIVE));
    }

    @Test
    @Transactional
    void getNonExistingDentist() throws Exception {
        // Get the dentist
        restDentistMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingDentist() throws Exception {
        // Initialize the database
        insertedDentist = dentistRepository.saveAndFlush(dentist);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the dentist
        Dentist updatedDentist = dentistRepository.findById(dentist.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedDentist are not directly saved in db
        em.detach(updatedDentist);
        updatedDentist
            .firstName(UPDATED_FIRST_NAME)
            .lastName(UPDATED_LAST_NAME)
            .licenseNumber(UPDATED_LICENSE_NUMBER)
            .active(UPDATED_ACTIVE);
        DentistDTO dentistDTO = dentistMapper.toDto(updatedDentist);

        restDentistMockMvc
            .perform(
                put(ENTITY_API_URL_ID, dentistDTO.getId()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(dentistDTO))
            )
            .andExpect(status().isOk());

        // Validate the Dentist in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedDentistToMatchAllProperties(updatedDentist);
    }

    @Test
    @Transactional
    void putNonExistingDentist() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        dentist.setId(longCount.incrementAndGet());

        // Create the Dentist
        DentistDTO dentistDTO = dentistMapper.toDto(dentist);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restDentistMockMvc
            .perform(
                put(ENTITY_API_URL_ID, dentistDTO.getId()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(dentistDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Dentist in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchDentist() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        dentist.setId(longCount.incrementAndGet());

        // Create the Dentist
        DentistDTO dentistDTO = dentistMapper.toDto(dentist);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restDentistMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(dentistDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Dentist in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamDentist() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        dentist.setId(longCount.incrementAndGet());

        // Create the Dentist
        DentistDTO dentistDTO = dentistMapper.toDto(dentist);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restDentistMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(dentistDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Dentist in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateDentistWithPatch() throws Exception {
        // Initialize the database
        insertedDentist = dentistRepository.saveAndFlush(dentist);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the dentist using partial update
        Dentist partialUpdatedDentist = new Dentist();
        partialUpdatedDentist.setId(dentist.getId());

        partialUpdatedDentist.firstName(UPDATED_FIRST_NAME).active(UPDATED_ACTIVE);

        restDentistMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedDentist.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedDentist))
            )
            .andExpect(status().isOk());

        // Validate the Dentist in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertDentistUpdatableFieldsEquals(createUpdateProxyForBean(partialUpdatedDentist, dentist), getPersistedDentist(dentist));
    }

    @Test
    @Transactional
    void fullUpdateDentistWithPatch() throws Exception {
        // Initialize the database
        insertedDentist = dentistRepository.saveAndFlush(dentist);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the dentist using partial update
        Dentist partialUpdatedDentist = new Dentist();
        partialUpdatedDentist.setId(dentist.getId());

        partialUpdatedDentist
            .firstName(UPDATED_FIRST_NAME)
            .lastName(UPDATED_LAST_NAME)
            .licenseNumber(UPDATED_LICENSE_NUMBER)
            .active(UPDATED_ACTIVE);

        restDentistMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedDentist.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedDentist))
            )
            .andExpect(status().isOk());

        // Validate the Dentist in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertDentistUpdatableFieldsEquals(partialUpdatedDentist, getPersistedDentist(partialUpdatedDentist));
    }

    @Test
    @Transactional
    void patchNonExistingDentist() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        dentist.setId(longCount.incrementAndGet());

        // Create the Dentist
        DentistDTO dentistDTO = dentistMapper.toDto(dentist);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restDentistMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, dentistDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(dentistDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Dentist in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchDentist() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        dentist.setId(longCount.incrementAndGet());

        // Create the Dentist
        DentistDTO dentistDTO = dentistMapper.toDto(dentist);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restDentistMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(dentistDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Dentist in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamDentist() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        dentist.setId(longCount.incrementAndGet());

        // Create the Dentist
        DentistDTO dentistDTO = dentistMapper.toDto(dentist);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restDentistMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(dentistDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Dentist in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteDentist() throws Exception {
        // Initialize the database
        insertedDentist = dentistRepository.saveAndFlush(dentist);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the dentist
        restDentistMockMvc
            .perform(delete(ENTITY_API_URL_ID, dentist.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return dentistRepository.count();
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

    protected Dentist getPersistedDentist(Dentist dentist) {
        return dentistRepository.findById(dentist.getId()).orElseThrow();
    }

    protected void assertPersistedDentistToMatchAllProperties(Dentist expectedDentist) {
        assertDentistAllPropertiesEquals(expectedDentist, getPersistedDentist(expectedDentist));
    }

    protected void assertPersistedDentistToMatchUpdatableProperties(Dentist expectedDentist) {
        assertDentistAllUpdatablePropertiesEquals(expectedDentist, getPersistedDentist(expectedDentist));
    }
}
