package io.quarkiverse.resiliencytesting.amazon.deployment;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.inject.Singleton;

import io.quarkiverse.amazon.common.deployment.AmazonClientExtensionBuildItem;
import io.quarkiverse.resiliencytesting.amazon.runtime.internal.AmazonTargets;
import io.quarkiverse.resiliencytesting.amazon.runtime.internal.AmazonTargetsRecorder;
import io.quarkiverse.resiliencytesting.deployment.spi.NetworkFaultTargetBuildItem;
import io.quarkiverse.resiliencytesting.deployment.spi.NetworkFaultsEnabled;
import io.quarkiverse.resiliencytesting.spi.BeanTargetResolver;
import io.quarkiverse.resiliencytesting.spi.TargetDescriptor;
import io.quarkus.arc.deployment.SyntheticBeanBuildItem;
import io.quarkus.deployment.IsNormal;
import io.quarkus.deployment.annotations.BuildProducer;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.annotations.BuildSteps;
import io.quarkus.deployment.annotations.ExecutionTime;
import io.quarkus.deployment.annotations.Record;

/**
 * The targets of every service the application has an extension of Quarkus Amazon Services for, from the build item
 * each of those extensions declares itself with, and the resolver bean that knows their clients.
 */
@BuildSteps(onlyIf = NetworkFaultsEnabled.class, onlyIfNot = IsNormal.class)
class AmazonTargetsProcessor {

    @BuildStep
    void targets(List<AmazonClientExtensionBuildItem> services, BuildProducer<NetworkFaultTargetBuildItem> targets) {
        for (AmazonClientExtensionBuildItem service : services) {
            for (TargetDescriptor descriptor : AmazonTargets.descriptors(service.getConfigName())) {
                targets.produce(new NetworkFaultTargetBuildItem(descriptor));
            }
        }
    }

    @BuildStep
    @Record(ExecutionTime.STATIC_INIT)
    SyntheticBeanBuildItem resolver(List<AmazonClientExtensionBuildItem> services, AmazonTargetsRecorder recorder) {
        Map<String, String> clients = new HashMap<>();
        for (AmazonClientExtensionBuildItem service : services) {
            clients.put(service.getSyncClientName().toString(), service.getConfigName());
            clients.put(service.getAsyncClientName().toString(), service.getConfigName());
        }
        return SyntheticBeanBuildItem.configure(AmazonTargets.Resolver.class)
                .addType(BeanTargetResolver.class)
                .scope(Singleton.class)
                .runtimeValue(recorder.resolver(clients))
                .done();
    }
}
