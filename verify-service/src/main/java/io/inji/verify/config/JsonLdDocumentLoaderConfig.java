package io.inji.verify.config;

import com.apicatalog.jsonld.JsonLdError;
import com.apicatalog.jsonld.document.Document;
import com.apicatalog.jsonld.document.JsonDocument;
import com.apicatalog.jsonld.http.media.MediaType;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import foundation.identity.jsonld.ConfigurableDocumentLoader;
import io.mosip.vercred.vcverifier.utils.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * JSON-LD document loader used by vc-verifier for LDP credential and presentation verification.
 *
 * <p>Without this, vc-verifier fetches every {@code @context} over HTTP on each verification, with no
 * caching. If a context host is slow, rate-limits, or cannot be reached from the cluster, every
 * credential using that context fails with {@code LOADING_REMOTE_CONTEXT_FAILED}, which is reported
 * as an invalid signature.
 *
 * <ul>
 *   <li>Well-known W3C contexts are bundled on the classpath and are never fetched.</li>
 *   <li>Every other context (for example issuer-specific contexts) is fetched once and cached
 *   in memory for a configurable time. Failed fetches are not cached.</li>
 * </ul>
 */
@Slf4j
@Configuration
public class JsonLdDocumentLoaderConfig {

    static final Map<String, String> BUNDLED_CONTEXTS = Map.of(
            "https://www.w3.org/ns/credentials/v2", "jsonld-contexts/credentials-v2.jsonld",
            "https://www.w3.org/2018/credentials/v1", "jsonld-contexts/credentials-v1.jsonld",
            "https://w3id.org/security/suites/ed25519-2020/v1", "jsonld-contexts/ed25519-signature-2020-v1.jsonld"
    );

    @Bean
    public ConfigurableDocumentLoader jsonLdDocumentLoader(
            @Value("${inji.verify.jsonld.remote-context-cache.ttl-minutes:720}") long ttlMinutes,
            @Value("${inji.verify.jsonld.remote-context-cache.max-size:500}") long maxSize) {

        ConfigurableDocumentLoader loader = new ConfigurableDocumentLoader(loadBundledContexts());
        loader.setEnableLocalCache(true);
        loader.setEnableHttps(true);
        loader.setEnableHttp(true);
        loader.setEnableFile(false);

        if (ttlMinutes > 0 && maxSize > 0) {
            Cache<URI, Document> remoteCache = Caffeine.newBuilder()
                    .expireAfterWrite(Duration.ofMinutes(ttlMinutes))
                    .maximumSize(maxSize)
                    .build();
            loader.setRemoteCache(remoteCache);
        }

        // vc-verifier reads this static hook when verifying LDP credentials and presentations.
        Util.INSTANCE.setDocumentLoader(loader);
        log.info("JSON-LD document loader configured: {} bundled contexts, remote cache ttl={}m maxSize={}",
                BUNDLED_CONTEXTS.size(), ttlMinutes, maxSize);
        return loader;
    }

    static Map<URI, JsonDocument> loadBundledContexts() {
        Map<URI, JsonDocument> contexts = new HashMap<>();
        BUNDLED_CONTEXTS.forEach((url, resource) -> {
            try (InputStream in = JsonLdDocumentLoaderConfig.class.getClassLoader().getResourceAsStream(resource)) {
                if (in == null) {
                    throw new IllegalStateException("Bundled JSON-LD context not found on classpath: " + resource);
                }
                contexts.put(URI.create(url), JsonDocument.of(MediaType.JSON_LD, in));
            } catch (IOException | JsonLdError e) {
                throw new IllegalStateException("Cannot load bundled JSON-LD context " + resource, e);
            }
        });
        return contexts;
    }
}
