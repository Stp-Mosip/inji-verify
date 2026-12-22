package io.inji.verify.config;

import com.apicatalog.jsonld.document.Document;
import com.apicatalog.jsonld.loader.DocumentLoaderOptions;
import foundation.identity.jsonld.ConfigurableDocumentLoader;
import foundation.identity.jsonld.JsonLDObject;
import io.mosip.vercred.vcverifier.utils.Util;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonLdDocumentLoaderConfigTest {

    private final JsonLdDocumentLoaderConfig config = new JsonLdDocumentLoaderConfig();

    @AfterEach
    void resetVcVerifierLoader() {
        Util.INSTANCE.setDocumentLoader(null);
    }

    @Test
    void bundledContextsAreLoadedIntoLocalCache() {
        ConfigurableDocumentLoader loader = config.jsonLdDocumentLoader(720, 500);

        assertTrue(loader.isEnableLocalCache());
        JsonLdDocumentLoaderConfig.BUNDLED_CONTEXTS.keySet().forEach(url ->
                assertTrue(loader.getLocalCache().containsKey(URI.create(url)), "missing bundled context " + url));
    }

    @Test
    void bundledContextsResolveWithoutNetwork() throws Exception {
        ConfigurableDocumentLoader loader = config.jsonLdDocumentLoader(720, 500);
        loader.setEnableHttp(false);
        loader.setEnableHttps(false);

        for (String url : JsonLdDocumentLoaderConfig.BUNDLED_CONTEXTS.keySet()) {
            Document document = loader.loadDocument(URI.create(url), new DocumentLoaderOptions());
            assertNotNull(document, "bundled context should resolve offline: " + url);
        }
    }

    @Test
    void v2CredentialCanBeCanonicalizedWithoutNetwork() throws Exception {
        ConfigurableDocumentLoader loader = config.jsonLdDocumentLoader(720, 500);
        loader.setEnableHttp(false);
        loader.setEnableHttps(false);

        JsonLDObject vc = JsonLDObject.fromJson("""
                {
                  "@context": ["https://www.w3.org/ns/credentials/v2"],
                  "id": "urn:uuid:3978344f-8596-4c3a-a978-8fcaba3903c5",
                  "type": ["VerifiableCredential"],
                  "issuer": "did:example:issuer",
                  "validFrom": "2026-01-01T00:00:00Z",
                  "credentialSubject": {"id": "did:example:subject"}
                }
                """);
        vc.setDocumentLoader(loader);

        String nquads = vc.normalize("urdna2015");

        assertTrue(nquads.contains("<https://www.w3.org/2018/credentials#issuer> <did:example:issuer>"), nquads);
        assertFalse(nquads.isBlank());
    }

    @Test
    void loaderIsRegisteredWithVcVerifier() {
        ConfigurableDocumentLoader loader = config.jsonLdDocumentLoader(720, 500);

        assertSame(loader, Util.INSTANCE.getDocumentLoader());
        assertSame(loader, Util.INSTANCE.getConfigurableDocumentLoader());
    }

    @Test
    void remoteCacheEnabledWhenTtlPositive() {
        ConfigurableDocumentLoader loader = config.jsonLdDocumentLoader(30, 10);

        assertNotNull(loader.getRemoteCache());
        assertTrue(loader.isEnableHttps());
        assertFalse(loader.isEnableFile());
    }

    @Test
    void remoteCacheDisabledWhenTtlZero() {
        ConfigurableDocumentLoader loader = config.jsonLdDocumentLoader(0, 500);

        assertNull(loader.getRemoteCache());
        assertEquals(JsonLdDocumentLoaderConfig.BUNDLED_CONTEXTS.size(), loader.getLocalCache().size());
    }
}
