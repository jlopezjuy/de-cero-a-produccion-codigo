package com.example.ministock.web.rest;

import static com.example.ministock.domain.PurchaseItemAsserts.*;
import static com.example.ministock.web.rest.TestUtil.createUpdateProxyForBean;
import static com.example.ministock.web.rest.TestUtil.sameNumber;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.ministock.IntegrationTest;
import com.example.ministock.domain.Product;
import com.example.ministock.domain.Purchase;
import com.example.ministock.domain.PurchaseItem;
import com.example.ministock.repository.PurchaseItemRepository;
import com.example.ministock.service.PurchaseItemService;
import com.example.ministock.service.dto.PurchaseItemDTO;
import com.example.ministock.service.mapper.PurchaseItemMapper;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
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
 * Integration tests for the {@link PurchaseItemResource} REST controller.
 */
@IntegrationTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc
@WithMockUser(authorities = "ROLE_ADMIN")
class PurchaseItemResourceIT {

    private static final Integer DEFAULT_QUANTITY = 1;
    private static final Integer UPDATED_QUANTITY = 2;

    private static final BigDecimal DEFAULT_UNIT_COST = new BigDecimal(0);
    private static final BigDecimal UPDATED_UNIT_COST = new BigDecimal(1);

    private static final String ENTITY_API_URL = "/api/purchase-items";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private PurchaseItemRepository purchaseItemRepository;

    @Mock
    private PurchaseItemRepository purchaseItemRepositoryMock;

    @Autowired
    private PurchaseItemMapper purchaseItemMapper;

    @Mock
    private PurchaseItemService purchaseItemServiceMock;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restPurchaseItemMockMvc;

    private PurchaseItem purchaseItem;

    private PurchaseItem insertedPurchaseItem;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static PurchaseItem createEntity(EntityManager em) {
        PurchaseItem purchaseItem = new PurchaseItem().quantity(DEFAULT_QUANTITY).unitCost(DEFAULT_UNIT_COST);
        // Add required entity
        Purchase purchase;
        if (TestUtil.findAll(em, Purchase.class).isEmpty()) {
            purchase = PurchaseResourceIT.createEntity(em);
            em.persist(purchase);
            em.flush();
        } else {
            purchase = TestUtil.findAll(em, Purchase.class).getFirst();
        }
        purchaseItem.setPurchase(purchase);
        // Add required entity
        Product product;
        if (TestUtil.findAll(em, Product.class).isEmpty()) {
            product = ProductResourceIT.createEntity(em);
            em.persist(product);
            em.flush();
        } else {
            product = TestUtil.findAll(em, Product.class).getFirst();
        }
        purchaseItem.setProduct(product);
        return purchaseItem;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static PurchaseItem createUpdatedEntity(EntityManager em) {
        PurchaseItem updatedPurchaseItem = new PurchaseItem().quantity(UPDATED_QUANTITY).unitCost(UPDATED_UNIT_COST);
        // Add required entity
        Purchase purchase;
        if (TestUtil.findAll(em, Purchase.class).isEmpty()) {
            purchase = PurchaseResourceIT.createUpdatedEntity(em);
            em.persist(purchase);
            em.flush();
        } else {
            purchase = TestUtil.findAll(em, Purchase.class).getFirst();
        }
        updatedPurchaseItem.setPurchase(purchase);
        // Add required entity
        Product product;
        if (TestUtil.findAll(em, Product.class).isEmpty()) {
            product = ProductResourceIT.createUpdatedEntity(em);
            em.persist(product);
            em.flush();
        } else {
            product = TestUtil.findAll(em, Product.class).getFirst();
        }
        updatedPurchaseItem.setProduct(product);
        return updatedPurchaseItem;
    }

    @BeforeEach
    void initTest() {
        purchaseItem = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedPurchaseItem != null) {
            purchaseItemRepository.deleteById(insertedPurchaseItem.getId());
            insertedPurchaseItem = null;
        }
    }

    @Test
    @Transactional
    void createPurchaseItem() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the PurchaseItem
        PurchaseItemDTO purchaseItemDTO = purchaseItemMapper.toDto(purchaseItem);
        var returnedPurchaseItemDTO = om.readValue(
            restPurchaseItemMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(purchaseItemDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            PurchaseItemDTO.class
        );

        // Validate the PurchaseItem in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedPurchaseItem = purchaseItemMapper.toEntity(returnedPurchaseItemDTO);
        assertPurchaseItemUpdatableFieldsEquals(returnedPurchaseItem, getPersistedPurchaseItem(returnedPurchaseItem));

        insertedPurchaseItem = returnedPurchaseItem;
    }

    @Test
    @Transactional
    void createPurchaseItemWithExistingId() throws Exception {
        // Create the PurchaseItem with an existing ID
        purchaseItem.setId(1L);
        PurchaseItemDTO purchaseItemDTO = purchaseItemMapper.toDto(purchaseItem);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restPurchaseItemMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(purchaseItemDTO)))
            .andExpect(status().isBadRequest());

        // Validate the PurchaseItem in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkQuantityIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        purchaseItem.setQuantity(null);

        // Create the PurchaseItem, which fails.
        PurchaseItemDTO purchaseItemDTO = purchaseItemMapper.toDto(purchaseItem);

        restPurchaseItemMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(purchaseItemDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkUnitCostIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        purchaseItem.setUnitCost(null);

        // Create the PurchaseItem, which fails.
        PurchaseItemDTO purchaseItemDTO = purchaseItemMapper.toDto(purchaseItem);

        restPurchaseItemMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(purchaseItemDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllPurchaseItems() throws Exception {
        // Initialize the database
        insertedPurchaseItem = purchaseItemRepository.saveAndFlush(purchaseItem);

        // Get all the purchaseItemList
        restPurchaseItemMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(purchaseItem.getId().intValue())))
            .andExpect(jsonPath("$.[*].quantity").value(hasItem(DEFAULT_QUANTITY)))
            .andExpect(jsonPath("$.[*].unitCost").value(hasItem(sameNumber(DEFAULT_UNIT_COST))));
    }

    @SuppressWarnings({ "unchecked" })
    void getAllPurchaseItemsWithEagerRelationshipsIsEnabled() throws Exception {
        when(purchaseItemServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restPurchaseItemMockMvc.perform(get(ENTITY_API_URL + "?eagerload=true")).andExpect(status().isOk());

        verify(purchaseItemServiceMock, times(1)).findAllWithEagerRelationships();
    }

    @SuppressWarnings({ "unchecked" })
    void getAllPurchaseItemsWithEagerRelationshipsIsNotEnabled() throws Exception {
        when(purchaseItemServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restPurchaseItemMockMvc.perform(get(ENTITY_API_URL + "?eagerload=false")).andExpect(status().isOk());
        verify(purchaseItemRepositoryMock, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @Transactional
    void getPurchaseItem() throws Exception {
        // Initialize the database
        insertedPurchaseItem = purchaseItemRepository.saveAndFlush(purchaseItem);

        // Get the purchaseItem
        restPurchaseItemMockMvc
            .perform(get(ENTITY_API_URL_ID, purchaseItem.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(purchaseItem.getId().intValue()))
            .andExpect(jsonPath("$.quantity").value(DEFAULT_QUANTITY))
            .andExpect(jsonPath("$.unitCost").value(sameNumber(DEFAULT_UNIT_COST)));
    }

    @Test
    @Transactional
    void getNonExistingPurchaseItem() throws Exception {
        // Get the purchaseItem
        restPurchaseItemMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingPurchaseItem() throws Exception {
        // Initialize the database
        insertedPurchaseItem = purchaseItemRepository.saveAndFlush(purchaseItem);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the purchaseItem
        PurchaseItem updatedPurchaseItem = purchaseItemRepository.findById(purchaseItem.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedPurchaseItem are not directly saved in db
        em.detach(updatedPurchaseItem);
        updatedPurchaseItem.quantity(UPDATED_QUANTITY).unitCost(UPDATED_UNIT_COST);
        PurchaseItemDTO purchaseItemDTO = purchaseItemMapper.toDto(updatedPurchaseItem);

        restPurchaseItemMockMvc
            .perform(
                put(ENTITY_API_URL_ID, purchaseItemDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(purchaseItemDTO))
            )
            .andExpect(status().isOk());

        // Validate the PurchaseItem in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedPurchaseItemToMatchAllProperties(updatedPurchaseItem);
    }

    @Test
    @Transactional
    void putNonExistingPurchaseItem() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        purchaseItem.setId(longCount.incrementAndGet());

        // Create the PurchaseItem
        PurchaseItemDTO purchaseItemDTO = purchaseItemMapper.toDto(purchaseItem);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restPurchaseItemMockMvc
            .perform(
                put(ENTITY_API_URL_ID, purchaseItemDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(purchaseItemDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the PurchaseItem in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchPurchaseItem() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        purchaseItem.setId(longCount.incrementAndGet());

        // Create the PurchaseItem
        PurchaseItemDTO purchaseItemDTO = purchaseItemMapper.toDto(purchaseItem);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restPurchaseItemMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(purchaseItemDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the PurchaseItem in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamPurchaseItem() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        purchaseItem.setId(longCount.incrementAndGet());

        // Create the PurchaseItem
        PurchaseItemDTO purchaseItemDTO = purchaseItemMapper.toDto(purchaseItem);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restPurchaseItemMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(purchaseItemDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the PurchaseItem in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdatePurchaseItemWithPatch() throws Exception {
        // Initialize the database
        insertedPurchaseItem = purchaseItemRepository.saveAndFlush(purchaseItem);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the purchaseItem using partial update
        PurchaseItem partialUpdatedPurchaseItem = new PurchaseItem();
        partialUpdatedPurchaseItem.setId(purchaseItem.getId());

        partialUpdatedPurchaseItem.quantity(UPDATED_QUANTITY);

        restPurchaseItemMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedPurchaseItem.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedPurchaseItem))
            )
            .andExpect(status().isOk());

        // Validate the PurchaseItem in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPurchaseItemUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedPurchaseItem, purchaseItem),
            getPersistedPurchaseItem(purchaseItem)
        );
    }

    @Test
    @Transactional
    void fullUpdatePurchaseItemWithPatch() throws Exception {
        // Initialize the database
        insertedPurchaseItem = purchaseItemRepository.saveAndFlush(purchaseItem);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the purchaseItem using partial update
        PurchaseItem partialUpdatedPurchaseItem = new PurchaseItem();
        partialUpdatedPurchaseItem.setId(purchaseItem.getId());

        partialUpdatedPurchaseItem.quantity(UPDATED_QUANTITY).unitCost(UPDATED_UNIT_COST);

        restPurchaseItemMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedPurchaseItem.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedPurchaseItem))
            )
            .andExpect(status().isOk());

        // Validate the PurchaseItem in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPurchaseItemUpdatableFieldsEquals(partialUpdatedPurchaseItem, getPersistedPurchaseItem(partialUpdatedPurchaseItem));
    }

    @Test
    @Transactional
    void patchNonExistingPurchaseItem() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        purchaseItem.setId(longCount.incrementAndGet());

        // Create the PurchaseItem
        PurchaseItemDTO purchaseItemDTO = purchaseItemMapper.toDto(purchaseItem);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restPurchaseItemMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, purchaseItemDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(purchaseItemDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the PurchaseItem in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchPurchaseItem() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        purchaseItem.setId(longCount.incrementAndGet());

        // Create the PurchaseItem
        PurchaseItemDTO purchaseItemDTO = purchaseItemMapper.toDto(purchaseItem);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restPurchaseItemMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(purchaseItemDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the PurchaseItem in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamPurchaseItem() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        purchaseItem.setId(longCount.incrementAndGet());

        // Create the PurchaseItem
        PurchaseItemDTO purchaseItemDTO = purchaseItemMapper.toDto(purchaseItem);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restPurchaseItemMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(purchaseItemDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the PurchaseItem in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deletePurchaseItem() throws Exception {
        // Initialize the database
        insertedPurchaseItem = purchaseItemRepository.saveAndFlush(purchaseItem);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the purchaseItem
        restPurchaseItemMockMvc
            .perform(delete(ENTITY_API_URL_ID, purchaseItem.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return purchaseItemRepository.count();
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

    protected PurchaseItem getPersistedPurchaseItem(PurchaseItem purchaseItem) {
        return purchaseItemRepository.findById(purchaseItem.getId()).orElseThrow();
    }

    protected void assertPersistedPurchaseItemToMatchAllProperties(PurchaseItem expectedPurchaseItem) {
        assertPurchaseItemAllPropertiesEquals(expectedPurchaseItem, getPersistedPurchaseItem(expectedPurchaseItem));
    }

    protected void assertPersistedPurchaseItemToMatchUpdatableProperties(PurchaseItem expectedPurchaseItem) {
        assertPurchaseItemAllUpdatablePropertiesEquals(expectedPurchaseItem, getPersistedPurchaseItem(expectedPurchaseItem));
    }
}
