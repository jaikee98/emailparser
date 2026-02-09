package com.vcnparser.parsing;

import com.vcnparser.common.event.EmailReceivedEvent;
import com.vcnparser.common.event.VcnParsedEvent;
import com.vcnparser.common.exception.VcnParsingException;
import com.vcnparser.common.model.IngestedEmail;
import com.vcnparser.common.model.ParsedVcnData;
import com.vcnparser.parsing.strategy.ParserStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Core service for the parsing engine module.
 * <p>
 * Listens for {@link EmailReceivedEvent}s and orchestrates parsing by iterating
 * through all registered {@link ParserStrategy} beans until one successfully
 * extracts VCN data. On success it publishes a {@link VcnParsedEvent};
 * on failure it throws a {@link VcnParsingException}.
 */
@Service
public class ParsingEngineService {

    private static final Logger log = LoggerFactory.getLogger(ParsingEngineService.class);

    private final List<ParserStrategy> strategies;
    private final ApplicationEventPublisher eventPublisher;

    public ParsingEngineService(List<ParserStrategy> strategies, ApplicationEventPublisher eventPublisher) {
        this.strategies = strategies;
        this.eventPublisher = eventPublisher;
        log.info("ParsingEngineService initialised with {} strategies: {}",
                strategies.size(),
                strategies.stream().map(ParserStrategy::getStrategyName).toList());
    }

    /**
     * Handle an incoming email event. Tries each registered parser strategy in order
     * and publishes a {@link VcnParsedEvent} when parsing succeeds.
     *
     * @param event the email received event
     * @throws VcnParsingException if no strategy can parse the email
     */
    @EventListener
    public void onEmailReceived(EmailReceivedEvent event) {
        String transactionId = event.getTransactionId();
        IngestedEmail email = event.getEmail();

        log.info("Received EmailReceivedEvent for transactionId={}, messageId={}",
                transactionId, email.messageId());

        for (ParserStrategy strategy : strategies) {
            String strategyName = strategy.getStrategyName();

            if (!strategy.supports(email)) {
                log.debug("Strategy '{}' does not support email messageId={}", strategyName, email.messageId());
                continue;
            }

            log.info("Trying strategy '{}' for transactionId={}", strategyName, transactionId);

            try {
                Optional<ParsedVcnData> result = strategy.parse(email);

                if (result.isPresent()) {
                    ParsedVcnData parsedData = result.get();
                    log.info("Strategy '{}' successfully parsed VCN data for transactionId={}, transactionRef={}",
                            strategyName, transactionId, parsedData.transactionRef());

                    VcnParsedEvent parsedEvent = new VcnParsedEvent(this, transactionId, parsedData);
                    eventPublisher.publishEvent(parsedEvent);

                    log.info("Published VcnParsedEvent for transactionId={}", transactionId);
                    return;
                }

                log.debug("Strategy '{}' supported but could not extract data for transactionId={}",
                        strategyName, transactionId);
            } catch (Exception e) {
                log.error("Strategy '{}' threw an exception for transactionId={}: {}",
                        strategyName, transactionId, e.getMessage(), e);
                // Continue to the next strategy
            }
        }

        String errorMsg = String.format(
                "No parser strategy could extract VCN data from email messageId=%s (transactionId=%s)",
                email.messageId(), transactionId);
        log.error(errorMsg);
        throw new VcnParsingException(errorMsg);
    }
}
