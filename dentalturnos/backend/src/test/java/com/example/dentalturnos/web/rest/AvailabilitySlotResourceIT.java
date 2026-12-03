package com.example.dentalturnos.web.rest;

import static com.example.dentalturnos.domain.AvailabilitySlotAsserts.*;
import static com.example.dentalturnos.web.rest.TestUtil.createUpdateProxyForBean;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.dentalturnos.IntegrationTest;
import com.example.dentalturnos.domain.AvailabilitySlot;
import com.example.dentalturnos.domain.Dentist;
import com.example.dentalturnos.domain.Office;
import com.example.dentalturnos.domain.enumeration.Weekday;
import com.example.dentalturnos.repository.AvailabilitySlotRepository;
import com.example.dentalturnos.service.AvailabilitySlotService;
import com.example.dentalturnos.service.dto.AvailabilitySlotDTO;
import com.example.dentalturnos.service.mapper.AvailabilitySlotMapper;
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
 * Integration tests for the {@link AvailabilitySlotResource} REST controller.
 */
@IntegrationTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc
@WithMockUser(authorities = "ROLE_ADMIN")
class AvailabilitySlotResourceIT {

    private static final DateTimeFormatter LOCAL_DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private static final Weekday DEFAULT_DAY_OF_WEEK = Weekday.MONDAY;
    private static final Weekday UPDATED_DAY_OF_WEEK = Weekday.TUESDAY;

    private static final LocalTime DEFAULT_START_TIME = LocalTime.NOON;
    private static final LocalTime UPDATED_START_TIME = LocalTime.MAX.withNano(0);

    private static final LocalTime DEFAULT_END_TIME = LocalTime.NOON;
    private static final LocalTime UPDATED_END_TIME = LocalTime.MAX.withNano(0);

    private static final Integer DEFAULT_SLOT_MINUTES = 10;
    private static final Integer UPDATED_SLOT_MINUTES = 11;

    private static final String ENTITY_API_URL = "/api/availability-slots";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private AvailabilitySlotRepository availabilitySlotRepository;

    @Mock
    private AvailabilitySlotRepository availabilitySlotRepositoryMock;

    @Autowired
    private AvailabilitySlotMapper availabilitySlotMapper;

    @Mock
    private AvailabilitySlotService availabilitySlotServiceMock;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restAvailabilitySlotMockMvc;

    private AvailabilitySlot availabilitySlot;

    private AvailabilitySlot insertedAvailabilitySlot;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static AvailabilitySlot createEntity(EntityManager em) {
        AvailabilitySlot availabilitySlot = new AvailabilitySlot()
            .dayOfWeek(DEFAULT_DAY_OF_WEEK)
            .startTime(DEFAULT_START_TIME)
            .endTime(DEFAULT_END_TIME)
            .slotMinutes(DEFAULT_SLOT_MINUTES);
        // Add required entity
        Dentist dentist;
        if (TestUtil.findAll(em, Dentist.class).isEmpty()) {
            dentist = DentistResourceIT.createEntity();
            em.persist(dentist);
            em.flush();
        } else {
            dentist = TestUtil.findAll(em, Dentist.class).getFirst();
        }
        availabilitySlot.setDentist(dentist);
        // Add required entity
        Office office;
        if (TestUtil.findAll(em, Office.class).isEmpty()) {
            office = OfficeResourceIT.createEntity();
            em.persist(office);
            em.flush();
        } else {
            office = TestUtil.findAll(em, Office.class).getFirst();
        }
        availabilitySlot.setOffice(office);
        return availabilitySlot;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static AvailabilitySlot createUpdatedEntity(EntityManager em) {
        AvailabilitySlot updatedAvailabilitySlot = new AvailabilitySlot()
            .dayOfWeek(UPDATED_DAY_OF_WEEK)
            .startTime(UPDATED_START_TIME)
            .endTime(UPDATED_END_TIME)
            .slotMinutes(UPDATED_SLOT_MINUTES);
        // Add required entity
        Dentist dentist;
        if (TestUtil.findAll(em, Dentist.class).isEmpty()) {
            dentist = DentistResourceIT.createUpdatedEntity();
            em.persist(dentist);
            em.flush();
        } else {
            dentist = TestUtil.findAll(em, Dentist.class).getFirst();
        }
        updatedAvailabilitySlot.setDentist(dentist);
        // Add required entity
        Office office;
        if (TestUtil.findAll(em, Office.class).isEmpty()) {
            office = OfficeResourceIT.createUpdatedEntity();
            em.persist(office);
            em.flush();
        } else {
            office = TestUtil.findAll(em, Office.class).getFirst();
        }
        updatedAvailabilitySlot.setOffice(office);
        return updatedAvailabilitySlot;
    }

    @BeforeEach
    void initTest() {
        availabilitySlot = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedAvailabilitySlot != null) {
            availabilitySlotRepository.delete(insertedAvailabilitySlot);
            insertedAvailabilitySlot = null;
        }
    }

    @Test
    @Transactional
    void createAvailabilitySlot() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the AvailabilitySlot
        AvailabilitySlotDTO availabilitySlotDTO = availabilitySlotMapper.toDto(availabilitySlot);
        var returnedAvailabilitySlotDTO = om.readValue(
            restAvailabilitySlotMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(availabilitySlotDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            AvailabilitySlotDTO.class
        );

        // Validate the AvailabilitySlot in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedAvailabilitySlot = availabilitySlotMapper.toEntity(returnedAvailabilitySlotDTO);
        assertAvailabilitySlotUpdatableFieldsEquals(returnedAvailabilitySlot, getPersistedAvailabilitySlot(returnedAvailabilitySlot));

        insertedAvailabilitySlot = returnedAvailabilitySlot;
    }

    @Test
    @Transactional
    void createAvailabilitySlotWithExistingId() throws Exception {
        // Create the AvailabilitySlot with an existing ID
        availabilitySlot.setId(1L);
        AvailabilitySlotDTO availabilitySlotDTO = availabilitySlotMapper.toDto(availabilitySlot);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restAvailabilitySlotMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(availabilitySlotDTO)))
            .andExpect(status().isBadRequest());

        // Validate the AvailabilitySlot in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkDayOfWeekIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        availabilitySlot.setDayOfWeek(null);

        // Create the AvailabilitySlot, which fails.
        AvailabilitySlotDTO availabilitySlotDTO = availabilitySlotMapper.toDto(availabilitySlot);

        restAvailabilitySlotMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(availabilitySlotDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkStartTimeIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        availabilitySlot.setStartTime(null);

        // Create the AvailabilitySlot, which fails.
        AvailabilitySlotDTO availabilitySlotDTO = availabilitySlotMapper.toDto(availabilitySlot);

        restAvailabilitySlotMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(availabilitySlotDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkEndTimeIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        availabilitySlot.setEndTime(null);

        // Create the AvailabilitySlot, which fails.
        AvailabilitySlotDTO availabilitySlotDTO = availabilitySlotMapper.toDto(availabilitySlot);

        restAvailabilitySlotMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(availabilitySlotDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkSlotMinutesIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        availabilitySlot.setSlotMinutes(null);

        // Create the AvailabilitySlot, which fails.
        AvailabilitySlotDTO availabilitySlotDTO = availabilitySlotMapper.toDto(availabilitySlot);

        restAvailabilitySlotMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(availabilitySlotDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllAvailabilitySlots() throws Exception {
        // Initialize the database
        insertedAvailabilitySlot = availabilitySlotRepository.saveAndFlush(availabilitySlot);

        // Get all the availabilitySlotList
        restAvailabilitySlotMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(availabilitySlot.getId().intValue())))
            .andExpect(jsonPath("$.[*].dayOfWeek").value(hasItem(DEFAULT_DAY_OF_WEEK.toString())))
            .andExpect(jsonPath("$.[*].startTime").value(hasItem(DEFAULT_START_TIME.format(LOCAL_DATE_TIME_FORMAT))))
            .andExpect(jsonPath("$.[*].endTime").value(hasItem(DEFAULT_END_TIME.format(LOCAL_DATE_TIME_FORMAT))))
            .andExpect(jsonPath("$.[*].slotMinutes").value(hasItem(DEFAULT_SLOT_MINUTES)));
    }

    @SuppressWarnings({ "unchecked" })
    void getAllAvailabilitySlotsWithEagerRelationshipsIsEnabled() throws Exception {
        when(availabilitySlotServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restAvailabilitySlotMockMvc.perform(get(ENTITY_API_URL + "?eagerload=true")).andExpect(status().isOk());

        verify(availabilitySlotServiceMock, times(1)).findAllWithEagerRelationships();
    }

    @SuppressWarnings({ "unchecked" })
    void getAllAvailabilitySlotsWithEagerRelationshipsIsNotEnabled() throws Exception {
        when(availabilitySlotServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restAvailabilitySlotMockMvc.perform(get(ENTITY_API_URL + "?eagerload=false")).andExpect(status().isOk());
        verify(availabilitySlotRepositoryMock, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @Transactional
    void getAvailabilitySlot() throws Exception {
        // Initialize the database
        insertedAvailabilitySlot = availabilitySlotRepository.saveAndFlush(availabilitySlot);

        // Get the availabilitySlot
        restAvailabilitySlotMockMvc
            .perform(get(ENTITY_API_URL_ID, availabilitySlot.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(availabilitySlot.getId().intValue()))
            .andExpect(jsonPath("$.dayOfWeek").value(DEFAULT_DAY_OF_WEEK.toString()))
            .andExpect(jsonPath("$.startTime").value(DEFAULT_START_TIME.format(LOCAL_DATE_TIME_FORMAT)))
            .andExpect(jsonPath("$.endTime").value(DEFAULT_END_TIME.format(LOCAL_DATE_TIME_FORMAT)))
            .andExpect(jsonPath("$.slotMinutes").value(DEFAULT_SLOT_MINUTES));
    }

    @Test
    @Transactional
    void getNonExistingAvailabilitySlot() throws Exception {
        // Get the availabilitySlot
        restAvailabilitySlotMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingAvailabilitySlot() throws Exception {
        // Initialize the database
        insertedAvailabilitySlot = availabilitySlotRepository.saveAndFlush(availabilitySlot);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the availabilitySlot
        AvailabilitySlot updatedAvailabilitySlot = availabilitySlotRepository.findById(availabilitySlot.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedAvailabilitySlot are not directly saved in db
        em.detach(updatedAvailabilitySlot);
        updatedAvailabilitySlot
            .dayOfWeek(UPDATED_DAY_OF_WEEK)
            .startTime(UPDATED_START_TIME)
            .endTime(UPDATED_END_TIME)
            .slotMinutes(UPDATED_SLOT_MINUTES);
        AvailabilitySlotDTO availabilitySlotDTO = availabilitySlotMapper.toDto(updatedAvailabilitySlot);

        restAvailabilitySlotMockMvc
            .perform(
                put(ENTITY_API_URL_ID, availabilitySlotDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(availabilitySlotDTO))
            )
            .andExpect(status().isOk());

        // Validate the AvailabilitySlot in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedAvailabilitySlotToMatchAllProperties(updatedAvailabilitySlot);
    }

    @Test
    @Transactional
    void putNonExistingAvailabilitySlot() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        availabilitySlot.setId(longCount.incrementAndGet());

        // Create the AvailabilitySlot
        AvailabilitySlotDTO availabilitySlotDTO = availabilitySlotMapper.toDto(availabilitySlot);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restAvailabilitySlotMockMvc
            .perform(
                put(ENTITY_API_URL_ID, availabilitySlotDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(availabilitySlotDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the AvailabilitySlot in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchAvailabilitySlot() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        availabilitySlot.setId(longCount.incrementAndGet());

        // Create the AvailabilitySlot
        AvailabilitySlotDTO availabilitySlotDTO = availabilitySlotMapper.toDto(availabilitySlot);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restAvailabilitySlotMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(availabilitySlotDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the AvailabilitySlot in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamAvailabilitySlot() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        availabilitySlot.setId(longCount.incrementAndGet());

        // Create the AvailabilitySlot
        AvailabilitySlotDTO availabilitySlotDTO = availabilitySlotMapper.toDto(availabilitySlot);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restAvailabilitySlotMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(availabilitySlotDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the AvailabilitySlot in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateAvailabilitySlotWithPatch() throws Exception {
        // Initialize the database
        insertedAvailabilitySlot = availabilitySlotRepository.saveAndFlush(availabilitySlot);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the availabilitySlot using partial update
        AvailabilitySlot partialUpdatedAvailabilitySlot = new AvailabilitySlot();
        partialUpdatedAvailabilitySlot.setId(availabilitySlot.getId());

        partialUpdatedAvailabilitySlot
            .dayOfWeek(UPDATED_DAY_OF_WEEK)
            .startTime(UPDATED_START_TIME)
            .endTime(UPDATED_END_TIME)
            .slotMinutes(UPDATED_SLOT_MINUTES);

        restAvailabilitySlotMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedAvailabilitySlot.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedAvailabilitySlot))
            )
            .andExpect(status().isOk());

        // Validate the AvailabilitySlot in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertAvailabilitySlotUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedAvailabilitySlot, availabilitySlot),
            getPersistedAvailabilitySlot(availabilitySlot)
        );
    }

    @Test
    @Transactional
    void fullUpdateAvailabilitySlotWithPatch() throws Exception {
        // Initialize the database
        insertedAvailabilitySlot = availabilitySlotRepository.saveAndFlush(availabilitySlot);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the availabilitySlot using partial update
        AvailabilitySlot partialUpdatedAvailabilitySlot = new AvailabilitySlot();
        partialUpdatedAvailabilitySlot.setId(availabilitySlot.getId());

        partialUpdatedAvailabilitySlot
            .dayOfWeek(UPDATED_DAY_OF_WEEK)
            .startTime(UPDATED_START_TIME)
            .endTime(UPDATED_END_TIME)
            .slotMinutes(UPDATED_SLOT_MINUTES);

        restAvailabilitySlotMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedAvailabilitySlot.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedAvailabilitySlot))
            )
            .andExpect(status().isOk());

        // Validate the AvailabilitySlot in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertAvailabilitySlotUpdatableFieldsEquals(
            partialUpdatedAvailabilitySlot,
            getPersistedAvailabilitySlot(partialUpdatedAvailabilitySlot)
        );
    }

    @Test
    @Transactional
    void patchNonExistingAvailabilitySlot() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        availabilitySlot.setId(longCount.incrementAndGet());

        // Create the AvailabilitySlot
        AvailabilitySlotDTO availabilitySlotDTO = availabilitySlotMapper.toDto(availabilitySlot);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restAvailabilitySlotMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, availabilitySlotDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(availabilitySlotDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the AvailabilitySlot in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchAvailabilitySlot() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        availabilitySlot.setId(longCount.incrementAndGet());

        // Create the AvailabilitySlot
        AvailabilitySlotDTO availabilitySlotDTO = availabilitySlotMapper.toDto(availabilitySlot);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restAvailabilitySlotMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(availabilitySlotDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the AvailabilitySlot in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamAvailabilitySlot() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        availabilitySlot.setId(longCount.incrementAndGet());

        // Create the AvailabilitySlot
        AvailabilitySlotDTO availabilitySlotDTO = availabilitySlotMapper.toDto(availabilitySlot);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restAvailabilitySlotMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(availabilitySlotDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the AvailabilitySlot in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteAvailabilitySlot() throws Exception {
        // Initialize the database
        insertedAvailabilitySlot = availabilitySlotRepository.saveAndFlush(availabilitySlot);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the availabilitySlot
        restAvailabilitySlotMockMvc
            .perform(delete(ENTITY_API_URL_ID, availabilitySlot.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return availabilitySlotRepository.count();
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

    protected AvailabilitySlot getPersistedAvailabilitySlot(AvailabilitySlot availabilitySlot) {
        return availabilitySlotRepository.findById(availabilitySlot.getId()).orElseThrow();
    }

    protected void assertPersistedAvailabilitySlotToMatchAllProperties(AvailabilitySlot expectedAvailabilitySlot) {
        assertAvailabilitySlotAllPropertiesEquals(expectedAvailabilitySlot, getPersistedAvailabilitySlot(expectedAvailabilitySlot));
    }

    protected void assertPersistedAvailabilitySlotToMatchUpdatableProperties(AvailabilitySlot expectedAvailabilitySlot) {
        assertAvailabilitySlotAllUpdatablePropertiesEquals(
            expectedAvailabilitySlot,
            getPersistedAvailabilitySlot(expectedAvailabilitySlot)
        );
    }
}
