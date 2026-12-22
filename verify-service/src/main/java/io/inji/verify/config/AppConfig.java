package io.inji.verify.config;

import com.nimbusds.jose.shaded.gson.Gson;
import foundation.identity.jsonld.ConfigurableDocumentLoader;
import io.mosip.pixelpass.PixelPass;
import io.mosip.vercred.vcverifier.CredentialsVerifier;
import io.mosip.vercred.vcverifier.PresentationVerifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {
    // The loader parameter makes Spring register the caching JSON-LD loader before the verifiers exist.
    @Bean
    public CredentialsVerifier credentialsVerifier(ConfigurableDocumentLoader jsonLdDocumentLoader) {
        return new CredentialsVerifier();
    }

    @Bean
    public PresentationVerifier presentationVerifier(ConfigurableDocumentLoader jsonLdDocumentLoader) {
        return new PresentationVerifier();
    }

    @Bean
    public PixelPass pixelPass() {
        return new PixelPass();
    }

    @Bean
    public Gson Gson() {
        return new Gson();
    }
}
