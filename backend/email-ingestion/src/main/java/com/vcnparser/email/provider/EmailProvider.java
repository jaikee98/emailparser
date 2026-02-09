package com.vcnparser.email.provider;

import com.vcnparser.common.model.IngestedEmail;
import java.util.Optional;

public interface EmailProvider {
    Optional<IngestedEmail> fetchNextEmail();
    String getProviderName();
}
