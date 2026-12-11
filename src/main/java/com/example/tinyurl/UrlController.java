package com.example.tinyurl;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.Map;
import java.util.Optional;

@RestController
public class UrlController {
    private final UrlRepository urlRepository;
    private final SequenceGeneratorService sequenceGeneratorService;

    public UrlController(
            UrlRepository urlRepository,
            SequenceGeneratorService sequenceGeneratorService) {
        this.urlRepository = urlRepository;
        this.sequenceGeneratorService = sequenceGeneratorService;
    }

    @PostMapping("/shorten")
    public Map<String, String> shorten(@RequestBody Map<String, String> request) {
        String longUrl = request.get("url");

        if (longUrl == null || longUrl.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "URL is required");
        }

        URI parsedUrl;
        try {
            parsedUrl = URI.create(longUrl);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid URL");
        }

        if (parsedUrl.getHost() == null
                || !("http".equalsIgnoreCase(parsedUrl.getScheme())
                || "https".equalsIgnoreCase(parsedUrl.getScheme()))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "URL must use http or https");
        }

        long id = sequenceGeneratorService.nextId() + 999_999_999L;
        String code = Base62.encode(id);

        urlRepository.save(new UrlMapping(code, longUrl));

        return Map.of("shortUrl", "http://localhost:8080/" + code);
    }

    @GetMapping("/{code:[0-9A-Za-z]+}")
    public ResponseEntity<Void> redirect(@PathVariable String code) {
        Optional<UrlMapping> result = urlRepository.findById(code);

        if (result.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        URI longUrl = URI.create(result.get().getLongUrl());

        return ResponseEntity.status(HttpStatus.FOUND)
                .location(longUrl)
                .build();
    }
}