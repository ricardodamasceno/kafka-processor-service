package com.event.producer.adapter.web.purchase;

import com.event.producer.application.purchase.PurchaseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** HTTP entry point for purchases. Translates HTTP into service calls; holds no business rule. */
@RestController
@RequestMapping("/purchases")
@RequiredArgsConstructor
class PurchaseController {

    private final PurchaseService service;

    /** The analysis happens later, so the answer is 202 (accepted), with the id of the attempt. */
    @PostMapping
    ResponseEntity<PurchaseResponse> request(@Valid @RequestBody PurchaseRequest request) {
        var purchase = service.request(request.userId(), request.cardToken(), request.amount());
        return ResponseEntity.accepted().body(new PurchaseResponse(purchase.id()));
    }

    /** How the client learns the decision: the status stays {@code PENDING} until it arrives. */
    @GetMapping("/{id}")
    PurchaseDetailsResponse get(@PathVariable UUID id) {
        return PurchaseDetailsResponse.from(service.get(id));
    }
}
