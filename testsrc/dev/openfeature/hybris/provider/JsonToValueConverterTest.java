package dev.openfeature.hybris.provider;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import de.hybris.bootstrap.annotations.UnitTest;

import org.junit.Test;

import dev.openfeature.sdk.Value;

@UnitTest
public class JsonToValueConverterTest {

    private final JsonToValueConverter converter = new JsonToValueConverter();

    @Test
    public void convertsObjectWithNestedTypes() {
        final Optional<Value> result = converter.convert(
                "{\"enabled\":true,\"discount\":10,\"labels\":[\"a\",\"b\"],\"meta\":{\"id\":\"x\"}}");

        assertTrue(result.isPresent());
        final Value value = result.get();
        assertTrue(value.isStructure());
        assertTrue(value.asStructure().getValue("enabled").asBoolean());
        assertEquals(Integer.valueOf(10), value.asStructure().getValue("discount").asInteger());
        assertEquals(Arrays.asList(new Value("a"), new Value("b")),
                value.asStructure().getValue("labels").asList());
        assertEquals("x", value.asStructure().getValue("meta").asStructure().getValue("id").asString());
    }

    @Test
    public void convertsArrayRoot() {
        final Optional<Value> result = converter.convert("[1,2,3]");

        assertTrue(result.isPresent());
        assertTrue(result.get().isList());
        assertEquals(Integer.valueOf(1), result.get().asList().get(0).asInteger());
    }

    @Test
    public void convertsPrimitiveRoot() {
        final Optional<Value> result = converter.convert("\"hello\"");

        assertTrue(result.isPresent());
        assertEquals("hello", result.get().asString());
    }

    @Test
    public void blankAndNullJsonReturnEmpty() {
        assertFalse(converter.convert(null).isPresent());
        assertFalse(converter.convert("").isPresent());
        assertFalse(converter.convert("   ").isPresent());
        assertFalse(converter.convert("null").isPresent());
    }

    @Test
    public void invalidJsonReturnsEmpty() {
        assertFalse(converter.convert("{not-json").isPresent());
        assertFalse(converter.convert("maybe").isPresent());
    }

    @Test
    public void normalizeCoercesJacksonNumberTypes() {
        assertEquals(Integer.valueOf(7), converter.normalize(Long.valueOf(7)));
        assertEquals(Double.valueOf(3_000_000_000L), converter.normalize(Long.valueOf(3_000_000_000L)));
        assertEquals(Integer.valueOf(5), converter.normalize(BigInteger.valueOf(5)));
        assertEquals(Double.valueOf(1.5d), converter.normalize(new BigDecimal("1.5")));
        assertEquals(Double.valueOf(2.25d), converter.normalize(Float.valueOf(2.25f)));
        assertEquals(Integer.valueOf(3), converter.normalize(Short.valueOf((short) 3)));

        final Map<String, Object> nested = new LinkedHashMap<>();
        nested.put("n", Long.valueOf(42));
        @SuppressWarnings("unchecked")
        final Map<String, Object> normalized = (Map<String, Object>) converter.normalize(nested);
        assertEquals(Integer.valueOf(42), normalized.get("n"));

        @SuppressWarnings("unchecked")
        final List<Object> list = (List<Object>) converter.normalize(Collections.singletonList(Long.valueOf(9)));
        assertEquals(Integer.valueOf(9), list.get(0));
    }
}
