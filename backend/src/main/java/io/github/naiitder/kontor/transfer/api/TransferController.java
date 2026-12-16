package io.github.naiitder.kontor.transfer.api;


import io.github.naiitder.kontor.transfer.TransferResult;
import io.github.naiitder.kontor.transfer.TransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@Tag(name = "Transfers", description = "Idempotent transfers between customer accounts")
@RestController
@RequestMapping("/api/v1/transfers")
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService){
        this.transferService = transferService;
    }

    @Operation(summary = "Create a transfer", description = """
                    Moves money between two customer accounts in the same currency.
                    Retrying with the same `Idempotency-Key` returns the original transfer
                    (200 + `Idempotent-Replayed: true`) instead of executing it twice.
                    """)
    @ApiResponse(responseCode = "201", description = "Transfer executed")
    @ApiResponse(responseCode = "200", description = "Replay: a transfer with this Idempotency-Key already exists")
    @ApiResponse(responseCode = "422", description = "Insufficient funds, same account, currency mismatch, or key reused with a different request",
    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<TransferResponse> createTransfer(
            @Parameter(description = "Unique key per transfer intent. Reuse it only to retry the same request.",
            example = "3f6c2c1e-8a3b-4c7e-9f1a-2b5d6e7f8a9b")
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 100) String idempotencyKey,
            @Valid @RequestBody TransferRequest request){
        TransferResult result = transferService.transfer(idempotencyKey,
                request.fromAccountId(),request.toAccountId(), request.amountMinor());
        TransferResponse body = TransferResponse.from(result.transfer());

        if(result.replayed()){
            return ResponseEntity.ok()
                    .header("Idempotent-Replayed","true")
                    .body(body);
        }
        return ResponseEntity.created(URI.create("/api/v1/transfers/"+body.id())).body(body);
    }

    @Operation(summary = "Get a transfer by id")
    @GetMapping("/{transferId}")
    public TransferResponse getTransfer(@PathVariable UUID transferId){
        return TransferResponse.from(transferService.getTransfer(transferId));
    }
}
