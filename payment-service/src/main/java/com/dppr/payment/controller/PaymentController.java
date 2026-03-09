package com.dppr.payment.controller;

import com.dppr.common.dto.PaymentRequestDTO;
import com.dppr.common.dto.PaymentResponseDTO;
import com.dppr.payment.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@Slf4j
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    public ResponseEntity<PaymentResponseDTO> createPayment(
            @Valid @RequestBody PaymentRequestDTO requestDTO,
            Principal principal) {

        // Example of extracting JWT user context.
        // Assuming Spring Security sets the Principal's name to the User ID.
        // In reality, you'd probably cast an Authentication object to
        // JwtAuthenticationToken.
        if (principal != null) {
            log.info("Request made by user context: {}", principal.getName());
            // Optionally override requestDTO.getUserId() or validate if it matches
            // principal
        }

        PaymentResponseDTO response = paymentService.processPayment(requestDTO);

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }
}
