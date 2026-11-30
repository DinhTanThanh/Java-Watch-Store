package com.example.demo.config;

import com.example.demo.model.ProductImage;
import com.example.demo.repository.ProductImageRepository;
import com.example.demo.service.FileStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@Component
public class ImageMigrationRunner implements CommandLineRunner {

    @Autowired
    private ProductImageRepository productImageRepository;

    @Autowired
    private FileStorageService fileStorageService;

    @Override
    public void run(String... args) throws Exception {
        System.out.println("========== BẮT ĐẦU KIỂM TRA VÀ TẢI ẢNH (AUTO MIGRATION) ==========");
        List<ProductImage> images = productImageRepository.findAll();
        int countDownload = 0;
        int countMove = 0;
        int skipCount = 0;
        int errCount = 0;

        for (ProductImage img : images) {
            try {
                if (img.getImageUrl() != null) {
                    String productName = (img.getProduct() != null && img.getProduct().getName() != null) 
                                         ? img.getProduct().getName() 
                                         : "san-pham";
                    String productId = (img.getProduct() != null) 
                                         ? String.valueOf(img.getProduct().getId()) 
                                         : "unknown";
                    
                    String expectedPrefix = "/uploads/products/" + productId + "/";

                    if (img.getImageUrl().startsWith("http")) {
                        // Trạng thái 1: Ảnh vẫn còn là link web -> Tải về máy
                        String localUrl = fileStorageService.downloadImageIfNotExists(
                                img.getImageUrl(), 
                                productId, 
                                productName, 
                                img.getImageId()
                        );
                        
                        if (!img.getImageUrl().equals(localUrl)) {
                            img.setImageUrl(localUrl);
                            productImageRepository.save(img);
                            countDownload++;
                            System.out.println("[TẢI MỚI TỪ WEB] " + productName + " -> " + localUrl);
                        }
                    } else if (img.getImageUrl().startsWith("/uploads/") && !img.getImageUrl().startsWith(expectedPrefix)) {
                        // Trạng thái 2: Ảnh đã ở local (do bạn ấn nút chạy lúc nãy) 
                        // NHƯNG nó đang nằm sai thư mục (chưa có mã sản phẩm). Cần dời file vào folder mới.
                        String oldPhysicalPathStr = "." + img.getImageUrl(); // . /uploads/products/dong-ho.jpg
                        Path oldPath = Paths.get(oldPhysicalPathStr);
                        
                        if (Files.exists(oldPath)) {
                            String newLocalUrl = fileStorageService.moveLocalImageToProductFolder(
                                    oldPath, productId, productName, img.getImageId());
                            
                            img.setImageUrl(newLocalUrl);
                            productImageRepository.save(img);
                            countMove++;
                            System.out.println("[DỜI FOLDER LOCAL] " + productName + " -> " + newLocalUrl);
                        } else {
                            System.err.println("[KHÔNG TÌM THẤY FILE CŨ] " + oldPath.toAbsolutePath());
                        }
                    } else {
                        // Trạng thái 3: Ảnh đã ở local VÀ đúng chuẩn thư mục chứa mã sản phẩm
                        skipCount++;
                    }
                }
            } catch (Exception e) {
                errCount++;
                System.err.println("[LỖI TẢI ẢNH] ID: " + img.getImageId() + " - Lỗi: " + e.getMessage());
            }
        }
        
        System.out.println("========== HOÀN TẤT TẢI VÀ SẮP XẾP ẢNH ==========");
        System.out.println("Tải mới từ mạng: " + countDownload);
        System.out.println("Dời vào folder sản phẩm: " + countMove);
        System.out.println("Bỏ qua (Đã đúng chuẩn): " + skipCount);
        System.out.println("Lỗi: " + errCount);
    }
}
