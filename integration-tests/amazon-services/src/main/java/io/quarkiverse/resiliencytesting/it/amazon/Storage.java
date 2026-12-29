package io.quarkiverse.resiliencytesting.it.amazon;

import jakarta.enterprise.context.ApplicationScoped;

import io.quarkiverse.amazon.common.AmazonClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * Counts what is stored in DynamoDB and S3, through the default clients and two named ones.
 */
@ApplicationScoped
public class Storage {

    private final DynamoDbClient dynamoDb;
    private final S3Client s3;
    private final S3Client reports;
    private final S3Client archive;

    public Storage(DynamoDbClient dynamoDb, S3Client s3, @AmazonClient("reports") S3Client reports,
            @AmazonClient("archive") S3Client archive) {
        this.dynamoDb = dynamoDb;
        this.s3 = s3;
        this.reports = reports;
        this.archive = archive;
    }

    public int tables() {
        return dynamoDb.listTables().tableNames().size();
    }

    public int buckets() {
        return s3.listBuckets().buckets().size();
    }

    public int reportBuckets() {
        return reports.listBuckets().buckets().size();
    }

    public int archiveBuckets() {
        return archive.listBuckets().buckets().size();
    }
}
