package com.vcnparser.gateway.controller;

import com.vcnparser.email.EmailIngestionService;
import com.vcnparser.email.model.SimulatePaymentRequest;
import com.vcnparser.sor.entity.Receivable;
import com.vcnparser.sor.entity.Transaction;
import com.vcnparser.sor.entity.CreditLine;
import com.vcnparser.sor.repository.ReceivableRepository;
import com.vcnparser.sor.repository.TransactionRepository;
import com.vcnparser.sor.repository.CreditLineRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PaymentController {

    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);

    private final EmailIngestionService emailIngestionService;
    private final TransactionRepository transactionRepository;
    private final ReceivableRepository receivableRepository;
    private final CreditLineRepository creditLineRepository;
    private final WorkflowDetailStore workflowDetailStore;

    public PaymentController(EmailIngestionService emailIngestionService,
                             TransactionRepository transactionRepository,
                             ReceivableRepository receivableRepository,
                             CreditLineRepository creditLineRepository,
                             WorkflowDetailStore workflowDetailStore) {
        this.emailIngestionService = emailIngestionService;
        this.transactionRepository = transactionRepository;
        this.receivableRepository = receivableRepository;
        this.creditLineRepository = creditLineRepository;
        this.workflowDetailStore = workflowDetailStore;
    }

    @PostMapping("/payments/simulate")
    public ResponseEntity<Map<String, String>> simulatePayment(@RequestBody SimulatePaymentRequest request) {
        log.info("Simulating payment: customer={}, supplier={}, amount={}",
                request.customerName(), request.supplierName(), request.amount());
        String transactionId = emailIngestionService.processSimulatedPayment(request);
        return ResponseEntity.ok(Map.of(
                "transactionId", transactionId,
                "status", "PROCESSING"
        ));
    }

    @GetMapping("/transactions")
    public ResponseEntity<List<Transaction>> getTransactions() {
        return ResponseEntity.ok(transactionRepository.findAll());
    }

    @GetMapping("/transactions/{transactionId}")
    public ResponseEntity<Transaction> getTransaction(@PathVariable String transactionId) {
        return transactionRepository.findByTransactionId(transactionId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/receivables")
    public ResponseEntity<List<Receivable>> getReceivables() {
        return ResponseEntity.ok(receivableRepository.findAll());
    }

    @GetMapping("/receivables/open")
    public ResponseEntity<List<Receivable>> getOpenReceivables() {
        return ResponseEntity.ok(receivableRepository.findByStatus("OPEN"));
    }

    @GetMapping("/credit-lines")
    public ResponseEntity<List<CreditLine>> getCreditLines() {
        return ResponseEntity.ok(creditLineRepository.findAll());
    }

    @GetMapping("/workflow/{transactionId}")
    public ResponseEntity<WorkflowDetailStore.WorkflowDetail> getWorkflowDetail(
            @PathVariable String transactionId) {
        WorkflowDetailStore.WorkflowDetail detail = workflowDetailStore.get(transactionId);
        if (detail == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(detail);
    }
}
