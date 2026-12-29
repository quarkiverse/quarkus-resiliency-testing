package io.quarkiverse.resiliencytesting.it.amazon;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;

import io.quarkiverse.amazon.common.AmazonClient.AmazonClientLiteral;
import io.quarkiverse.resiliencytesting.ActiveFault;
import io.quarkiverse.resiliencytesting.Faults;
import io.quarkiverse.resiliencytesting.Target;
import io.quarkiverse.resiliencytesting.junit.NetworkFaultsProfile;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import software.amazon.awssdk.services.dynamodb.DynamoDbAsyncClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Exception;

/**
 * DynamoDB and S3 from Dev Services behind the proxy; a client is addressed by the type and qualifier it is injected with.
 */
@QuarkusTest
@QuarkusTestResource(ArchiveStub.class)
@TestProfile(NetworkFaultsProfile.class)
public class AmazonServicesFaultsTest {

    @Inject
    Faults faults;

    @Inject
    Storage storage;

    @Test
    public void retriesOfTheSdkAbsorbTwoErrors() {
        Target dynamoDb = faults.target(DynamoDbClient.class);
        long before = dynamoDb.traffic().httpRequestsSeen();

        try (ActiveFault f = dynamoDb.http().forFirst(2).http().respondsWith(503)) {
            assertDoesNotThrow(storage::tables);
        }

        assertEquals(3, dynamoDb.traffic().httpRequestsSeen() - before);
    }

    @Test
    public void oneServiceFailsAndTheOtherKeepsWorking() {
        try (ActiveFault f = faults.target(DynamoDbClient.class).http().respondsWith(503)) {
            assertEquals(503, assertThrows(DynamoDbException.class, storage::tables).statusCode());
            assertDoesNotThrow(storage::buckets);
        }

        assertDoesNotThrow(storage::tables);
    }

    @Test
    public void syncAndAsyncClientsShareTheirTarget() {
        assertEquals(faults.target(DynamoDbClient.class).name(), faults.target(DynamoDbAsyncClient.class).name());
    }

    @Test
    public void namedClientWithItsOwnEndpointHasItsOwnTarget() {
        Target archive = faults.target(S3Client.class, new AmazonClientLiteral("archive"));

        try (ActiveFault f = archive.http().respondsWith(403)) {
            assertEquals(403, assertThrows(S3Exception.class, storage::archiveBuckets).statusCode());
            assertDoesNotThrow(storage::buckets);
        }

        assertEquals(0, storage.archiveBuckets());
    }

    @Test
    public void namedClientWithoutAnEndpointSharesTheDefaultTarget() {
        Target reports = faults.target(S3Client.class, new AmazonClientLiteral("reports"));

        try (ActiveFault f = reports.http().respondsWith(403)) {
            assertEquals(403, assertThrows(S3Exception.class, storage::reportBuckets).statusCode());
        }

        assertDoesNotThrow(storage::reportBuckets);
    }
}
