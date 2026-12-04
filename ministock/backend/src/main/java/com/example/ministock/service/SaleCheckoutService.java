package com.example.ministock.service;

import com.example.ministock.domain.Customer;
import com.example.ministock.domain.Product;
import com.example.ministock.domain.Sale;
import com.example.ministock.domain.SaleItem;
import com.example.ministock.domain.User;
import com.example.ministock.domain.enumeration.MovementType;
import com.example.ministock.domain.enumeration.SaleStatus;
import com.example.ministock.repository.CustomerRepository;
import com.example.ministock.repository.SaleItemRepository;
import com.example.ministock.repository.SaleRepository;
import com.example.ministock.service.dto.CheckoutRequest;
import com.example.ministock.service.dto.SaleDTO;
import com.example.ministock.service.mapper.SaleMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * RF1-RF4, RF7: charging a sale is one transaction. It checks the stock, creates the sale and its items, takes the
 * stock out and writes the movements. If any step fails, nothing stays. When two sellers race for the last unit,
 * the optimistic lock on the product lets one of them win and answers the other with 409.
 */
@Service
@Transactional
public class SaleCheckoutService {

    private final StockOperations operations;
    private final StockLedger ledger;
    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final CustomerRepository customerRepository;
    private final SaleMapper saleMapper;

    SaleCheckoutService(
        StockOperations operations,
        StockLedger ledger,
        SaleRepository saleRepository,
        SaleItemRepository saleItemRepository,
        CustomerRepository customerRepository,
        SaleMapper saleMapper
    ) {
        this.operations = operations;
        this.ledger = ledger;
        this.saleRepository = saleRepository;
        this.saleItemRepository = saleItemRepository;
        this.customerRepository = customerRepository;
        this.saleMapper = saleMapper;
    }

    public SaleDTO checkout(CheckoutRequest request) {
        User seller = operations.currentUserOrFail();
        Customer customer = request.customerId() == null
            ? null
            : customerRepository
                .findById(request.customerId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer " + request.customerId() + " does not exist."));

        // The same product on two lines counts once against the stock. Sorted by id so every sale touches products in the same order.
        Map<Long, Integer> quantities = new TreeMap<>();
        request.items().forEach(line -> quantities.merge(line.productId(), line.quantity(), Integer::sum));

        Sale sale = saleRepository.save(
            new Sale().soldAt(Instant.now()).status(SaleStatus.COMPLETED).paymentMethod(request.paymentMethod()).total(BigDecimal.ZERO).seller(seller).customer(customer)
        );
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> line : quantities.entrySet()) {
            Product product = operations.product(line.getKey());
            if (!Boolean.TRUE.equals(product.getActive())) {
                throw new StockConflictException("productinactive", "Product " + product.getSku() + " is not for sale.");
            }
            int quantity = line.getValue();
            // RF7: the price is copied, so a later price change does not alter this sale.
            saleItemRepository.save(new SaleItem().sale(sale).product(product).quantity(quantity).unitPrice(product.getSalePrice()));
            ledger.move(product, MovementType.SALE, -quantity, "Sale #" + sale.getId(), seller);
            total = total.add(product.getSalePrice().multiply(BigDecimal.valueOf(quantity)));
        }
        sale.setTotal(total);
        return saleMapper.toDto(saleRepository.save(sale));
    }
}
