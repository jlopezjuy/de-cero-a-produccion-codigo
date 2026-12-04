package com.example.ministock.web.rest;

import static com.example.ministock.domain.StockMovementAsserts.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.ministock.IntegrationTest;
import com.example.ministock.domain.Product;
import com.example.ministock.domain.StockMovement;
import com.example.ministock.domain.User;
import com.example.ministock.domain.enumeration.MovementType;
import com.example.ministock.repository.StockMovementRepository;
import com.example.ministock.repository.UserRepository;
import com.example.ministock.service.StockMovementService;
import com.example.ministock.service.mapper.StockMovementMapper;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.ArrayList;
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
 * Integration tests for the {@link StockMovementResource} REST controller.
 */
@IntegrationTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc
@WithMockUser(authorities = "ROLE_ADMIN")
class StockMovementResourceIT {

    private static final MovementType DEFAULT_TYPE = MovementType.PURCHASE;
    private static final MovementType UPDATED_TYPE = MovementType.SALE;

    private static final Integer DEFAULT_QUANTITY = 1;
    private static final Integer UPDATED_QUANTITY = 2;
    private static final Integer SMALLER_QUANTITY = 1 - 1;

    private static final Integer DEFAULT_STOCK_AFTER = 0;
    private static final Integer UPDATED_STOCK_AFTER = 1;
    private static final Integer SMALLER_STOCK_AFTER = 0 - 1;

    private static final Instant DEFAULT_OCCURRED_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_OCCURRED_AT = Instant.ofEpochMilli(1702840529077L);

    private static final String DEFAULT_NOTE = "AAAAAAAAAA";
    private static final String UPDATED_NOTE = "BBBBBBBBBB";

    private static final String ENTITY_API_URL = "/api/stock-movements";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    @Autowired
    private ObjectMapper om;

    @Autowired
    private StockMovementRepository stockMovementRepository;

    @Autowired
    private UserRepository userRepository;

    @Mock
    private StockMovementRepository stockMovementRepositoryMock;

    @Autowired
    private StockMovementMapper stockMovementMapper;

    @Mock
    private StockMovementService stockMovementServiceMock;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restStockMovementMockMvc;

    private StockMovement stockMovement;

    private StockMovement insertedStockMovement;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static StockMovement createEntity(EntityManager em) {
        StockMovement stockMovement = new StockMovement()
            .type(DEFAULT_TYPE)
            .quantity(DEFAULT_QUANTITY)
            .stockAfter(DEFAULT_STOCK_AFTER)
            .occurredAt(DEFAULT_OCCURRED_AT)
            .note(DEFAULT_NOTE);
        // Add required entity
        Product product;
        if (TestUtil.findAll(em, Product.class).isEmpty()) {
            product = ProductResourceIT.createEntity(em);
            em.persist(product);
            em.flush();
        } else {
            product = TestUtil.findAll(em, Product.class).getFirst();
        }
        stockMovement.setProduct(product);
        return stockMovement;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static StockMovement createUpdatedEntity(EntityManager em) {
        StockMovement updatedStockMovement = new StockMovement()
            .type(UPDATED_TYPE)
            .quantity(UPDATED_QUANTITY)
            .stockAfter(UPDATED_STOCK_AFTER)
            .occurredAt(UPDATED_OCCURRED_AT)
            .note(UPDATED_NOTE);
        // Add required entity
        Product product;
        if (TestUtil.findAll(em, Product.class).isEmpty()) {
            product = ProductResourceIT.createUpdatedEntity(em);
            em.persist(product);
            em.flush();
        } else {
            product = TestUtil.findAll(em, Product.class).getFirst();
        }
        updatedStockMovement.setProduct(product);
        return updatedStockMovement;
    }

    @BeforeEach
    void initTest() {
        stockMovement = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedStockMovement != null) {
            stockMovementRepository.delete(insertedStockMovement);
            insertedStockMovement = null;
        }
    }

    @Test
    @Transactional
    void getAllStockMovements() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList
        restStockMovementMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(stockMovement.getId().intValue())))
            .andExpect(jsonPath("$.[*].type").value(hasItem(DEFAULT_TYPE.toString())))
            .andExpect(jsonPath("$.[*].quantity").value(hasItem(DEFAULT_QUANTITY)))
            .andExpect(jsonPath("$.[*].stockAfter").value(hasItem(DEFAULT_STOCK_AFTER)))
            .andExpect(jsonPath("$.[*].occurredAt").value(hasItem(DEFAULT_OCCURRED_AT.toString())))
            .andExpect(jsonPath("$.[*].note").value(hasItem(DEFAULT_NOTE)));
    }

    @SuppressWarnings({ "unchecked" })
    void getAllStockMovementsWithEagerRelationshipsIsEnabled() throws Exception {
        when(stockMovementServiceMock.findAllWithEagerRelationships(any())).thenReturn(new PageImpl(new ArrayList<>()));

        restStockMovementMockMvc.perform(get(ENTITY_API_URL + "?eagerload=true")).andExpect(status().isOk());

        verify(stockMovementServiceMock, times(1)).findAllWithEagerRelationships(any());
    }

    @SuppressWarnings({ "unchecked" })
    void getAllStockMovementsWithEagerRelationshipsIsNotEnabled() throws Exception {
        when(stockMovementServiceMock.findAllWithEagerRelationships(any())).thenReturn(new PageImpl(new ArrayList<>()));

        restStockMovementMockMvc.perform(get(ENTITY_API_URL + "?eagerload=false")).andExpect(status().isOk());
        verify(stockMovementRepositoryMock, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @Transactional
    void getStockMovement() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get the stockMovement
        restStockMovementMockMvc
            .perform(get(ENTITY_API_URL_ID, stockMovement.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(stockMovement.getId().intValue()))
            .andExpect(jsonPath("$.type").value(DEFAULT_TYPE.toString()))
            .andExpect(jsonPath("$.quantity").value(DEFAULT_QUANTITY))
            .andExpect(jsonPath("$.stockAfter").value(DEFAULT_STOCK_AFTER))
            .andExpect(jsonPath("$.occurredAt").value(DEFAULT_OCCURRED_AT.toString()))
            .andExpect(jsonPath("$.note").value(DEFAULT_NOTE));
    }

    @Test
    @Transactional
    void getStockMovementsByIdFiltering() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        Long id = stockMovement.getId();

        defaultStockMovementFiltering("id.equals=" + id, "id.notEquals=" + id);

        defaultStockMovementFiltering("id.greaterThanOrEqual=" + id, "id.greaterThan=" + id);

        defaultStockMovementFiltering("id.lessThanOrEqual=" + id, "id.lessThan=" + id);
    }

    @Test
    @Transactional
    void getAllStockMovementsByTypeIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where type equals to
        defaultStockMovementFiltering("type.equals=" + DEFAULT_TYPE, "type.equals=" + UPDATED_TYPE);
    }

    @Test
    @Transactional
    void getAllStockMovementsByTypeIsInShouldWork() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where type in
        defaultStockMovementFiltering("type.in=" + DEFAULT_TYPE + "," + UPDATED_TYPE, "type.in=" + UPDATED_TYPE);
    }

    @Test
    @Transactional
    void getAllStockMovementsByTypeIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where type is not null
        defaultStockMovementFiltering("type.specified=true", "type.specified=false");
    }

    @Test
    @Transactional
    void getAllStockMovementsByQuantityIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where quantity equals to
        defaultStockMovementFiltering("quantity.equals=" + DEFAULT_QUANTITY, "quantity.equals=" + UPDATED_QUANTITY);
    }

    @Test
    @Transactional
    void getAllStockMovementsByQuantityIsInShouldWork() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where quantity in
        defaultStockMovementFiltering("quantity.in=" + DEFAULT_QUANTITY + "," + UPDATED_QUANTITY, "quantity.in=" + UPDATED_QUANTITY);
    }

    @Test
    @Transactional
    void getAllStockMovementsByQuantityIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where quantity is not null
        defaultStockMovementFiltering("quantity.specified=true", "quantity.specified=false");
    }

    @Test
    @Transactional
    void getAllStockMovementsByQuantityIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where quantity is greater than or equal to
        defaultStockMovementFiltering("quantity.greaterThanOrEqual=" + DEFAULT_QUANTITY, "quantity.greaterThanOrEqual=" + UPDATED_QUANTITY);
    }

    @Test
    @Transactional
    void getAllStockMovementsByQuantityIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where quantity is less than or equal to
        defaultStockMovementFiltering("quantity.lessThanOrEqual=" + DEFAULT_QUANTITY, "quantity.lessThanOrEqual=" + SMALLER_QUANTITY);
    }

    @Test
    @Transactional
    void getAllStockMovementsByQuantityIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where quantity is less than
        defaultStockMovementFiltering("quantity.lessThan=" + UPDATED_QUANTITY, "quantity.lessThan=" + DEFAULT_QUANTITY);
    }

    @Test
    @Transactional
    void getAllStockMovementsByQuantityIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where quantity is greater than
        defaultStockMovementFiltering("quantity.greaterThan=" + SMALLER_QUANTITY, "quantity.greaterThan=" + DEFAULT_QUANTITY);
    }

    @Test
    @Transactional
    void getAllStockMovementsByStockAfterIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where stockAfter equals to
        defaultStockMovementFiltering("stockAfter.equals=" + DEFAULT_STOCK_AFTER, "stockAfter.equals=" + UPDATED_STOCK_AFTER);
    }

    @Test
    @Transactional
    void getAllStockMovementsByStockAfterIsInShouldWork() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where stockAfter in
        defaultStockMovementFiltering(
            "stockAfter.in=" + DEFAULT_STOCK_AFTER + "," + UPDATED_STOCK_AFTER,
            "stockAfter.in=" + UPDATED_STOCK_AFTER
        );
    }

    @Test
    @Transactional
    void getAllStockMovementsByStockAfterIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where stockAfter is not null
        defaultStockMovementFiltering("stockAfter.specified=true", "stockAfter.specified=false");
    }

    @Test
    @Transactional
    void getAllStockMovementsByStockAfterIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where stockAfter is greater than or equal to
        defaultStockMovementFiltering(
            "stockAfter.greaterThanOrEqual=" + DEFAULT_STOCK_AFTER,
            "stockAfter.greaterThanOrEqual=" + UPDATED_STOCK_AFTER
        );
    }

    @Test
    @Transactional
    void getAllStockMovementsByStockAfterIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where stockAfter is less than or equal to
        defaultStockMovementFiltering(
            "stockAfter.lessThanOrEqual=" + DEFAULT_STOCK_AFTER,
            "stockAfter.lessThanOrEqual=" + SMALLER_STOCK_AFTER
        );
    }

    @Test
    @Transactional
    void getAllStockMovementsByStockAfterIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where stockAfter is less than
        defaultStockMovementFiltering("stockAfter.lessThan=" + UPDATED_STOCK_AFTER, "stockAfter.lessThan=" + DEFAULT_STOCK_AFTER);
    }

    @Test
    @Transactional
    void getAllStockMovementsByStockAfterIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where stockAfter is greater than
        defaultStockMovementFiltering("stockAfter.greaterThan=" + SMALLER_STOCK_AFTER, "stockAfter.greaterThan=" + DEFAULT_STOCK_AFTER);
    }

    @Test
    @Transactional
    void getAllStockMovementsByOccurredAtIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where occurredAt equals to
        defaultStockMovementFiltering("occurredAt.equals=" + DEFAULT_OCCURRED_AT, "occurredAt.equals=" + UPDATED_OCCURRED_AT);
    }

    @Test
    @Transactional
    void getAllStockMovementsByOccurredAtIsInShouldWork() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where occurredAt in
        defaultStockMovementFiltering(
            "occurredAt.in=" + DEFAULT_OCCURRED_AT + "," + UPDATED_OCCURRED_AT,
            "occurredAt.in=" + UPDATED_OCCURRED_AT
        );
    }

    @Test
    @Transactional
    void getAllStockMovementsByOccurredAtIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where occurredAt is not null
        defaultStockMovementFiltering("occurredAt.specified=true", "occurredAt.specified=false");
    }

    @Test
    @Transactional
    void getAllStockMovementsByNoteIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where note equals to
        defaultStockMovementFiltering("note.equals=" + DEFAULT_NOTE, "note.equals=" + UPDATED_NOTE);
    }

    @Test
    @Transactional
    void getAllStockMovementsByNoteIsInShouldWork() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where note in
        defaultStockMovementFiltering("note.in=" + DEFAULT_NOTE + "," + UPDATED_NOTE, "note.in=" + UPDATED_NOTE);
    }

    @Test
    @Transactional
    void getAllStockMovementsByNoteIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where note is not null
        defaultStockMovementFiltering("note.specified=true", "note.specified=false");
    }

    @Test
    @Transactional
    void getAllStockMovementsByNoteContainsSomething() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where note contains
        defaultStockMovementFiltering("note.contains=" + DEFAULT_NOTE, "note.contains=" + UPDATED_NOTE);
    }

    @Test
    @Transactional
    void getAllStockMovementsByNoteNotContainsSomething() throws Exception {
        // Initialize the database
        insertedStockMovement = stockMovementRepository.saveAndFlush(stockMovement);

        // Get all the stockMovementList where note does not contain
        defaultStockMovementFiltering("note.doesNotContain=" + UPDATED_NOTE, "note.doesNotContain=" + DEFAULT_NOTE);
    }

    @Test
    @Transactional
    void getAllStockMovementsByProductIsEqualToSomething() throws Exception {
        Product product;
        if (TestUtil.findAll(em, Product.class).isEmpty()) {
            stockMovementRepository.saveAndFlush(stockMovement);
            product = ProductResourceIT.createEntity(em);
        } else {
            product = TestUtil.findAll(em, Product.class).getFirst();
        }
        em.persist(product);
        em.flush();
        stockMovement.setProduct(product);
        stockMovementRepository.saveAndFlush(stockMovement);
        Long productId = product.getId();
        // Get all the stockMovementList where product equals to productId
        defaultStockMovementShouldBeFound("productId.equals=" + productId);

        // Get all the stockMovementList where product equals to (productId + 1)
        defaultStockMovementShouldNotBeFound("productId.equals=" + (productId + 1));
    }

    @Test
    @Transactional
    void getAllStockMovementsByCreatedByIsEqualToSomething() throws Exception {
        User createdBy;
        if (TestUtil.findAll(em, User.class).isEmpty()) {
            stockMovementRepository.saveAndFlush(stockMovement);
            createdBy = UserResourceIT.createEntity();
        } else {
            createdBy = TestUtil.findAll(em, User.class).getFirst();
        }
        em.persist(createdBy);
        em.flush();
        stockMovement.setCreatedBy(createdBy);
        stockMovementRepository.saveAndFlush(stockMovement);
        Long createdById = createdBy.getId();
        // Get all the stockMovementList where createdBy equals to createdById
        defaultStockMovementShouldBeFound("createdById.equals=" + createdById);

        // Get all the stockMovementList where createdBy equals to (createdById + 1)
        defaultStockMovementShouldNotBeFound("createdById.equals=" + (createdById + 1));
    }

    private void defaultStockMovementFiltering(String shouldBeFound, String shouldNotBeFound) throws Exception {
        defaultStockMovementShouldBeFound(shouldBeFound);
        defaultStockMovementShouldNotBeFound(shouldNotBeFound);
    }

    /**
     * Executes the search, and checks that the default entity is returned.
     */
    private void defaultStockMovementShouldBeFound(String filter) throws Exception {
        restStockMovementMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(stockMovement.getId().intValue())))
            .andExpect(jsonPath("$.[*].type").value(hasItem(DEFAULT_TYPE.toString())))
            .andExpect(jsonPath("$.[*].quantity").value(hasItem(DEFAULT_QUANTITY)))
            .andExpect(jsonPath("$.[*].stockAfter").value(hasItem(DEFAULT_STOCK_AFTER)))
            .andExpect(jsonPath("$.[*].occurredAt").value(hasItem(DEFAULT_OCCURRED_AT.toString())))
            .andExpect(jsonPath("$.[*].note").value(hasItem(DEFAULT_NOTE)));

        // Check, that the count call also returns 1
        restStockMovementMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("1"));
    }

    /**
     * Executes the search, and checks that the default entity is not returned.
     */
    private void defaultStockMovementShouldNotBeFound(String filter) throws Exception {
        restStockMovementMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        // Check, that the count call also returns 0
        restStockMovementMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("0"));
    }

    @Test
    @Transactional
    void getNonExistingStockMovement() throws Exception {
        // Get the stockMovement
        restStockMovementMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    protected long getRepositoryCount() {
        return stockMovementRepository.count();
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

    protected StockMovement getPersistedStockMovement(StockMovement stockMovement) {
        return stockMovementRepository.findById(stockMovement.getId()).orElseThrow();
    }

    protected void assertPersistedStockMovementToMatchAllProperties(StockMovement expectedStockMovement) {
        assertStockMovementAllPropertiesEquals(expectedStockMovement, getPersistedStockMovement(expectedStockMovement));
    }

    protected void assertPersistedStockMovementToMatchUpdatableProperties(StockMovement expectedStockMovement) {
        assertStockMovementAllUpdatablePropertiesEquals(expectedStockMovement, getPersistedStockMovement(expectedStockMovement));
    }
}
