package io.quarkiverse.resiliencytesting.amazon.runtime.internal;

import java.util.Map;

import io.quarkus.runtime.RuntimeValue;
import io.quarkus.runtime.annotations.Recorder;
import io.quarkus.runtime.annotations.StaticInit;

@Recorder
public class AmazonTargetsRecorder {

    /**
     * The resolver bean, wrapped since a final class cannot be proxied, made with the services the build found.
     */
    @StaticInit
    public RuntimeValue<AmazonTargets.Resolver> resolver(Map<String, String> services) {
        return new RuntimeValue<>(new AmazonTargets.Resolver(services));
    }
}
