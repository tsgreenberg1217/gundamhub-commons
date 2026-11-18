package com.gundamhub.commons.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.gundamhub.commons.web.RequestContextWebFilter;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.ReactiveWebApplicationContextRunner;

class CommonsAutoConfigurationTest {

    @Test
    void shouldRegisterWebFilterWhenReactiveWebApplication() {
        new ReactiveWebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(CommonsAutoConfiguration.class))
                .run(context -> assertThat(context).hasSingleBean(RequestContextWebFilter.class));
    }

    @Test
    void shouldSkipWebFilterWhenNotWebApplication() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(CommonsAutoConfiguration.class))
                .run(context -> assertThat(context).doesNotHaveBean(RequestContextWebFilter.class));
    }
}
