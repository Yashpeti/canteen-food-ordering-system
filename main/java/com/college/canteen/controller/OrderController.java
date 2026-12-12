package com.college.canteen.controller;

import com.college.canteen.dto.OrderRequest;
import com.college.canteen.dto.OrderResponse;
import com.college.canteen.dto.OrderStatusRequest;
import com.college.canteen.dto.PaymentRequest;
import com.college.canteen.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // POST /orders  -> place an order as the logged-in customer (201 Created)
    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(@Valid @RequestBody OrderRequest request,
                                                    Authentication authentication) {
        OrderResponse response = orderService.placeOrder(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // GET /orders  -> ADMIN: all orders, customer: own orders (200 OK)
    @GetMapping
    public ResponseEntity<List<OrderResponse>> getAllOrders(Authentication authentication) {
        return ResponseEntity.ok(orderService.getAllOrders(authentication.getName()));
    }

    // GET /orders/{id}  -> one order (200 OK or 404)
    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrderById(@PathVariable Long id,
                                                      Authentication authentication) {
        return ResponseEntity.ok(orderService.getOrderById(id, authentication.getName()));
    }

    // PATCH /orders/{id}/cancel  -> customer cancels own PENDING order
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(@PathVariable Long id,
                                                     Authentication authentication) {
        return ResponseEntity.ok(orderService.cancelOrder(id, authentication.getName()));
    }

    // POST /orders/{id}/pay  -> customer pays (dummy payment)
    @PostMapping("/{id}/pay")
    public ResponseEntity<OrderResponse> payOrder(@PathVariable Long id,
                                                  @Valid @RequestBody PaymentRequest request,
                                                  Authentication authentication) {
        return ResponseEntity.ok(orderService.payOrder(id, request, authentication.getName()));
    }

    // PATCH /orders/{id}/payment-received  -> ADMIN marks cash as received
    @PatchMapping("/{id}/payment-received")
    public ResponseEntity<OrderResponse> markPaymentReceived(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.markPaymentReceived(id));
    }

    // PATCH /orders/{id}/status  -> ADMIN changes order status
    @PatchMapping("/{id}/status")
    public ResponseEntity<OrderResponse> updateOrderStatus(@PathVariable Long id,
                                                           @Valid @RequestBody OrderStatusRequest request) {
        return ResponseEntity.ok(orderService.updateOrderStatus(id, request));
    }
}
