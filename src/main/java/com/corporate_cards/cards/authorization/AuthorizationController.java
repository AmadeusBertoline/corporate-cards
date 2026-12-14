package com.corporate_cards.cards.authorization;

import static com.corporate_cards.cards.shared.exception.GlobalExceptionHandler.IDEMPOTENCY_KEY_HEADER;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.corporate_cards.cards.authorization.dto.AuthorizationRequest;
import com.corporate_cards.cards.transaction.dto.TransactionResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/v1/authorizations")
@Tag(name = "Authorizations")
public class AuthorizationController {

    private final AuthorizationService authorizationService;

    public AuthorizationController(AuthorizationService authorizationService) {
        this.authorizationService = authorizationService;
    }

    @PostMapping
    @Operation(summary = "Authorize a purchase",
            description = "Every attempt is persisted. A business decline is a result, not an error: it returns "
                    + "200 with status DECLINED and a declineReason. Repeating an Idempotency-Key returns the "
                    + "original result without re-evaluating limits.")
    @ApiResponse(responseCode = "200", description = "Processed (APPROVED or DECLINED)",
            content = @Content(examples = {
                    @ExampleObject(name = "approved", value = """
                            {"transactionId":"3f2c...","cardId":"9a1b...","amount":149.90,"merchantName":"Uber Trip",
                             "mcc":"4121","status":"APPROVED","declineReason":null,"createdAt":"2026-12-14T12:00:00Z"}"""),
                    @ExampleObject(name = "declined", value = """
                            {"transactionId":"7d4e...","cardId":"9a1b...","amount":700.00,"merchantName":"Loja X",
                             "mcc":"5311","status":"DECLINED","declineReason":"INSUFFICIENT_MONTHLY_LIMIT",
                             "createdAt":"2026-12-14T12:00:01Z"}""")}))
    @ApiResponse(responseCode = "400", description = "Invalid payload or missing Idempotency-Key header")
    @ApiResponse(responseCode = "404", description = "Card not found")
    public TransactionResponse authorize(
            @Parameter(description = "Unique per purchase attempt; retries must reuse it", required = true)
            @RequestHeader(IDEMPOTENCY_KEY_HEADER) @NotBlank @Size(max = 255) String idempotencyKey,
            @Valid @RequestBody AuthorizationRequest request) {
        return authorizationService.authorize(idempotencyKey, request);
    }
}
