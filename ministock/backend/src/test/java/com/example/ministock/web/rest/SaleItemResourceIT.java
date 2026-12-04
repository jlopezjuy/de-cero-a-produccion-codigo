package com.example.ministock.web.rest;

import static com.example.ministock.domain.SaleItemAsserts.*;
import static com.example.ministock.web.rest.TestUtil.createUpdateProxyForBean;
import static com.example.ministock.web.rest.TestUtil.sameNumber;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.ministock.IntegrationTest;
import com.example.ministock.domain.Product;
import com.example.ministock.domain.Sale;
import com.example.ministock.domain.SaleItem;
import com.example.ministock.repository.SaleItemRepository;
import com.example.ministock.service.SaleItemService;
import com.example.ministock.service.dto.SaleItemDTO;
import com.example.ministock.service.mapper.SaleItemMapper;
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
 * Integration tests for the {@link SaleItemResource} REST controller.
 */
/*
 * The generic writes of this entity are closed in SecurityConfiguration (they would skip the stock rules), so the generated create, update, patch and delete tests were removed. Writing sales is covered by CheckoutIT and AccessRulesIT.
 */
@IntegrationTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc
@WithMockUser(authorities = "ROLE_ADMIN")
class SaleItemResourceIT {

    private static final Integer DEFAULT_QUANTITY = 1;
    private static final Integer UPDATED_QUANTITY = 2;

    private static final BigDecimal DEFAULT_UNIT_PRICE = new BigDecimal(0);
    private static final BigDecimal UPDATED_UNIT_PRICE = new BigDecimal(1);

    private static final String ENTITY_API_URL = "/api/sale-items";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private SaleItemRepository saleItemRepository;

    @Mock
    private SaleItemRepository saleItemRepositoryMock;

    @Autowired
    private SaleItemMapper saleItemMapper;

    @Mock
    private SaleItemService saleItemServiceMock;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restSaleItemMockMvc;

    private SaleItem saleItem;

    private SaleItem insertedSaleItem;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static SaleItem createEntity(EntityManager em) {
        SaleItem saleItem = new SaleItem().quantity(DEFAULT_QUANTITY).unitPrice(DEFAULT_UNIT_PRICE);
        // Add required entity
        Sale sale;
        if (TestUtil.findAll(em, Sale.class).isEmpty()) {
            sale = SaleResourceIT.createEntity(em);
            em.persist(sale);
            em.flush();
        } else {
            sale = TestUtil.findAll(em, Sale.class).getFirst();
        }
        saleItem.setSale(sale);
        // Add required entity
        Product product;
        if (TestUtil.findAll(em, Product.class).isEmpty()) {
            product = ProductResourceIT.createEntity(em);
            em.persist(product);
            em.flush();
        } else {
            product = TestUtil.findAll(em, Product.class).getFirst();
        }
        saleItem.setProduct(product);
        return saleItem;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static SaleItem createUpdatedEntity(EntityManager em) {
        SaleItem updatedSaleItem = new SaleItem().quantity(UPDATED_QUANTITY).unitPrice(UPDATED_UNIT_PRICE);
        // Add required entity
        Sale sale;
        if (TestUtil.findAll(em, Sale.class).isEmpty()) {
            sale = SaleResourceIT.createUpdatedEntity(em);
            em.persist(sale);
            em.flush();
        } else {
            sale = TestUtil.findAll(em, Sale.class).getFirst();
        }
        updatedSaleItem.setSale(sale);
        // Add required entity
        Product product;
        if (TestUtil.findAll(em, Product.class).isEmpty()) {
            product = ProductResourceIT.createUpdatedEntity(em);
            em.persist(product);
            em.flush();
        } else {
            product = TestUtil.findAll(em, Product.class).getFirst();
        }
        updatedSaleItem.setProduct(product);
        return updatedSaleItem;
    }

    @BeforeEach
    void initTest() {
        saleItem = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedSaleItem != null) {
            saleItemRepository.delete(insertedSaleItem);
            insertedSaleItem = null;
        }
    }

    @Test
    @Transactional
    void getAllSaleItems() throws Exception {
        // Initialize the database
        insertedSaleItem = saleItemRepository.saveAndFlush(saleItem);

        // Get all the saleItemList
        restSaleItemMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(saleItem.getId().intValue())))
            .andExpect(jsonPath("$.[*].quantity").value(hasItem(DEFAULT_QUANTITY)))
            .andExpect(jsonPath("$.[*].unitPrice").value(hasItem(sameNumber(DEFAULT_UNIT_PRICE))));
    }

    @SuppressWarnings({ "unchecked" })
    void getAllSaleItemsWithEagerRelationshipsIsEnabled() throws Exception {
        when(saleItemServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restSaleItemMockMvc.perform(get(ENTITY_API_URL + "?eagerload=true")).andExpect(status().isOk());

        verify(saleItemServiceMock, times(1)).findAllWithEagerRelationships();
    }

    @SuppressWarnings({ "unchecked" })
    void getAllSaleItemsWithEagerRelationshipsIsNotEnabled() throws Exception {
        when(saleItemServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restSaleItemMockMvc.perform(get(ENTITY_API_URL + "?eagerload=false")).andExpect(status().isOk());
        verify(saleItemRepositoryMock, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @Transactional
    void getSaleItem() throws Exception {
        // Initialize the database
        insertedSaleItem = saleItemRepository.saveAndFlush(saleItem);

        // Get the saleItem
        restSaleItemMockMvc
            .perform(get(ENTITY_API_URL_ID, saleItem.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(saleItem.getId().intValue()))
            .andExpect(jsonPath("$.quantity").value(DEFAULT_QUANTITY))
            .andExpect(jsonPath("$.unitPrice").value(sameNumber(DEFAULT_UNIT_PRICE)));
    }

    @Test
    @Transactional
    void getNonExistingSaleItem() throws Exception {
        // Get the saleItem
        restSaleItemMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    protected long getRepositoryCount() {
        return saleItemRepository.count();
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

    protected SaleItem getPersistedSaleItem(SaleItem saleItem) {
        return saleItemRepository.findById(saleItem.getId()).orElseThrow();
    }

    protected void assertPersistedSaleItemToMatchAllProperties(SaleItem expectedSaleItem) {
        assertSaleItemAllPropertiesEquals(expectedSaleItem, getPersistedSaleItem(expectedSaleItem));
    }

    protected void assertPersistedSaleItemToMatchUpdatableProperties(SaleItem expectedSaleItem) {
        assertSaleItemAllUpdatablePropertiesEquals(expectedSaleItem, getPersistedSaleItem(expectedSaleItem));
    }
}
