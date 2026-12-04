package com.example.ministock.web.rest;

import com.example.ministock.domain.Category;
import com.example.ministock.domain.Product;
import com.example.ministock.domain.User;
import com.example.ministock.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Test data for the stock rules. These tests are not @Transactional on purpose: the rules are about what is
 * committed (or not) by one request, so every fixture commits and {@link #clean()} removes what the tests left.
 */
class StockFixtures {

    private final EntityManager em;
    private final TransactionTemplate tx;
    private final UserRepository users;
    private int counter;

    StockFixtures(EntityManager em, PlatformTransactionManager transactionManager, UserRepository users) {
        this.em = em;
        this.tx = new TransactionTemplate(transactionManager);
        this.users = users;
    }

    <T> T inTx(java.util.function.Supplier<T> work) {
        return tx.execute(status -> work.get());
    }

    void inTx(Runnable work) {
        tx.executeWithoutResult(status -> work.run());
    }

    /** A product with the given stock and price, in its own category. */
    Long product(int stock, String price) {
        return inTx(() -> {
            int n = ++counter;
            Category category = new Category().name("Category " + n + "-" + System.nanoTime() % 100000);
            em.persist(category);
            Product product = new Product()
                .sku("SKU-" + n + "-" + System.nanoTime() % 100000)
                .name("Product " + n)
                .salePrice(new BigDecimal(price))
                .costPrice(new BigDecimal("1.00"))
                .stock(stock)
                .minStock(5)
                .active(true)
                .category(category);
            em.persist(product);
            return product.getId();
        });
    }

    void deactivate(Long productId) {
        inTx(() -> em.find(Product.class, productId).active(false));
    }

    /** A user that exists in the database, as a real seller would. */
    User user(String login) {
        return inTx(() ->
            users
                .findOneByLogin(login)
                .orElseGet(() -> {
                    User user = UserResourceIT.createEntity();
                    user.setLogin(login);
                    return users.save(user);
                })
        );
    }

    int stockOf(Long productId) {
        return inTx(() -> {
            em.clear();
            return em.find(Product.class, productId).getStock();
        });
    }

    BigDecimal salePriceOf(Long productId) {
        return inTx(() -> {
            em.clear();
            return em.find(Product.class, productId).getSalePrice();
        });
    }

    long count(Class<?> entity) {
        return inTx(() -> em.createQuery("select count(e) from " + entity.getSimpleName() + " e", Long.class).getSingleResult());
    }

    <T> List<T> all(Class<T> entity) {
        return inTx(() -> {
            em.clear();
            return em.createQuery("select e from " + entity.getSimpleName() + " e order by e.id", entity).getResultList();
        });
    }

    /** Who made each stock movement, oldest first. Read in a transaction: the user is a lazy reference. */
    List<String> creators() {
        return inTx(() -> em.createQuery("select m.createdBy.login from StockMovement m order by m.id", String.class).getResultList());
    }

    /** Removes everything the stock tests commit, children first. */
    void clean() {
        inTx(() -> {
            for (String entity : List.of("StockMovement", "SaleItem", "Sale", "PurchaseItem", "Purchase", "Product", "Category", "Supplier")) {
                em.createQuery("delete from " + entity).executeUpdate();
            }
            em.createQuery("delete from User u where u.login like 'seller%' or u.login like 'cashier%' or u.login = 'an-admin'").executeUpdate();
        });
    }
}
