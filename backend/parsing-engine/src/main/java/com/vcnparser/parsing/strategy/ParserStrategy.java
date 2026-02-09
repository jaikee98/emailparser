package com.vcnparser.parsing.strategy;

import com.vcnparser.common.model.IngestedEmail;
import com.vcnparser.common.model.ParsedVcnData;

import java.util.Optional;

public interface ParserStrategy {

    Optional<ParsedVcnData> parse(IngestedEmail email);

    boolean supports(IngestedEmail email);

    String getStrategyName();
}
