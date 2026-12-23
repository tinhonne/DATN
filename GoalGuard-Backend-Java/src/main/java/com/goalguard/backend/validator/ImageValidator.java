package com.goalguard.backend.validator;

import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.UploadError;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.stereotype.Component;

@Component
public class ImageValidator {
    // Bound decoded image memory independently of the compressed upload size.
    private static final long MAX_PIXELS = 25_000_000L;

    public String validate(String fileName, String contentType, byte[] bytes) {
        String extension = extension(fileName);
        String expected = switch (extension) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "gif" -> "image/gif";
            case "webp" -> "image/webp";
            default -> throw invalid();
        };
        if (!expected.equalsIgnoreCase(contentType)) {
            throw invalid();
        }
        if ("webp".equals(extension)) {
            validateWebp(bytes);
        } else {
            validateRaster(expected, bytes);
        }
        return expected;
    }

    private static String extension(String fileName) {
        if (fileName == null) {
            throw invalid();
        }
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static void validateRaster(String expected, byte[] bytes) {
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw invalid();
            }
            ImageReader reader = readers.next();
            try {
                String mime = "image/" + reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!expected.equals(mime)) {
                    throw invalid();
                }
                reader.setInput(input, false, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || (long) width * height > MAX_PIXELS
                    || reader.read(0) == null) {
                    throw invalid();
                }
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException exception) {
            throw invalid();
        }
    }

    // Java 17 ImageIO has no built-in WebP decoder. Check the RIFF container,
    // exact chunk boundaries and VP8/VP8L frame headers (including animated frames).
    private static void validateWebp(byte[] bytes) {
        if (bytes.length < 20 || !matches(bytes, 0, "RIFF")
            || !matches(bytes, 8, "WEBP") || uint32(bytes, 4) != bytes.length - 8L
            || !(matches(bytes, 12, "VP8 ") || matches(bytes, 12, "VP8L") || matches(bytes, 12, "VP8X"))) {
            throw invalid();
        }
        boolean image = validateChunks(bytes, 12, bytes.length, true);
        if (!image) {
            throw invalid();
        }
    }

    private static boolean validateChunks(byte[] bytes, int start, int end, boolean topLevel) {
        boolean image = false;
        int offset = start;
        while (offset < end) {
            if (end - offset < 8) {
                throw invalid();
            }
            long size = uint32(bytes, offset + 4);
            int data = offset + 8;
            long next = data + size + (size & 1);
            if (next > end) {
                throw invalid();
            }
            if (matches(bytes, offset, "VP8 ")) {
                if (size <= 10 || (bytes[data] & 1) != 0 || (bytes[data + 3] & 255) != 157
                    || (bytes[data + 4] & 255) != 1 || (bytes[data + 5] & 255) != 42) {
                    throw invalid();
                }
                validateDimensions((bytes[data + 6] & 255) | (bytes[data + 7] & 63) << 8,
                    (bytes[data + 8] & 255) | (bytes[data + 9] & 63) << 8);
                image = true;
            } else if (matches(bytes, offset, "VP8L")) {
                if (size <= 5 || (bytes[data] & 255) != 47 || (bytes[data + 4] & 224) != 0) {
                    throw invalid();
                }
                long dimensions = uint32(bytes, data + 1);
                validateDimensions((dimensions & 16383) + 1, ((dimensions >> 14) & 16383) + 1);
                image = true;
            } else if (matches(bytes, offset, "VP8X")) {
                if (!topLevel || offset != start || size != 10) {
                    throw invalid();
                }
                validateDimensions(uint24(bytes, data + 4) + 1, uint24(bytes, data + 7) + 1);
            } else if (matches(bytes, offset, "ANMF")) {
                if (!topLevel || size < 16 || !validateChunks(bytes, data + 16, (int) (data + size), false)) {
                    throw invalid();
                }
                validateDimensions(uint24(bytes, data + 6) + 1, uint24(bytes, data + 9) + 1);
                image = true;
            }
            offset = (int) next;
        }
        return image;
    }

    private static boolean matches(byte[] bytes, int offset, String signature) {
        if (offset < 0 || offset + signature.length() > bytes.length) {
            return false;
        }
        for (int i = 0; i < signature.length(); i++) {
            if (bytes[offset + i] != signature.charAt(i)) {
                return false;
            }
        }
        return true;
    }

    private static void validateDimensions(long width, long height) {
        if (width <= 0 || height <= 0 || width * height > MAX_PIXELS) {
            throw invalid();
        }
    }

    private static long uint24(byte[] bytes, int offset) {
        return (bytes[offset] & 255L) | (bytes[offset + 1] & 255L) << 8 | (bytes[offset + 2] & 255L) << 16;
    }

    private static long uint32(byte[] bytes, int offset) {
        return (bytes[offset] & 255L) | (bytes[offset + 1] & 255L) << 8
            | (bytes[offset + 2] & 255L) << 16 | (bytes[offset + 3] & 255L) << 24;
    }

    private static AppException invalid() {
        return new AppException(UploadError.UPLOAD_INVALID_IMAGE);
    }
}
