package li.selman.jackson.jspecify.spring;

import li.selman.jackson.jspecify.JSpecifyModule;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;

/**
 * Registers {@link JSpecifyModule} on the auto-configured {@code JsonMapper} with zero user
 * configuration: adding this starter as a dependency is the only setup required.
 *
 * <p>This works by contributing a {@link JsonMapperBuilderCustomizer} bean, the same extension
 * point Spring Boot's own {@code JacksonAutoConfiguration} uses internally — no {@code ObjectMapper}
 * post-processing or bean replacement involved. Spring collects every bean of this type into a
 * {@code List} and applies them all, so this deliberately does not guard registration with a
 * type-based {@code @ConditionalOnMissingBean}: Spring Boot's own {@code JacksonAutoConfiguration}
 * already contributes customizer beans of the same type, and a type-based guard would (and, before
 * this was caught by the starter's own MVC tests, did) suppress this bean simply because those
 * defaults existed. A user who wants to opt out entirely can exclude this autoconfiguration the
 * standard Spring Boot way ({@code @SpringBootApplication(exclude = JacksonJSpecifyAutoConfiguration.class)}).
 */
@AutoConfiguration(after = JacksonAutoConfiguration.class)
@ConditionalOnClass(JSpecifyModule.class)
public final class JacksonJSpecifyAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(name = "jSpecifyJsonMapperBuilderCustomizer")
    public JsonMapperBuilderCustomizer jSpecifyJsonMapperBuilderCustomizer() {
        return builder -> builder.addModule(new JSpecifyModule());
    }
}
