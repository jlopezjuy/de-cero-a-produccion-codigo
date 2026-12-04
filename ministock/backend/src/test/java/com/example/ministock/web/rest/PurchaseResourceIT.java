package com.example.ministock.web.rest;

import static com.example.ministock.domain.PurchaseAsserts.*;
import static com.example.ministock.web.rest.TestUtil.createUpdateProxyForBean;
import static com.example.ministock.web.rest.TestUtil.sameNumber;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.ministock.IntegrationTest;
import com.example.ministock.domain.Purchase;
import com.example.ministock.domain.Supplier;
import com.example.ministock.domain.enumeration.PurchaseStatus;
import com.example.ministock.repository.PurchaseRepository;
import com.example.ministock.service.PurchaseService;
import com.example.ministock.service.dto.PurchaseDTO;
import com.example.ministock.service.mapper.PurchaseMapper;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * Integration tests for the {@link PurchaseResource} REST controller.
 */
@IntegrationTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc
@WithMockUser(authorities = "ROLE_ADMIN")
class PurchaseResourceIT {

    private static final Instant DEFAULT_ORDERED_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_ORDERED_AT = Instant.ofEpochMilli(1702840529077L);

    private static final Instant DEFAULT_RECEIVED_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_RECEIVED_AT = Instant.ofEpochMilli(1702840529077L);

    private static final PurchaseStatus DEFAULT_STATUS = PurchaseStatus.DRAFT;
    private static final PurchaseStatus UPDATED_STATUS = PurchaseStatus.RECEIVED;

    private static final BigDecimal DEFAULT_TOTAL = new BigDecimal(0);
    private static final BigDecimal UPDATED_TOTAL = new BigDecimal(1);

    private static final String ENTITY_API_URL = "/api/purchases";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private PurchaseRepository purchaseRepository;

    @Mock
    private PurchaseRepository purchaseRepositoryMock;

    @Autowired
    private PurchaseMapper purchaseMapper;

    @Mock
    private PurchaseService purchaseServiceMock;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restPurchaseMockMvc;

    private Purchase purchase;

    private Purchase insertedPurchase;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Purchase createEntity(EntityManager em) {
        Purchase purchase = new Purchase()
            .orderedAt(DEFAULT_ORDERED_AT)
            .receivedAt(DEFAULT_RECEIVED_AT)
            .status(DEFAULT_STATUS)
            .total(DEFAULT_TOTAL);
        // Add required entity
        Supplier supplier;
        if (TestUtil.findAll(em, Supplier.class).isEmpty()) {
            supplier = SupplierResourceIT.createEntity();
            em.persist(supplier);
            em.flush();
        } else {
            supplier = TestUtil.findAll(em, Supplier.class).getFirst();
        }
        purchase.setSupplier(supplier);
        return purchase;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Purchase createUpdatedEntity(EntityManager em) {
        Purchase updatedPurchase = new Purchase()
            .orderedAt(UPDATED_ORDERED_AT)
            .receivedAt(UPDATED_RECEIVED_AT)
            .status(UPDATED_STATUS)
            .total(UPDATED_TOTAL);
        // Add required entity
        Supplier supplier;
        if (TestUtil.findAll(em, Supplier.class).isEmpty()) {
            supplier = SupplierResourceIT.createUpdatedEntity();
            em.persist(supplier);
            em.flush();
        } else {
            supplier = TestUtil.findAll(em, Supplier.class).getFirst();
        }
        updatedPurchase.setSupplier(supplier);
        return updatedPurchase;
    }

    @BeforeEach
    void initTest() {
        purchase = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedPurchase != null) {
            purchaseRepository.delete(insertedPurchase);
            insertedPurchase = null;
        }
    }

    @Test
    @Transactional
    void createPurchase() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the Purchase
        PurchaseDTO purchaseDTO = purchaseMapper.toDto(purchase);
        var returnedPurchaseDTO = om.readValue(
            restPurchaseMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(purchaseDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            PurchaseDTO.class
        );

        // Validate the Purchase in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedPurchase = purchaseMapper.toEntity(returnedPurchaseDTO);
        assertPurchaseUpdatableFieldsEquals(returnedPurchase, getPersistedPurchase(returnedPurchase));

        insertedPurchase = returnedPurchase;
    }

    @Test
    @Transactional
    void createPurchaseWithExistingId() throws Exception {
        // Create the Purchase with an existing ID
        purchase.setId(1L);
        PurchaseDTO purchaseDTO = purchaseMapper.toDto(purchase);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restPurchaseMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(purchaseDTO)))
            .andExpect(status().isBadRequest());

        // Validate the Purchase in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkOrderedAtIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        purchase.setOrderedAt(null);

        // Create the Purchase, which fails.
        PurchaseDTO purchaseDTO = purchaseMapper.toDto(purchase);

        restPurchaseMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(purchaseDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkStatusIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        purchase.setStatus(null);

        // Create the Purchase, which fails.
        PurchaseDTO purchaseDTO = purchaseMapper.toDto(purchase);

        restPurchaseMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(purchaseDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkTotalIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        purchase.setTotal(null);

        // Create the Purchase, which fails.
        PurchaseDTO purchaseDTO = purchaseMapper.toDto(purchase);

        restPurchaseMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(purchaseDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllPurchases() throws Exception {
        // Initialize the database
        insertedPurchase = purchaseRepository.saveAndFlush(purchase);

        // Get all the purchaseList
        restPurchaseMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(purchase.getId().intValue())))
            .andExpect(jsonPath("$.[*].orderedAt").value(hasItem(DEFAULT_ORDERED_AT.toString())))
            .andExpect(jsonPath("$.[*].receivedAt").value(hasItem(DEFAULT_RECEIVED_AT.toString())))
            .andExpect(jsonPath("$.[*].status").value(hasItem(DEFAULT_STATUS.toString())))
            .andExpect(jsonPath("$.[*].total").value(hasItem(sameNumber(DEFAULT_TOTAL))));
    }

    @SuppressWarnings({ "unchecked" })
    void getAllPurchasesWithEagerRelationshipsIsEnabled() throws Exception {
        when(purchaseServiceMock.findAllWithEagerRelationships(any())).thenReturn(new PageImpl(new ArrayList<>()));

        restPurchaseMockMvc.perform(get(ENTITY_API_URL + "?eagerload=true")).andExpect(status().isOk());

        verify(purchaseServiceMock, times(1)).findAllWithEagerRelationships(any());
    }

    @SuppressWarnings({ "unchecked" })
    void getAllPurchasesWithEagerRelationshipsIsNotEnabled() throws Exception {
        when(purchaseServiceMock.findAllWithEagerRelationships(any())).thenReturn(new PageImpl(new ArrayList<>()));

        restPurchaseMockMvc.perform(get(ENTITY_API_URL + "?eagerload=false")).andExpect(status().isOk());
        verify(purchaseRepositoryMock, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @Transactional
    void getPurchase() throws Exception {
        // Initialize the database
        insertedPurchase = purchaseRepository.saveAndFlush(purchase);

        // Get the purchase
        restPurchaseMockMvc
            .perform(get(ENTITY_API_URL_ID, purchase.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(purchase.getId().intValue()))
            .andExpect(jsonPath("$.orderedAt").value(DEFAULT_ORDERED_AT.toString()))
            .andExpect(jsonPath("$.receivedAt").value(DEFAULT_RECEIVED_AT.toString()))
            .andExpect(jsonPath("$.status").value(DEFAULT_STATUS.toString()))
            .andExpect(jsonPath("$.total").value(sameNumber(DEFAULT_TOTAL)));
    }

    @Test
    @Transactional
    void getNonExistingPurchase() throws Exception {
        // Get the purchase
        restPurchaseMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingPurchase() throws Exception {
        // Initialize the database
        insertedPurchase = purchaseRepository.saveAndFlush(purchase);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the purchase
        Purchase updatedPurchase = purchaseRepository.findById(purchase.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedPurchase are not directly saved in db
        em.detach(updatedPurchase);
        updatedPurchase.orderedAt(UPDATED_ORDERED_AT).total(UPDATED_TOTAL); // status and receivedAt are not writable here (RF6)
        PurchaseDTO purchaseDTO = purchaseMapper.toDto(updatedPurchase);

        restPurchaseMockMvc
            .perform(
                put(ENTITY_API_URL_ID, purchaseDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(purchaseDTO))
            )
            .andExpect(status().isOk());

        // Validate the Purchase in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedPurchaseToMatchAllProperties(updatedPurchase);
    }

    @Test
    @Transactional
    void putNonExistingPurchase() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        purchase.setId(longCount.incrementAndGet());

        // Create the Purchase
        PurchaseDTO purchaseDTO = purchaseMapper.toDto(purchase);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restPurchaseMockMvc
            .perform(
                put(ENTITY_API_URL_ID, purchaseDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(purchaseDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Purchase in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchPurchase() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        purchase.setId(longCount.incrementAndGet());

        // Create the Purchase
        PurchaseDTO purchaseDTO = purchaseMapper.toDto(purchase);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restPurchaseMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(purchaseDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Purchase in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamPurchase() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        purchase.setId(longCount.incrementAndGet());

        // Create the Purchase
        PurchaseDTO purchaseDTO = purchaseMapper.toDto(purchase);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restPurchaseMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(purchaseDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Purchase in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdatePurchaseWithPatch() throws Exception {
        // Initialize the database
        insertedPurchase = purchaseRepository.saveAndFlush(purchase);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the purchase using partial update
        Purchase partialUpdatedPurchase = new Purchase();
        partialUpdatedPurchase.setId(purchase.getId());

        partialUpdatedPurchase.total(UPDATED_TOTAL); // status is not writable here (RF6)

        restPurchaseMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedPurchase.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedPurchase))
            )
            .andExpect(status().isOk());

        // Validate the Purchase in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPurchaseUpdatableFieldsEquals(createUpdateProxyForBean(partialUpdatedPurchase, purchase), getPersistedPurchase(purchase));
    }

    @Test
    @Transactional
    void fullUpdatePurchaseWithPatch() throws Exception {
        // Initialize the database
        insertedPurchase = purchaseRepository.saveAndFlush(purchase);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the purchase using partial update
        Purchase partialUpdatedPurchase = new Purchase();
        partialUpdatedPurchase.setId(purchase.getId());

        partialUpdatedPurchase.orderedAt(UPDATED_ORDERED_AT).receivedAt(DEFAULT_RECEIVED_AT).status(DEFAULT_STATUS).total(UPDATED_TOTAL); // status and receivedAt are not writable here (RF6): they stay as they were

        restPurchaseMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedPurchase.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedPurchase))
            )
            .andExpect(status().isOk());

        // Validate the Purchase in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPurchaseUpdatableFieldsEquals(partialUpdatedPurchase, getPersistedPurchase(partialUpdatedPurchase));
    }

    @Test
    @Transactional
    void patchNonExistingPurchase() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        purchase.setId(longCount.incrementAndGet());

        // Create the Purchase
        PurchaseDTO purchaseDTO = purchaseMapper.toDto(purchase);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restPurchaseMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, purchaseDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(purchaseDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Purchase in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchPurchase() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        purchase.setId(longCount.incrementAndGet());

        // Create the Purchase
        PurchaseDTO purchaseDTO = purchaseMapper.toDto(purchase);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restPurchaseMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(purchaseDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Purchase in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamPurchase() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        purchase.setId(longCount.incrementAndGet());

        // Create the Purchase
        PurchaseDTO purchaseDTO = purchaseMapper.toDto(purchase);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restPurchaseMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(purchaseDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Purchase in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deletePurchase() throws Exception {
        // Initialize the database
        insertedPurchase = purchaseRepository.saveAndFlush(purchase);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the purchase
        restPurchaseMockMvc
            .perform(delete(ENTITY_API_URL_ID, purchase.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return purchaseRepository.count();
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

    protected Purchase getPersistedPurchase(Purchase purchase) {
        return purchaseRepository.findById(purchase.getId()).orElseThrow();
    }

    protected void assertPersistedPurchaseToMatchAllProperties(Purchase expectedPurchase) {
        assertPurchaseAllPropertiesEquals(expectedPurchase, getPersistedPurchase(expectedPurchase));
    }

    protected void assertPersistedPurchaseToMatchUpdatableProperties(Purchase expectedPurchase) {
        assertPurchaseAllUpdatablePropertiesEquals(expectedPurchase, getPersistedPurchase(expectedPurchase));
    }
}
