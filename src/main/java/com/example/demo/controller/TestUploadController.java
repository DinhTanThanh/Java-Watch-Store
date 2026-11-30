package com.example.demo.controller;

import com.example.demo.model.ProductImage;
import com.example.demo.repository.ProductImageRepository;
import com.example.demo.service.FileStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/upload-test")
public class TestUploadController {

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private ProductImageRepository productImageRepository;

    // Giao diện HTML đơn giản để test upload
    @GetMapping
    public String showUploadForm() {
        return "<!DOCTYPE html>" +
               "<html><head><meta charset='UTF-8'><title>Test Upload Ảnh</title></head>" +
               "<body style='font-family: sans-serif; padding: 20px;'>" +
               "<h2>Test tính năng lưu ảnh theo tên đồ vật</h2>" +
               "<form method='POST' action='/api/upload-test' enctype='multipart/form-data'>" +
               "    <label>Chọn ảnh từ máy:</label><br/>" +
               "    <input type='file' name='image' required /><br/><br/>" +
               "    <label>Nhập tên đồ vật (VD: Đồng hồ Rolex 123):</label><br/>" +
               "    <input type='text' name='productName' required style='width: 300px; padding: 5px;'/><br/><br/>" +
               "    <button type='submit' style='padding: 10px 20px; background: blue; color: white; border: none;'>Upload & Lưu Ảnh</button>" +
               "</form>" +
               "</body></html>";
    }

    // Xử lý upload khi nhấn nút
    @PostMapping
    public String handleFileUpload(@RequestParam("image") MultipartFile image,
                                   @RequestParam("productName") String productName) {
        try {
            // Gọi FileStorageService để lưu
            String imageUrl = fileStorageService.storeFileAsItemName(image, "products", productName);
            
            return "<h3>Upload Thành Công!</h3>" +
                   "<p>Đường dẫn trong database sẽ là: <b>" + imageUrl + "</b></p>" +
                   "<p>Ảnh đã được lưu vào folder: <b>uploads/products/</b></p>" +
                   "<p>Xem ảnh ngay bên dưới:</p>" +
                   "<img src='" + imageUrl + "' width='300' style='border: 1px solid #ccc; padding: 5px;' />" +
                   "<br/><br/><a href='/api/upload-test'>Tải thêm ảnh khác</a>";
        } catch (Exception e) {
            return "<h3>Lỗi khi upload:</h3><p>" + e.getMessage() + "</p>";
        }
    }

    // Tự động tải tất cả các ảnh dạng link (http/https) trong database về local
    @GetMapping("/migrate-images")
    public String migrateImages() {
        List<ProductImage> images = productImageRepository.findAll();
        int count = 0;
        int errCount = 0;
        StringBuilder result = new StringBuilder("<h3>Kết quả tải ảnh tự động:</h3><ul>");

        for (ProductImage img : images) {
            if (img.getImageUrl() != null && img.getImageUrl().startsWith("http")) {
                try {
                    String productName = (img.getProduct() != null && img.getProduct().getName() != null) 
                                         ? img.getProduct().getName() 
                                         : "san-pham";
                    
                    // Tải ảnh về
                    String localUrl = fileStorageService.downloadImageFromUrl(img.getImageUrl(), "products", productName);
                    
                    // Cập nhật database
                    img.setImageUrl(localUrl);
                    productImageRepository.save(img);
                    
                    count++;
                    result.append("<li><span style='color:green;'>Thành công</span>: " + productName + " -> " + localUrl + "</li>");
                } catch (Exception e) {
                    errCount++;
                    result.append("<li><span style='color:red;'>Lỗi tải (" + img.getImageUrl() + ")</span>: " + e.getMessage() + "</li>");
                }
            }
        }
        
        result.append("</ul>");
        result.append("<p>Đã tải thành công: <b>").append(count).append("</b> ảnh.</p>");
        result.append("<p>Số ảnh lỗi: <b>").append(errCount).append("</b> ảnh.</p>");
        return result.toString();
    }
}
