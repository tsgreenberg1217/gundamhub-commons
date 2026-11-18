package com.gundamhub.commons.config;

import com.gundamhub.commons.web.RequestContextWebFilter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;

/** Registers the commons web pieces in every reactive GundamHub service automatically. */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
public class CommonsAutoConfiguration {

    /** Correlation and account ids in the Reactor Context for every request. */
    @Bean
    @ConditionalOnMissingBean
    public RequestContextWebFilter requestContextWebFilter() {
        return new RequestContextWebFilter();
    }
}
