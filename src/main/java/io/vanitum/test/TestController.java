package io.vanitum.test;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

@RestController
public class TestController {

  private static final String NAME = "vanitum-test-spring";
  private final RestTemplate rest = new RestTemplate();

  @GetMapping("/")
  public Map<String, Object> index() {
    return Map.of(
        "service", NAME,
        "status", "ok",
        "routes", new String[]{"/health", "/env", "/call/{slug}", "/chain/{slug1}/{slug2}"});
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of(
        "status", "ok",
        "service", NAME,
        "timestamp", Instant.now().toString());
  }

  @GetMapping("/env")
  public Map<String, Object> env() {
    Map<String, String> links = System.getenv().entrySet().stream()
        .filter(e -> e.getKey().endsWith("_INTERNAL_URL"))
        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    return Map.of("service", NAME, "linkedServices", links);
  }

  @GetMapping("/call/{slug}")
  public Map<String, Object> call(@PathVariable String slug) {
    String key = slug.toUpperCase().replace("-", "_") + "_INTERNAL_URL";
    String url = System.getenv(key);
    if (url == null) {
      return Map.of("error",
          "Service \"" + slug + "\" is not linked. Expected env var: " + key);
    }
    try {
      Object result = rest.getForObject(url + "/health", Map.class);
      return Map.of("caller", NAME, "callee", slug, "internalUrl", url, "result", result);
    } catch (Exception ex) {
      return Map.of("caller", NAME, "callee", slug, "error", ex.getMessage());
    }
  }

  @GetMapping("/chain/{slug1}/{slug2}")
  public Map<String, Object> chain(@PathVariable String slug1, @PathVariable String slug2) {
    String key = slug1.toUpperCase().replace("-", "_") + "_INTERNAL_URL";
    String url = System.getenv(key);
    if (url == null) {
      return Map.of("error",
          "Service \"" + slug1 + "\" not linked. Expected: " + key);
    }
    try {
      Object result = rest.getForObject(url + "/call/" + slug2, Map.class);
      return Map.of("initiator", NAME, "chain", new String[]{slug1, slug2}, "result", result);
    } catch (Exception ex) {
      return Map.of("initiator", NAME, "error", ex.getMessage());
    }
  }
}
