package com.example.tinyurl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UrlController.class)
class UrlControllerTests {
    private static final String ORIGINAL_URL = "https://example.com/articles/java";
    private static final String SHORT_CODE = "15FTGg";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UrlRepository urlRepository;

    @MockitoBean
    private SequenceGeneratorService sequenceGeneratorService;

    @Test
    void shortensAValidUrlAndSavesItsMapping() throws Exception {
        when(sequenceGeneratorService.nextId()).thenReturn(1L);

        mvc.perform(post("/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"url":"https://example.com/articles/java"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shortUrl").value("http://localhost:8080/" + SHORT_CODE));

        verify(urlRepository).save(argThat(mapping -> SHORT_CODE.equals(mapping.getShortCode())
                && ORIGINAL_URL.equals(mapping.getLongUrl())));
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://exa mple.com", "not-a-url", "ftp://example.com", ""})
    void rejectsInvalidUrlsBeforeAllocatingAnId(String invalidUrl) throws Exception {
        mvc.perform(post("/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"url":"%s"}
                                """.formatted(invalidUrl)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(sequenceGeneratorService, urlRepository);
    }

    @Test
    void redirectsAKnownShortCodeToItsOriginalUrl() throws Exception {
        when(urlRepository.findById(SHORT_CODE))
                .thenReturn(Optional.of(new UrlMapping(SHORT_CODE, ORIGINAL_URL)));

        mvc.perform(get("/{code}", SHORT_CODE))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, ORIGINAL_URL));
    }

    @Test
    void returnsNotFoundForAnUnknownShortCode() throws Exception {
        when(urlRepository.findById("unknown")).thenReturn(Optional.empty());

        mvc.perform(get("/unknown"))
                .andExpect(status().isNotFound());

        verify(urlRepository).findById("unknown");
    }
}
