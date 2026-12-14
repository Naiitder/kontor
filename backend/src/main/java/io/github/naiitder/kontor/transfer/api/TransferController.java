package io.github.naiitder.kontor.transfer.api;


import io.github.naiitder.kontor.transfer.TransferResult;
import io.github.naiitder.kontor.transfer.TransferService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/transfers")
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService){
        this.transferService = transferService;
    }

    @PostMapping
    public ResponseEntity<TransferResponse> createTransfer(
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

    @GetMapping("/{transferId}")
    public TransferResponse getTransfer(@PathVariable UUID transferId){
        return TransferResponse.from(transferService.getTransfer(transferId));
    }
}
