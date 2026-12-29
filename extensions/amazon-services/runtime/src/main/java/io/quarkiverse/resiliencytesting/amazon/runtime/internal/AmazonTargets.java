package io.quarkiverse.resiliencytesting.amazon.runtime.internal;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.quarkiverse.amazon.common.AmazonClient;
import io.quarkiverse.amazon.common.runtime.ClientUtil;
import io.quarkiverse.resiliencytesting.spi.ApplicationSuppliedClients;
import io.quarkiverse.resiliencytesting.spi.BeanTargetResolver;
import io.quarkiverse.resiliencytesting.spi.TargetBean;
import io.quarkiverse.resiliencytesting.spi.TargetDescriptor;
import io.quarkiverse.resiliencytesting.spi.TargetName;
import io.quarkiverse.resiliencytesting.spi.UrlRewriter;

/**
 * The endpoints of the Quarkus Amazon Services clients, named {@code amazon:<service>:<client name>}. The services
 * are the ones the application has an extension for, by the name their configuration starts with, such as {@code s3}.
 */
public final class AmazonTargets {

    private static final String FAMILY = "amazon";

    private AmazonTargets() {
    }

    /**
     * The descriptors of one service: the endpoint of its default client and those of its named clients.
     */
    public static List<TargetDescriptor> descriptors(String service) {
        return List.of(
                new TargetDescriptor("quarkus." + service + ".endpoint-override", UrlRewriter.class,
                        name(service, ClientUtil.DEFAULT_CLIENT_NAME)),
                new TargetDescriptor("quarkus." + service + ".{client}.endpoint-override", UrlRewriter.class,
                        name(service, "{client}")));
    }

    static TargetName name(String service, String client) {
        return TargetName.of(FAMILY, service, client);
    }

    /**
     * A sync or async client bean is the client its {@code @AmazonClient} qualifier names, the default one without it.
     * A named client without an endpoint of its own connects to that of the default client, and so shares its target.
     */
    public static final class Resolver implements BeanTargetResolver {

        /**
         * Client class name to service; a name because the classes of the services not in use are absent.
         */
        private final Map<String, String> services;

        public Resolver(Map<String, String> services) {
            this.services = Map.copyOf(services);
        }

        @Override
        public Optional<TargetName> resolve(TargetBean bean) {
            for (Class<?> type : bean.rawTypes()) {
                String service = services.get(type.getName());
                if (service != null) {
                    return Optional.of(target(service, bean));
                }
            }
            return Optional.empty();
        }

        private static TargetName target(String service, TargetBean bean) {
            Optional<AmazonClient> qualifier = bean.qualifier(AmazonClient.class);
            if (qualifier.isPresent()) {
                TargetName named = name(service, qualifier.get().value());
                if (ApplicationSuppliedClients.hasTarget(named)) {
                    return named;
                }
            }
            return name(service, ClientUtil.DEFAULT_CLIENT_NAME);
        }
    }
}
