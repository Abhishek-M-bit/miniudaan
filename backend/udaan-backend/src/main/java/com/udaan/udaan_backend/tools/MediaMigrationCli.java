package com.udaan.udaan_backend.tools;

import com.udaan.udaan_backend.service.storage.LocalMediaStorageService;
import com.udaan.udaan_backend.service.storage.S3MediaStorageConfig;
import com.udaan.udaan_backend.service.storage.S3MediaStorageProperties;
import com.udaan.udaan_backend.service.storage.S3MediaStorageService;
import com.udaan.udaan_backend.tools.LocalToS3MediaMigrator.MediaMigrationItem;
import com.udaan.udaan_backend.tools.LocalToS3MediaMigrator.MigrationOptions;
import com.udaan.udaan_backend.tools.LocalToS3MediaMigrator.MigrationReport;
import software.amazon.awssdk.services.s3.S3Client;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Explicit standalone CLI for migrating local UDAAN portfolio files to S3-compatible storage.
 * Never invoked on application startup. Defaults to --dry-run unless --execute or --verify-only is passed.
 */
public class MediaMigrationCli {

    public static void main(String[] args) throws Exception {
        Set<String> flags = Set.copyOf(Arrays.asList(args));
        boolean execute = flags.contains("--execute");
        boolean verifyOnly = flags.contains("--verify-only");
        boolean noVerify = flags.contains("--no-verify");
        boolean dryRun = !execute && !verifyOnly;

        String uploadDir = env("UDAAN_UPLOAD_DIR", "uploads/portfolio");
        S3MediaStorageProperties s3Props = new S3MediaStorageProperties(
                "s3",
                env("UDAAN_S3_ENDPOINT", ""),
                env("UDAAN_S3_REGION", "us-east-1"),
                env("UDAAN_S3_BUCKET", ""),
                env("UDAAN_S3_ACCESS_KEY", ""),
                env("UDAAN_S3_SECRET_KEY", ""),
                Boolean.parseBoolean(env("UDAAN_S3_PATH_STYLE_ACCESS", "true")),
                env("UDAAN_S3_KEY_PREFIX", "")
        );
        s3Props.validateForS3();

        List<MediaMigrationItem> dbItems = loadStorageItemsReadOnly();
        LocalMediaStorageService localSource = new LocalMediaStorageService(uploadDir);

        S3MediaStorageConfig config = new S3MediaStorageConfig();
        try (S3Client s3Client = config.udaanS3Client(s3Props)) {
            S3MediaStorageService s3Target = new S3MediaStorageService(s3Client, s3Props);
            LocalToS3MediaMigrator migrator = new LocalToS3MediaMigrator(localSource, s3Target);

            MigrationOptions options = new MigrationOptions(dryRun, verifyOnly, true, !noVerify);
            MigrationReport report = migrator.migrate(dbItems, options);
            printReport(report);

            if (report.hasErrors()) {
                System.exit(1);
            }
        }
    }

    private static List<MediaMigrationItem> loadStorageItemsReadOnly() throws SQLException {
        String dbUrl = env("SPRING_DATASOURCE_URL", "jdbc:mysql://localhost:3306/udaan_db");
        String dbUser = env("SPRING_DATASOURCE_USERNAME", "udaan_app");
        String dbPassword = System.getenv("UDAAN_DB_PASSWORD");
        if (dbPassword == null || dbPassword.isBlank()) {
            throw new IllegalStateException("UDAAN_DB_PASSWORD must be set to inspect existing media records.");
        }

        List<MediaMigrationItem> items = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword)) {
            conn.setReadOnly(true);

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT profile_photo_storage_key, profile_photo_content_type, profile_photo_size "
                            + "FROM talents WHERE profile_photo_storage_key IS NOT NULL AND profile_photo_storage_key <> ''"
            );
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long size = rs.getLong("profile_photo_size");
                    items.add(new MediaMigrationItem(
                            rs.getString("profile_photo_storage_key"),
                            rs.getString("profile_photo_content_type"),
                            rs.wasNull() ? null : size
                    ));
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT storage_key, content_type, file_size "
                            + "FROM portfolio_media WHERE storage_key IS NOT NULL AND storage_key <> ''"
            );
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long size = rs.getLong("file_size");
                    items.add(new MediaMigrationItem(
                            rs.getString("storage_key"),
                            rs.getString("content_type"),
                            rs.wasNull() ? null : size
                    ));
                }
            }
        }
        return items;
    }

    private static void printReport(MigrationReport report) {
        String mode = report.verifyOnly() ? "VERIFY-ONLY" : (report.dryRun() ? "DRY-RUN" : "EXECUTE");
        System.out.println("=== UDAAN Local -> S3 Migration Report (" + mode + ") ===");
        System.out.println("Total DB storage keys inspected : " + report.totalKeys());
        System.out.println("Already present (resumed/skip)  : " + report.alreadyPresentCount());
        if (report.dryRun()) {
            System.out.println("Would upload on --execute       : " + report.wouldUploadCount());
        } else {
            System.out.println("Uploaded objects                : " + report.uploadedCount());
        }
        System.out.println("Verified in S3                  : " + report.verifiedCount());
        System.out.println("Missing local files             : " + report.missingSourceKeys().size());
        System.out.println("Failures                        : " + report.failedItems().size());

        for (String missing : report.missingSourceKeys()) {
            System.err.println("  [MISSING LOCAL] " + missing);
        }
        for (String failed : report.failedItems()) {
            System.err.println("  [FAILED] " + failed);
        }
    }

    private static String env(String name, String defaultValue) {
        String val = System.getenv(name);
        return (val != null && !val.isBlank()) ? val : defaultValue;
    }
}
