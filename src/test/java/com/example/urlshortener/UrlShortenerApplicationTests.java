package com.example.urlshortener;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class UrlShortenerApplicationTests {
    @Autowired
    WebApplicationContext context;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private ResultActions shorten(String json) throws Exception {
        return mvc.perform(post("/api/v1/urls/shorten").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void redirectsCountsClicksAndProtectsDelete() throws Exception {
        String body = shorten("{\"originalUrl\":\"https://example.com/a\",\"customAlias\":\"demo\"}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        mvc.perform(get("/demo")).andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com/a"));
        mvc.perform(get("/api/v1/urls/analytics/demo")).andExpect(jsonPath("$.clickCount").value(1))
                .andExpect(jsonPath("$.deleteToken").doesNotExist());
        mvc.perform(delete("/api/v1/urls/demo")).andExpect(status().isForbidden());
        String token = JsonPath.read(body, "$.deleteToken");
        mvc.perform(delete("/api/v1/urls/demo").header("X-Delete-Token", token)).andExpect(status().isNoContent());
        mvc.perform(get("/demo")).andExpect(status().isNotFound());
    }

    @Test
    void rejectsBadInputAndDuplicateAlias() throws Exception {
        shorten("{\"originalUrl\":\"javascript:alert(1)\"}").andExpect(status().isBadRequest());
        shorten("{\"originalUrl\":\"https://a.com\",\"expiresAt\":\"2000-01-01T00:00:00Z\"}")
                .andExpect(status().isBadRequest());
        shorten("{\"originalUrl\":\"https://a.com\",\"customAlias\":\"taken\"}").andExpect(status().isCreated());
        shorten("{\"originalUrl\":\"https://a.com\",\"customAlias\":\"TAKEN\"}").andExpect(status().isConflict());
    }
}
