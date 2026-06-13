package com.poc.migration_poc.util;

import com.poc.migration_poc.exception.MigrationException;

import lombok.extern.slf4j.Slf4j;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

@Slf4j
public final class StreamUtils {

    private StreamUtils() {}

    private static final int BUFFER_SIZE = 8 * 1024; // 8 KB per read


    public static byte[] toByteArray(InputStream inputStream) {
        try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[BUFFER_SIZE];
            int bytesRead;
            while ((bytesRead = inputStream.read(chunk)) != -1) {
                buffer.write(chunk, 0, bytesRead);
            }
            return buffer.toByteArray();
        } catch (IOException e) {
            throw new MigrationException(
                    "Failed to read InputStream to byte array: " + e.getMessage(),
                    "STREAM_READ_ERROR", e);
        }
    }


    public static long copyStream(InputStream source,
                                  OutputStream destination) {
        try {
            byte[] buffer  = new byte[BUFFER_SIZE];
            long   total   = 0;
            int    bytesRead;
            while ((bytesRead = source.read(buffer)) != -1) {
                destination.write(buffer, 0, bytesRead);
                total += bytesRead;
            }
            destination.flush();
            log.debug("Stream copy complete: {} bytes transferred", total);
            return total;
        } catch (IOException e) {
            throw new MigrationException(
                    "Stream copy failed: " + e.getMessage(),
                    "STREAM_COPY_ERROR", e);
        }
    }


    public static void closeQuietly(InputStream stream) {
        if (stream != null) {
            try { stream.close(); }
            catch (IOException e) {
                log.warn("Failed to close InputStream: {}", e.getMessage());
            }
        }
    }


    public static long sizeOf(InputStream inputStream) {
        try {
            long count = 0;
            byte[] buf = new byte[BUFFER_SIZE];
            int n;
            while ((n = inputStream.read(buf)) != -1) count += n;
            return count;
        } catch (IOException e) {
            throw new MigrationException(
                    "Failed to measure stream size: " + e.getMessage(),
                    "STREAM_SIZE_ERROR", e);
        }
    }
}
