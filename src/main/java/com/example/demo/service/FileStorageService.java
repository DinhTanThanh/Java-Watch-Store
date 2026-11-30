package com.example.demo.service;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.Normalizer;
import java.util.regex.Pattern;

@Service
public class FileStorageService {

    // Thư mục gốc để lưu ảnh
    private final Path rootLocation = Paths.get("uploads");

    public FileStorageService() {
        try {
            // Tự động tạo thư mục uploads nếu chưa có
            Files.createDirectories(rootLocation);
        } catch (IOException e) {
            throw new RuntimeException("Could not initialize storage location", e);
        }
    }

    /**
     * Hàm lưu ảnh với tên dựa theo tên sản phẩm (đồ vật)
     * @param file File ảnh được upload lên
     * @param subFolder Thư mục con (ví dụ: "products", "brands")
     * @param itemName Tên đồ vật (ví dụ: "Đồng hồ Rolex Submariner")
     * @return Đường dẫn tương đối để lưu vào database (VD: /uploads/products/dong-ho-rolex-submariner.jpg)
     */
    public String storeFileAsItemName(MultipartFile file, String subFolder, String itemName) throws IOException {
        if (file.isEmpty()) {
            throw new IOException("Failed to store empty file.");
        }

        // 1. Tạo thư mục con nếu chưa có (vd: uploads/products)
        Path targetFolder = this.rootLocation.resolve(subFolder);
        Files.createDirectories(targetFolder);

        // 2. Lấy phần mở rộng của file (vd: .jpg, .png)
        String originalFilename = StringUtils.cleanPath(file.getOriginalFilename());
        String fileExtension = "";
        if (originalFilename.contains(".")) {
            fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }

        // 3. Chuyển đổi tên đồ vật thành định dạng tên file chuẩn (slug)
        String safeItemName = toSlug(itemName);

        // 4. Ghép thành tên file hoàn chỉnh (Thêm currentTimeMillis một chút để tránh 100% trùng lặp nếu trùng tên)
        // Nếu giảng viên yêu cầu ĐÚNG tên không có số time, bạn có thể xóa System.currentTimeMillis()
        String newFilename = safeItemName + "-" + System.currentTimeMillis() + fileExtension;

        // 5. Đường dẫn lưu file vật lý trên máy tính
        Path targetLocation = targetFolder.resolve(newFilename);

        // 6. Copy file vào thư mục
        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, targetLocation, StandardCopyOption.REPLACE_EXISTING);
        }

        // 7. Trả về đường dẫn để lưu vào database (giúp trình duyệt có thể truy cập qua WebMvcConfig)
        // Kết quả sẽ là: /uploads/{subFolder}/{newFilename}
        return "/uploads/" + subFolder + "/" + newFilename;
    }

    /**
     * Hàm tải ảnh từ một đường link (URL) và lưu về local theo tên đồ vật
     * @param imageUrl Đường link ảnh trên mạng (vd: http://...)
     * @param subFolder Thư mục con
     * @param itemName Tên đồ vật
     * @return Đường dẫn tương đối lưu vào DB
     */
    public String downloadImageFromUrl(String imageUrl, String subFolder, String itemName) throws IOException {
        java.net.URL url = new java.net.URL(imageUrl);
        java.net.HttpURLConnection connection = (java.net.HttpURLConnection) url.openConnection();
        connection.setRequestProperty("User-Agent", "Mozilla/5.0"); // Tránh bị chặn bởi một số server

        // Lấy extension từ URL hoặc gán mặc định là .jpg
        String fileExtension = ".jpg";
        if (imageUrl.contains(".") && imageUrl.lastIndexOf(".") > imageUrl.lastIndexOf("/")) {
            String ext = imageUrl.substring(imageUrl.lastIndexOf("."));
            if (ext.length() <= 5) {
                fileExtension = ext;
            }
        }

        Path targetFolder = this.rootLocation.resolve(subFolder);
        Files.createDirectories(targetFolder);

        String safeItemName = toSlug(itemName);
        String newFilename = safeItemName + "-" + System.currentTimeMillis() + fileExtension;
        Path targetLocation = targetFolder.resolve(newFilename);

        try (InputStream in = connection.getInputStream()) {
            Files.copy(in, targetLocation, StandardCopyOption.REPLACE_EXISTING);
        }

        return "/uploads/" + subFolder + "/" + newFilename;
    }

    /**
     * Hàm tải ảnh với logic kiểm tra xem file đã tồn tại chưa và lưu vào thư mục có tên mã sản phẩm
     */
    public String downloadImageIfNotExists(String imageUrl, String productId, String itemName, Long imageId) throws IOException {
        java.net.URL url = new java.net.URL(imageUrl);
        java.net.HttpURLConnection connection = (java.net.HttpURLConnection) url.openConnection();
        connection.setRequestProperty("User-Agent", "Mozilla/5.0");

        String fileExtension = ".jpg";
        if (imageUrl.contains(".") && imageUrl.lastIndexOf(".") > imageUrl.lastIndexOf("/")) {
            String ext = imageUrl.substring(imageUrl.lastIndexOf("."));
            if (ext.length() <= 5) {
                fileExtension = ext;
            }
        }

        // Tạo thư mục uploads/products/{productId}
        Path targetFolder = this.rootLocation.resolve("products").resolve(productId);
        Files.createDirectories(targetFolder);

        // Tên file là: {slug-ten-san-pham}-{imageId}.jpg
        String safeItemName = toSlug(itemName);
        String newFilename = safeItemName + "-" + imageId + fileExtension;
        Path targetLocation = targetFolder.resolve(newFilename);

        // Kiểm tra xem file đã tồn tại trên local chưa
        if (!Files.exists(targetLocation)) {
            // Nếu chưa tồn tại thì mới tải xuống
            try (InputStream in = connection.getInputStream()) {
                Files.copy(in, targetLocation, StandardCopyOption.REPLACE_EXISTING);
            }
        }

        return "/uploads/products/" + productId + "/" + newFilename;
    }

    /**
     * Hàm dời một file local có sẵn vào đúng thư mục chứa mã sản phẩm
     */
    public String moveLocalImageToProductFolder(Path oldPhysicalPath, String productId, String itemName, Long imageId) throws IOException {
        String oldFilename = oldPhysicalPath.getFileName().toString();
        String fileExtension = "";
        if (oldFilename.contains(".")) {
            fileExtension = oldFilename.substring(oldFilename.lastIndexOf("."));
        }

        // Tạo thư mục uploads/products/{productId}
        Path targetFolder = this.rootLocation.resolve("products").resolve(productId);
        Files.createDirectories(targetFolder);

        String safeItemName = toSlug(itemName);
        String newFilename = safeItemName + "-" + imageId + fileExtension;
        Path targetLocation = targetFolder.resolve(newFilename);

        // Dời file
        if (!Files.exists(targetLocation)) {
            Files.move(oldPhysicalPath, targetLocation, StandardCopyOption.REPLACE_EXISTING);
        }

        return "/uploads/products/" + productId + "/" + newFilename;
    }

    /**
     * Hàm lưu file ảnh tải lên từ máy vào thẳng thư mục của sản phẩm
     */
    public String storeMultipartFileToProductFolder(MultipartFile file, String productId, String itemName, Long imageId) throws IOException {
        if (file.isEmpty()) {
            throw new IOException("Failed to store empty file.");
        }

        // 1. Tạo thư mục con uploads/products/{productId}
        Path targetFolder = this.rootLocation.resolve("products").resolve(productId);
        Files.createDirectories(targetFolder);

        // 2. Lấy phần mở rộng
        String originalFilename = StringUtils.cleanPath(file.getOriginalFilename());
        String fileExtension = "";
        if (originalFilename.contains(".")) {
            fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }

        // 3. Tên file: {slug-ten-san-pham}-{imageId}.jpg
        String safeItemName = toSlug(itemName);
        String newFilename = safeItemName + "-" + imageId + fileExtension;
        Path targetLocation = targetFolder.resolve(newFilename);

        // 4. Lưu file
        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, targetLocation, StandardCopyOption.REPLACE_EXISTING);
        }

        return "/uploads/products/" + productId + "/" + newFilename;
    }

    /**
     * Hàm tiện ích giúp chuyển tiếng Việt có dấu, khoảng trắng thành không dấu và dấu gạch nối
     * Ví dụ: "Đồng hồ Rolex" -> "dong-ho-rolex"
     */
    private String toSlug(String input) {
        if (input == null || input.isEmpty()) return "";
        // Bỏ khoảng trắng dư thừa
        String noWhitespace = input.trim().replaceAll("\\s+", "-");
        // Bỏ dấu tiếng Việt
        String normalized = Normalizer.normalize(noWhitespace, Normalizer.Form.NFD);
        String slug = Pattern.compile("\\p{InCombiningDiacriticalMarks}+").matcher(normalized).replaceAll("");
        // Chỉ giữ lại chữ cái, số và dấu gạch nối, chuyển về viết thường
        slug = slug.replaceAll("[^a-zA-Z0-9-]", "").toLowerCase();
        return slug;
    }
}
