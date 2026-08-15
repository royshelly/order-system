package com.acme.ordermanagementsystem.config

import com.acme.ordermanagementsystem.service.ApiKeyAuthFilter
import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.Ordered
import org.springframework.core.env.Environment

/**
 * Registers the [ApiKeyAuthFilter] as a servlet filter for the application.
 *
 * The filter is intentionally NOT a @Component so that it is not picked up by
 * @WebMvcTest slices (which auto-register Filter/OncePerRequestFilter beans).
 * It is only wired in via this configuration, which is loaded in full
 * application contexts (e.g. @SpringBootTest / production).
 */
@Configuration
class FilterConfig {

    @Bean
    fun apiKeyAuthFilter(environment: Environment): ApiKeyAuthFilter =
        ApiKeyAuthFilter(environment)

    @Bean
    fun apiKeyAuthFilterRegistration(
        apiKeyAuthFilter: ApiKeyAuthFilter
    ): FilterRegistrationBean<ApiKeyAuthFilter> {
        val registration = FilterRegistrationBean(apiKeyAuthFilter)
        registration.addUrlPatterns("/orders", "/orders/*")
        registration.order = Ordered.HIGHEST_PRECEDENCE
        return registration
    }
}
