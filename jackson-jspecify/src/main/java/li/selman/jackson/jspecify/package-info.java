/**
 * Runtime enforcement of <a href="https://jspecify.dev">JSpecify</a> nullability for Jackson 3.
 *
 * <p>The entry point is {@link li.selman.jackson.jspecify.JSpecifyModule}, a standard
 * {@code JacksonModule} registered on a {@code JsonMapper}/{@code ObjectMapper} like any other
 * Jackson module. Nullability itself is decided through the small SPI in
 * {@link li.selman.jackson.jspecify.spi}, so this integration never hardcodes JSpecify beyond its
 * default {@link li.selman.jackson.jspecify.spi.JSpecifyNullabilityInspector}.
 */
@NullMarked
package li.selman.jackson.jspecify;

import org.jspecify.annotations.NullMarked;
