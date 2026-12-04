package com.example.ministock.web.rest;

import com.example.ministock.service.PurchaseReceptionService;
import com.example.ministock.service.SaleCancellationService;
import com.example.ministock.service.SaleCheckoutService;
import com.example.ministock.service.StockAdjustmentService;
import com.example.ministock.service.dto.CheckoutRequest;
import com.example.ministock.service.dto.PurchaseDTO;
import com.example.ministock.service.dto.SaleDTO;
import com.example.ministock.service.dto.StockAdjustmentRequest;
import com.example.ministock.service.dto.StockMovementDTO;
import jakarta.validation.Valid;
import java.net.URI;
import java.net.URISyntaxException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The operations that change stock. They are the only way to do it: the generic CRUD cannot touch the stock.
 * Who may call what is in SecurityConfiguration (checkout: sellers and administrators; the rest: administrators).
 */
@RestController
@RequestMapping("/api")
public class StockOperationsResource {

    private final SaleCheckoutService saleCheckoutService;
    private final SaleCancellationService saleCancellationService;
    private final PurchaseReceptionService purchaseReceptionService;
    private final StockAdjustmentService stockAdjustmentService;

    public StockOperationsResource(
        SaleCheckoutService saleCheckoutService,
        SaleCancellationService saleCancellationService,
        PurchaseReceptionService purchaseReceptionService,
        StockAdjustmentService stockAdjustmentService
    ) {
        this.saleCheckoutService = saleCheckoutService;
        this.saleCancellationService = saleCancellationService;
        this.purchaseReceptionService = purchaseReceptionService;
        this.stockAdjustmentService = stockAdjustmentService;
    }

    /** POST /api/sales/checkout : charge a sale. 409 when the stock is not enough. */
    @PostMapping("/sales/checkout")
    public ResponseEntity<SaleDTO> checkout(@Valid @RequestBody CheckoutRequest request) throws URISyntaxException {
        SaleDTO sale = saleCheckoutService.checkout(request);
        return ResponseEntity.created(new URI("/api/sales/" + sale.getId())).body(sale);
    }

    /** POST /api/sales/{id}/cancel : cancel a completed sale and give its stock back. */
    @PostMapping("/sales/{id}/cancel")
    public ResponseEntity<SaleDTO> cancelSale(@PathVariable("id") Long id) {
        return ResponseEntity.ok(saleCancellationService.cancel(id));
    }

    /** POST /api/purchases/{id}/receive : receive a draft purchase and add its stock. */
    @PostMapping("/purchases/{id}/receive")
    public ResponseEntity<PurchaseDTO> receivePurchase(@PathVariable("id") Long id) {
        return ResponseEntity.ok(purchaseReceptionService.receive(id));
    }

    /** POST /api/stock-adjustments : change the stock by hand, with a reason. */
    @PostMapping("/stock-adjustments")
    public ResponseEntity<StockMovementDTO> adjustStock(@Valid @RequestBody StockAdjustmentRequest request) throws URISyntaxException {
        StockMovementDTO movement = stockAdjustmentService.adjust(request);
        return ResponseEntity.created(new URI("/api/stock-movements/" + movement.getId())).body(movement);
    }
}
