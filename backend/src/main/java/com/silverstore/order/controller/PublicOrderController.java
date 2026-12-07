package com.silverstore.order.controller;

import com.silverstore.order.dto.OrderDtos.CreateOrderRequest;
import com.silverstore.order.dto.OrderDtos.OrderCreatedResponse;
import com.silverstore.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/orders")
public class PublicOrderController {

    private final OrderService orders;

    public PublicOrderController(OrderService orders) {
        this.orders = orders;
    }

    /** Registra la solicitud y devuelve el enlace de WhatsApp con el mensaje prellenado. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderCreatedResponse create(@Valid @RequestBody CreateOrderRequest req) {
        return orders.createFromStorefront(req);
    }
}
