package com.example.demo.controller;

import com.example.demo.model.Customer;
import com.example.demo.model.Role;
import com.example.demo.repository.CustomerRepository;
import com.example.demo.repository.RoleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.http.ResponseEntity;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class StoreController {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private com.example.demo.service.FileStorageService fileStorageService;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private com.example.demo.repository.ProductRepository productRepository;

    // 1. Trang Chủ
    @GetMapping({"/", "/home"})
    public String viewHomePage(Model model, org.springframework.security.core.Authentication authentication) {
        org.springframework.data.domain.Page<com.example.demo.model.Product> newProductsPage = productRepository.findByDeletedFalse(org.springframework.data.domain.PageRequest.of(0, 12, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "id")));
        java.util.List<com.example.demo.model.Product> newProducts = newProductsPage.getContent();
        
        java.util.List<com.example.demo.model.Product> featuredProducts = productRepository.findTopSellingProducts(org.springframework.data.domain.PageRequest.of(0, 8));
        
        model.addAttribute("newProducts", newProducts);
        model.addAttribute("featuredProducts", featuredProducts);

        java.util.Set<Long> wishlistedProductIds = new java.util.HashSet<>();
        if (authentication != null && authentication.isAuthenticated()) {
            String email = authentication.getName();
            com.example.demo.model.Customer customer = customerRepository.findByEmail(email).orElse(null);
            if (customer != null) {
                wishlistedProductIds = wishlistItemRepository.findByCustomer(customer).stream()
                        .map(item -> item.getProduct().getId())
                        .collect(java.util.stream.Collectors.toSet());
            }
        }
        model.addAttribute("wishlistedProductIds", wishlistedProductIds);

        return "user/Home"; // Trỏ vào file Home.html trong thư mục user
    }

    // 2. Trang Cửa Hàng (Danh sách sản phẩm)
    @GetMapping("/cuahang")
    public String viewCuaHangPage() {
        return "user/CuaHang";
    }

    @Autowired
    private com.example.demo.repository.OrderDetailRepository orderDetailRepository;

    // 3. Trang Chi Tiết Sản Phẩm
    @GetMapping("/chitietsanpham")
    public String viewChiTietSanPhamPage(@RequestParam("id") Long id, Model model, org.springframework.security.core.Authentication authentication) {
        com.example.demo.model.Product product = productRepository.findById(id).orElse(null);
        if (product != null) {
            model.addAttribute("product", product);
            java.util.List<com.example.demo.model.Review> reviews = reviewRepository.findByProductIdOrderByReviewDateDesc(id);
            model.addAttribute("reviews", reviews);

            // Calculate actual sold quantity from completed/active orders
            int soldQuantity = orderDetailRepository.sumQuantityByProductId(id);
            model.addAttribute("soldQuantity", soldQuantity);

            // Calculate average rating
            double averageRating = 0.0;
            if (reviews != null && !reviews.isEmpty()) {
                double total = 0;
                for (com.example.demo.model.Review r : reviews) {
                    total += r.getRating();
                }
                averageRating = total / reviews.size();
                averageRating = Math.round(averageRating * 10.0) / 10.0;
            }
            model.addAttribute("averageRating", averageRating);

            // Fetch related products (same category, excluding current product)
            if (product.getCategory() != null) {
                java.util.List<com.example.demo.model.Product> related = productRepository.findTop4ByCategoryAndIdNot(product.getCategory(), id);
                model.addAttribute("relatedProducts", related);
            }

            java.util.Set<Long> wishlistedProductIds = new java.util.HashSet<>();
            if (authentication != null && authentication.isAuthenticated()) {
                String email = authentication.getName();
                com.example.demo.model.Customer customer = customerRepository.findByEmail(email).orElse(null);
                if (customer != null) {
                    wishlistedProductIds = wishlistItemRepository.findByCustomer(customer).stream()
                            .map(item -> item.getProduct().getId())
                            .collect(java.util.stream.Collectors.toSet());
                }
            }
            model.addAttribute("wishlistedProductIds", wishlistedProductIds);
        }
        return "user/ChiTietSanPham";
    }

    @Autowired
    private com.example.demo.repository.ReviewRepository reviewRepository;

    @Autowired
    private com.example.demo.repository.BrandRepository brandRepository;

    @Autowired
    private com.example.demo.repository.CategoryRepository categoryRepository;

    @Autowired
    private com.example.demo.repository.ProductImageRepository productImageRepository;

    @Autowired
    private com.example.demo.repository.PromotionRepository promotionRepository;

    // 4. Trang Bộ Sưu Tập
    @GetMapping("/bosuatap")
    public String viewBoSuaTapPage(
            @RequestParam(name = "brandId", required = false) Long brandId,
            @RequestParam(name = "minPrice", required = false) Double minPrice,
            @RequestParam(name = "maxPrice", required = false) Double maxPrice,
            @RequestParam(name = "material", required = false) String material,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "sort", required = false, defaultValue = "newest") String sort,
            @RequestParam(name = "page", defaultValue = "0") int page,
            Model model,
            org.springframework.security.core.Authentication authentication) {
        
        if (material != null && material.trim().isEmpty()) material = null;
        if (keyword != null && keyword.trim().isEmpty()) keyword = null;

        org.springframework.data.domain.Sort sortObj = org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "id");
        if ("priceDesc".equals(sort)) {
            sortObj = org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "price");
        } else if ("priceAsc".equals(sort)) {
            sortObj = org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC, "price");
        } else if ("oldest".equals(sort)) {
            sortObj = org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC, "id");
        }
        
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, 18, sortObj);
        org.springframework.data.domain.Page<com.example.demo.model.Product> productPage =
                productRepository.findFilteredProducts(brandId, minPrice, maxPrice, material, keyword, pageable);
        
        model.addAttribute("products", productPage.getContent());
        model.addAttribute("productPage", productPage);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", productPage.getTotalPages());
        model.addAttribute("brands", brandRepository.findAll());
        
        java.util.Set<Long> wishlistedProductIds = new java.util.HashSet<>();
        if (authentication != null && authentication.isAuthenticated()) {
            String email = authentication.getName();
            com.example.demo.model.Customer customer = customerRepository.findByEmail(email).orElse(null);
            if (customer != null) {
                wishlistedProductIds = wishlistItemRepository.findByCustomer(customer).stream()
                        .map(item -> item.getProduct().getId())
                        .collect(java.util.stream.Collectors.toSet());
            }
        }
        model.addAttribute("wishlistedProductIds", wishlistedProductIds);
        
        // Pass current filters back to view
        model.addAttribute("selectedBrandId", brandId);
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("selectedMaterial", material);
        model.addAttribute("selectedSort", sort);
        model.addAttribute("selectedKeyword", keyword);
        
        return "user/BoSuaTap";
    }

    // AJAX: Live search + combined filter for Bộ Sưu Tập (returns JSON)
    @GetMapping("/bosuatap/search")
    @ResponseBody
    public ResponseEntity<?> searchBoSuaTap(
            @RequestParam(name = "brandId", required = false) Long brandId,
            @RequestParam(name = "minPrice", required = false) Double minPrice,
            @RequestParam(name = "maxPrice", required = false) Double maxPrice,
            @RequestParam(name = "material", required = false) String material,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "sort", required = false, defaultValue = "newest") String sort,
            @RequestParam(name = "page", defaultValue = "0") int page,
            org.springframework.security.core.Authentication authentication) {

        if (material != null && material.trim().isEmpty()) material = null;
        if (keyword != null && keyword.trim().isEmpty()) keyword = null;

        org.springframework.data.domain.Sort sortObj = org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "id");
        if ("priceDesc".equals(sort)) {
            sortObj = org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "price");
        } else if ("priceAsc".equals(sort)) {
            sortObj = org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC, "price");
        } else if ("oldest".equals(sort)) {
            sortObj = org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC, "id");
        }

        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, 18, sortObj);
        org.springframework.data.domain.Page<com.example.demo.model.Product> productPage =
                productRepository.findFilteredProducts(brandId, minPrice, maxPrice, material, keyword, pageable);

        java.util.Set<Long> wishlistedProductIds = new java.util.HashSet<>();
        if (authentication != null && authentication.isAuthenticated()) {
            String email = authentication.getName();
            com.example.demo.model.Customer customer = customerRepository.findByEmail(email).orElse(null);
            if (customer != null) {
                wishlistedProductIds = wishlistItemRepository.findByCustomer(customer).stream()
                        .map(item -> item.getProduct().getId())
                        .collect(java.util.stream.Collectors.toSet());
            }
        }

        List<Map<String, Object>> result = new java.util.ArrayList<>();
        for (com.example.demo.model.Product p : productPage.getContent()) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", p.getId());
            item.put("name", p.getName());
            item.put("price", p.getPrice());
            item.put("status", p.getStatus());
            item.put("stockQuantity", p.getStockQuantity());
            item.put("brandName", p.getBrand() != null ? p.getBrand().getBrandName() : "");
            item.put("categoryName", p.getCategory() != null ? p.getCategory().getName() : "");
            String imageUrl = "";
            if (p.getImages() != null && !p.getImages().isEmpty()) {
                imageUrl = p.getImages().get(0).getImageUrl() != null ? p.getImages().get(0).getImageUrl() : "";
            }
            item.put("imageUrl", imageUrl);
            item.put("isWishlisted", wishlistedProductIds.contains(p.getId()));
            item.put("hasActivePromotion", p.hasActivePromotion());
            item.put("discountedPrice", p.getDiscountedPrice());
            result.add(item);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("products", result);
        response.put("totalElements", productPage.getTotalElements());
        response.put("totalPages", productPage.getTotalPages());
        response.put("currentPage", page);
        return ResponseEntity.ok(response);
    }

    // API: Lấy thông tin chi tiết sản phẩm cho Xem nhanh (Quick View Modal)
    @GetMapping("/api/products/{id}")
    @ResponseBody
    public ResponseEntity<?> getPublicProductDetail(@PathVariable Long id) {
        com.example.demo.model.Product product = productRepository.findById(id).orElse(null);
        if (product == null) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> result = new HashMap<>();
        result.put("id", product.getId());
        result.put("name", product.getName());
        result.put("price", product.getPrice());
        result.put("stockQuantity", product.getStockQuantity());
        result.put("material", product.getMaterial());
        result.put("description", product.getDescription());
        result.put("brandName", product.getBrand() != null ? product.getBrand().getBrandName() : "");
        result.put("categoryName", product.getCategory() != null ? product.getCategory().getName() : "");
        result.put("status", product.getStatus());

        List<String> imageUrls = new java.util.ArrayList<>();
        if (product.getImages() != null) {
            for (com.example.demo.model.ProductImage img : product.getImages()) {
                imageUrls.add(img.getImageUrl());
            }
        }
        result.put("imageUrls", imageUrls);

        boolean hasActivePromotion = product.hasActivePromotion();
        result.put("hasActivePromotion", hasActivePromotion);
        result.put("discountedPrice", product.getDiscountedPrice());

        int discountPercent = 0;
        if (hasActivePromotion && product.getActivePromotion() != null) {
            discountPercent = product.getActivePromotion().getDiscountPercent();
        }
        result.put("discountPercent", discountPercent);

        double averageRating = 0.0;
        if (product.getReviews() != null && !product.getReviews().isEmpty()) {
            double total = 0;
            for (com.example.demo.model.Review r : product.getReviews()) {
                total += r.getRating();
            }
            averageRating = total / product.getReviews().size();
        }
        result.put("averageRating", averageRating);
        result.put("totalReviews", product.getReviews() != null ? product.getReviews().size() : 0);

        return ResponseEntity.ok(result);
    }

    // API: Tìm ID sản phẩm theo tên (hỗ trợ click thẻ tư vấn sản phẩm cũ)
    @GetMapping("/api/products/by-name")
    @ResponseBody
    public ResponseEntity<?> getPublicProductDetailByName(@RequestParam("name") String name) {
        if (name == null || name.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Name is required");
        }
        com.example.demo.model.Product product = productRepository.findByDeletedFalse()
            .stream()
            .filter(p -> p.getName() != null && p.getName().trim().equalsIgnoreCase(name.trim()))
            .findFirst()
            .orElse(null);
            
        if (product == null) {
            return ResponseEntity.notFound().build();
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("id", product.getId());
        return ResponseEntity.ok(result);
    }

    // 5. Trang Bộ Máy (Movements)
    @GetMapping("/bomay")
    public String viewBoMayPage() {
        return "user/BoMay";
    }

    // 6. Trang Di Sản (Heritage)
    @GetMapping("/disan")
    public String viewDiSanPage() {
        return "user/DiSan";
    }


    @GetMapping("/dangnhap")
    public String viewDangNhapPage() {
        return "auth/DangNhap";
    }
    
    @PostMapping("/dangnhap-error")
    public String dangNhapError(jakarta.servlet.http.HttpServletRequest request, org.springframework.ui.Model model) {
        model.addAttribute("error", "Email hoặc mật khẩu không hợp lệ.");
        model.addAttribute("username", request.getParameter("username"));
        model.addAttribute("password", request.getParameter("password"));
        return "auth/DangNhap";
    }
    @GetMapping("/403")
    public String viewAccessDeniedPage() {
        return "auth/403";
    }
    @GetMapping("/dangky")
    public String viewDangKyPage(Model model) {
        if (!model.containsAttribute("customer")) {
            model.addAttribute("customer", new Customer());
        }
        return "auth/DangKy";
    }
    
    @PostMapping("/dangky")
    public String processDangKy(Customer customer, @RequestParam(name = "roleName", defaultValue = "ROLE_USER") String roleName, RedirectAttributes redirectAttributes) {
        // 1. Kiểm tra mật khẩu tối thiểu 6 ký tự
        if (customer.getPassword() == null || customer.getPassword().length() < 6) {
            customer.setPassword(""); // Xóa mật khẩu vì lý do bảo mật
            redirectAttributes.addFlashAttribute("error", "Mật khẩu bắt buộc phải từ 6 ký tự trở lên!");
            redirectAttributes.addFlashAttribute("customer", customer);
            return "redirect:/dangky";
        }

        // 2. Kiểm tra định dạng số điện thoại (chỉ chứa số, độ dài từ 9 đến 11 ký tự)
        String phone = customer.getPhone();
        if (phone == null || !phone.matches("^[0-9]{9,11}$")) {
            customer.setPassword(""); // Xóa mật khẩu vì lý do bảo mật
            redirectAttributes.addFlashAttribute("error", "Số điện thoại không hợp lệ! Số điện thoại chỉ được chứa các chữ số và có độ dài từ 9 đến 11 ký tự.");
            redirectAttributes.addFlashAttribute("customer", customer);
            return "redirect:/dangky";
        }

        // 3. Kiểm tra email đã tồn tại
        if (customerRepository.existsByEmail(customer.getEmail())) {
            customer.setPassword(""); // Xóa mật khẩu vì lý do bảo mật
            redirectAttributes.addFlashAttribute("error", "Email đã tồn tại!");
            redirectAttributes.addFlashAttribute("customer", customer);
            return "redirect:/dangky";
        }
        
        customer.setPassword(passwordEncoder.encode(customer.getPassword()));
        
        Role role = roleRepository.findByName(roleName).orElse(null);
        if (role == null) {
            role = new Role();
            role.setName(roleName);
            roleRepository.save(role);
        }
        customer.setRoles(Collections.singleton(role));
        
        customerRepository.save(customer);
        redirectAttributes.addFlashAttribute("success", "Đăng ký thành công. Vui lòng đăng nhập.");
        
        return "redirect:/dangnhap";
    }

    @GetMapping("/bangdieukhien")
    public String viewBangDieuKhienPage(@RequestParam(name = "month", required = false) String monthParam, Model model) {
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        java.time.LocalDateTime startRange;
        java.time.LocalDateTime endRange;
        String selectedMonthLabel;

        if (monthParam != null && !monthParam.isEmpty()) {
            // monthParam format: "YYYY-MM"
            String[] parts = monthParam.split("-");
            int year = Integer.parseInt(parts[0]);
            int month = Integer.parseInt(parts[1]);
            startRange = java.time.LocalDateTime.of(year, month, 1, 0, 0, 0);
            endRange = startRange.plusMonths(1).minusNanos(1);
            selectedMonthLabel = "Tháng " + month + "/" + year;
        } else {
            // Mặc định hiển thị dữ liệu tổng hợp hoặc tháng hiện tại tùy ý, ở đây tôi chọn tổng hợp
            startRange = null;
            endRange = null;
            selectedMonthLabel = "Tất cả thời gian";
        }

        Double totalRevenue;
        Long totalOrders;
        if (startRange != null) {
            totalRevenue = orderRepository.sumRevenueBetween(startRange, endRange);
            totalOrders = orderRepository.countOrdersBetween(startRange, endRange);
        } else {
            totalRevenue = orderRepository.sumTotalAmount();
            totalOrders = orderRepository.count();
        }

        Long pendingOrders = orderRepository.countPendingOrders();
        java.util.List<com.example.demo.model.Order> recentOrders = orderRepository.findRecentOrders(org.springframework.data.domain.PageRequest.of(0, 5));

        // Tính % tăng trưởng
        Double currentPeriodRevenue;
        Double previousPeriodRevenue;
        
        if (startRange != null) {
            // Nếu chọn 1 tháng cụ thể: So sánh tháng đó với tháng ngay trước nó
            java.time.LocalDateTime startOfPreviousMonth = startRange.minusMonths(1);
            java.time.LocalDateTime endOfPreviousMonth = startRange.minusNanos(1);
            currentPeriodRevenue = orderRepository.sumRevenueBetween(startRange, endRange);
            previousPeriodRevenue = orderRepository.sumRevenueBetween(startOfPreviousMonth, endOfPreviousMonth);
        } else {
            // Mặc định (Tất cả thời gian): So sánh tháng hiện tại với tháng trước
            java.time.LocalDateTime startOfCurrentMonth = now.withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0).withNano(0);
            java.time.LocalDateTime startOfLastMonth = startOfCurrentMonth.minusMonths(1);
            java.time.LocalDateTime endOfLastMonth = startOfCurrentMonth.minusNanos(1);
            currentPeriodRevenue = orderRepository.sumRevenueBetween(startOfCurrentMonth, now);
            previousPeriodRevenue = orderRepository.sumRevenueBetween(startOfLastMonth, endOfLastMonth);
        }

        double growthRate = 0;
        if (previousPeriodRevenue != null && previousPeriodRevenue > 0) {
            growthRate = (((currentPeriodRevenue != null ? currentPeriodRevenue : 0) - previousPeriodRevenue) / previousPeriodRevenue) * 100;
        } else if (currentPeriodRevenue != null && currentPeriodRevenue > 0) {
            growthRate = 100; // Tăng trưởng từ 0 lên có doanh thu
        }

        model.addAttribute("totalRevenue", totalRevenue != null ? totalRevenue : 0.0);
        model.addAttribute("totalOrders", totalOrders);
        model.addAttribute("pendingOrders", pendingOrders);
        model.addAttribute("totalCustomers", customerRepository.count());
        model.addAttribute("recentOrders", recentOrders);
        model.addAttribute("growthRate", Math.round(growthRate * 10.0) / 10.0);
        model.addAttribute("selectedMonthLabel", selectedMonthLabel);
        model.addAttribute("currentMonthParam", monthParam);

        // Dữ liệu cho biểu đồ (linh hoạt theo lựa chọn của người dùng)
        java.util.List<Object[]> dailyRevenue;
        java.util.List<Object[]> monthlyRevenue;

        if (monthParam != null && !monthParam.isEmpty()) {
            // Nếu người dùng đã chọn 1 tháng cụ thể:
            // - Biểu đồ DAY: Hiển thị các ngày trong tháng đó
            dailyRevenue = orderRepository.sumRevenueByDay(startRange, endRange);
            
            // - Biểu đồ MONTH: Hiển thị các tháng trong NĂM của tháng đó
            int selectedYear = startRange.getYear();
            java.time.LocalDateTime startOfYear = java.time.LocalDateTime.of(selectedYear, 1, 1, 0, 0, 0);
            java.time.LocalDateTime endOfYear = startOfYear.plusYears(1).minusNanos(1);
            monthlyRevenue = orderRepository.sumRevenueByMonth(startOfYear, endOfYear);
        } else {
            // Nếu không chọn (Mặc định):
            // - Biểu đồ DAY: 30 ngày gần nhất
            java.time.LocalDateTime thirtyDaysAgo = now.minusDays(30).withHour(0).withMinute(0).withSecond(0).withNano(0);
            dailyRevenue = orderRepository.sumRevenueByDay(thirtyDaysAgo, now);
            
            // - Biểu đồ MONTH: Năm nay
            java.time.LocalDateTime startOfThisYear = now.withDayOfYear(1).withHour(0).withMinute(0).withSecond(0).withNano(0);
            monthlyRevenue = orderRepository.sumRevenueByMonth(startOfThisYear, now);
        }

        model.addAttribute("dailyRevenueLabels", dailyRevenue.stream().map(o -> o[0].toString()).toList());
        model.addAttribute("dailyRevenueValues", dailyRevenue.stream().map(o -> o[1]).toList());
        model.addAttribute("monthlyRevenueLabels", monthlyRevenue.stream().map(o -> "Tháng " + o[0].toString()).toList());
        model.addAttribute("monthlyRevenueValues", monthlyRevenue.stream().map(o -> o[2]).toList());

        return "admin/BangDieuKhien";
    }

    @GetMapping("/admin/export-report")
    public void exportReport(@RequestParam(name = "month", required = false) String monthParam, jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        java.time.LocalDateTime startRange;
        java.time.LocalDateTime endRange;
        String fileName;

        if (monthParam != null && !monthParam.isEmpty()) {
            String[] parts = monthParam.split("-");
            int year = Integer.parseInt(parts[0]);
            int month = Integer.parseInt(parts[1]);
            startRange = java.time.LocalDateTime.of(year, month, 1, 0, 0, 0);
            endRange = startRange.plusMonths(1).minusNanos(1);
            fileName = "BaoCao_Thang_" + month + "_" + year + ".xlsx";
        } else {
            startRange = java.time.LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0).withNano(0);
            endRange = java.time.LocalDateTime.now();
            fileName = "BaoCao_TongHop.xlsx";
        }

        java.util.List<com.example.demo.model.Order> orders = orderRepository.findAllByOrderDateBetweenOrderByOrderDateDesc(startRange, endRange);

        try (org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook()) {
            org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("Báo cáo đơn hàng");

            // Header style
            org.apache.poi.ss.usermodel.CellStyle headerStyle = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            // Create Header Row
            org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(0);
            String[] headers = {"Mã Đơn Hàng", "Ngày Đặt", "Khách Hàng", "Số Điện Thoại", "Địa Chỉ", "Tổng Tiền", "Trạng Thái"};
            for (int i = 0; i < headers.length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // Fill Data
            int rowIdx = 1;
            java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            for (com.example.demo.model.Order order : orders) {
                org.apache.poi.ss.usermodel.Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue("#ORD-" + order.getOrderId());
                row.createCell(1).setCellValue(order.getOrderDate().format(formatter));
                row.createCell(2).setCellValue(order.getCustomer() != null ? order.getCustomer().getName() : "N/A");
                row.createCell(3).setCellValue(order.getCustomer() != null ? order.getCustomer().getPhone() : "N/A");
                row.createCell(4).setCellValue(order.getShippingAddress() != null ? order.getShippingAddress().getAddress() : "N/A");
                row.createCell(5).setCellValue(order.getTotalAmount());
                row.createCell(6).setCellValue(order.getStatus());
            }

            // Auto-size columns
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            // Set response headers
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=" + fileName);

            workbook.write(response.getOutputStream());
        }
    }
    @GetMapping("/quanlykho")
    public String viewQuanLyKhoPage(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "brandId", required = false) Long brandId,
            Model model) {
        int pageSize = 5;
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, pageSize);
        
        org.springframework.data.domain.Page<com.example.demo.model.Product> productPage = 
            productRepository.findFilteredInventory(keyword, status, brandId, pageable);
        
        model.addAttribute("products", productPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", productPage.getTotalPages());
        model.addAttribute("totalItems", productPage.getTotalElements());
        model.addAttribute("currentStatus", status != null ? status : "");
        model.addAttribute("currentKeyword", keyword != null ? keyword : "");
        model.addAttribute("currentBrandId", brandId);
        
        // Dữ liệu cho modal thêm sản phẩm
        model.addAttribute("brands", brandRepository.findAll());
        model.addAttribute("categories", categoryRepository.findAll());
        model.addAttribute("promotions", promotionRepository.findAll());
        
        return "admin/QuanLyKho";
    }

    @PostMapping("/admin/products/update-inventory-status")
    public String updateProductStatus(@RequestParam Long productId, @RequestParam String status, 
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(required = false) String currentFilterStatus,
                                    @RequestParam(required = false) String currentKeyword,
                                    @RequestParam(required = false) Long currentBrandId) {
        com.example.demo.model.Product product = productRepository.findById(productId).orElse(null);
        if (product != null) {
            product.setStatus(status);
            productRepository.save(product);
        }
        StringBuilder redirectUrl = new StringBuilder("redirect:/quanlykho?page=" + page);
        if (currentFilterStatus != null && !currentFilterStatus.isEmpty()) {
            redirectUrl.append("&status=").append(java.net.URLEncoder.encode(currentFilterStatus, java.nio.charset.StandardCharsets.UTF_8));
        }
        if (currentKeyword != null && !currentKeyword.isEmpty()) {
            redirectUrl.append("&keyword=").append(java.net.URLEncoder.encode(currentKeyword, java.nio.charset.StandardCharsets.UTF_8));
        }
        if (currentBrandId != null) {
            redirectUrl.append("&brandId=").append(currentBrandId);
        }
        return redirectUrl.toString();
    }

    @PostMapping("/admin/inventory/restock-kho")
    public String restockInventory(@RequestParam Long productId, @RequestParam int quantity, 
                                 @RequestParam(defaultValue = "0") int page,
                                 @RequestParam(required = false) String currentFilterStatus,
                                 @RequestParam(required = false) String currentKeyword,
                                 @RequestParam(required = false) Long currentBrandId) {
        com.example.demo.model.Product product = productRepository.findById(productId).orElse(null);
        if (product != null) {
            product.setStockQuantity(product.getStockQuantity() + quantity);
            if (("Hết hàng".equals(product.getStatus()) || product.getStatus() == null) && product.getStockQuantity() > 0) {
                product.setStatus("Đang bán");
            }
            productRepository.save(product);
        }
        StringBuilder redirectUrl = new StringBuilder("redirect:/quanlykho?page=" + page);
        if (currentFilterStatus != null && !currentFilterStatus.isEmpty()) {
            redirectUrl.append("&status=").append(java.net.URLEncoder.encode(currentFilterStatus, java.nio.charset.StandardCharsets.UTF_8));
        }
        if (currentKeyword != null && !currentKeyword.isEmpty()) {
            redirectUrl.append("&keyword=").append(java.net.URLEncoder.encode(currentKeyword, java.nio.charset.StandardCharsets.UTF_8));
        }
        if (currentBrandId != null) {
            redirectUrl.append("&brandId=").append(currentBrandId);
        }
        return redirectUrl.toString();
    }

    @Autowired
    private com.example.demo.repository.WishlistItemRepository wishlistItemRepository;

    @GetMapping("/yeuthich")
    public String viewYeuThichPage(Model model, org.springframework.security.core.Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/dangnhap";
        }
        String email = authentication.getName();
        com.example.demo.model.Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer != null) {
            java.util.List<com.example.demo.model.WishlistItem> wishlistItems = wishlistItemRepository.findByCustomer(customer);
            model.addAttribute("wishlistItems", wishlistItems);
        }
        return "user/DanhSachYeuThich";
    }

    @PostMapping("/api/yeuthich/toggle")
    @ResponseBody
    public org.springframework.http.ResponseEntity<?> toggleWishlist(
            @RequestParam("productId") Long productId,
            org.springframework.security.core.Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return org.springframework.http.ResponseEntity.status(401).build();
        }
        String email = authentication.getName();
        com.example.demo.model.Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer == null) {
            return org.springframework.http.ResponseEntity.status(401).build();
        }
        com.example.demo.model.Product product = productRepository.findById(productId).orElse(null);
        if (product == null) {
            return org.springframework.http.ResponseEntity.badRequest().build();
        }
        java.util.Optional<com.example.demo.model.WishlistItem> existing = wishlistItemRepository.findByCustomerAndProduct(customer, product);
        boolean isAdded = false;
        if (existing.isPresent()) {
            wishlistItemRepository.delete(existing.get());
        } else {
            com.example.demo.model.WishlistItem item = new com.example.demo.model.WishlistItem();
            item.setCustomer(customer);
            item.setProduct(product);
            wishlistItemRepository.save(item);
            isAdded = true;
        }
        java.util.Map<String, Object> response = new java.util.HashMap<>();
        response.put("success", true);
        response.put("isAdded", isAdded);
        return org.springframework.http.ResponseEntity.ok(response);
    }

    @PostMapping("/yeuthich/xoa")
    public String removeWishlist(
            @RequestParam("itemId") Long itemId,
            org.springframework.security.core.Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/dangnhap";
        }
        String email = authentication.getName();
        com.example.demo.model.Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer != null) {
            java.util.Optional<com.example.demo.model.WishlistItem> itemOpt = wishlistItemRepository.findById(itemId);
            if (itemOpt.isPresent() && itemOpt.get().getCustomer().getCustomerId().equals(customer.getCustomerId())) {
                wishlistItemRepository.delete(itemOpt.get());
            }
        }
        return "redirect:/yeuthich";
    }

    @Autowired
    private com.example.demo.repository.OrderRepository orderRepository;

    @Autowired
    private com.example.demo.repository.ShippingAddressRepository shippingAddressRepository;

    @GetMapping("/thongtincanhan")
    public String viewThongTinCaNhanPage(Model model, org.springframework.security.core.Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/dangnhap";
        }
        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        model.addAttribute("customer", customer);

        if (customer != null) {
            java.util.List<com.example.demo.model.Order> orders = orderRepository.findAll().stream()
                    .filter(o -> o.getCustomer().getCustomerId().equals(customer.getCustomerId()))
                    .sorted((o1, o2) -> o2.getOrderDate().compareTo(o1.getOrderDate()))
                    .toList();
            model.addAttribute("orders", orders);
        }

        return "user/Profile";
    }

    @PostMapping("/thongtincanhan/update")
    public String updateThongTinCaNhan(
            @RequestParam("name") String name,
            @RequestParam("phone") String phone,
            @RequestParam("address") String address,
            org.springframework.security.core.Authentication authentication,
            RedirectAttributes redirectAttributes) {
        
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/dangnhap";
        }
        
        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer == null) {
            redirectAttributes.addFlashAttribute("error", "Không tìm thấy thông tin tài khoản.");
            return "redirect:/thongtincanhan";
        }
        
        // Validate Name
        if (name == null || name.trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Họ và tên không được bỏ trống.");
            return "redirect:/thongtincanhan";
        }
        
        // Validate Phone
        if (phone != null && !phone.trim().isEmpty()) {
            if (!phone.trim().matches("^[0-9]{9,11}$")) {
                redirectAttributes.addFlashAttribute("error", "Số điện thoại không hợp lệ! Chỉ được chứa các chữ số và dài từ 9 đến 11 ký tự.");
                return "redirect:/thongtincanhan";
            }
        }
        
        // Save updates
        customer.setName(name.trim());
        customer.setPhone(phone != null ? phone.trim() : null);
        customer.setAddress(address != null ? address.trim() : null);
        customerRepository.save(customer);
        
        redirectAttributes.addFlashAttribute("success", "Cập nhật thông tin cá nhân thành công!");
        return "redirect:/thongtincanhan";
    }

    @GetMapping("/quanlydonhang")
    public String viewQuanLyDonHangPage(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "filterMonth", required = false) Integer filterMonth,
            @RequestParam(name = "filterYear", required = false) Integer filterYear,
            @RequestParam(name = "insightMonth", required = false) Integer insightMonth,
            @RequestParam(name = "insightYear", required = false) Integer insightYear,
            @RequestParam(name = "orderId", required = false) Long orderId,
            Model model) {
        
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        int targetMonth = insightMonth != null ? insightMonth : now.getMonthValue();
        int targetYear = insightYear != null ? insightYear : now.getYear();

        int pageSize = 6;
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, pageSize, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "orderDate"));
        
        org.springframework.data.domain.Page<com.example.demo.model.Order> orderPage;
        if (orderId != null) {
            com.example.demo.model.Order singleOrder = orderRepository.findById(orderId).orElse(null);
            if (singleOrder != null) {
                orderPage = new org.springframework.data.domain.PageImpl<>(java.util.List.of(singleOrder), pageable, 1);
            } else {
                orderPage = org.springframework.data.domain.Page.empty(pageable);
            }
        } else if ((status != null && !status.isEmpty() && !status.equals("All")) || filterMonth != null || filterYear != null) {
            orderPage = orderRepository.findByStatusFilter(status, filterMonth, filterYear, pageable);
        } else {
            orderPage = orderRepository.findAll(pageable);
        }
        
        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("currentStatus", status != null ? status : "All");
        model.addAttribute("totalPages", orderPage.getTotalPages());
        model.addAttribute("totalItems", orderPage.getTotalElements());
        model.addAttribute("highlightOrderId", orderId);
        
        // Sức khỏe kho: Sản phẩm sắp hết hàng (stock < 10)
        java.util.List<com.example.demo.model.Product> lowStockProducts = productRepository.findByStockQuantityLessThanOrderByStockQuantityAsc(10);
        model.addAttribute("lowStockProducts", lowStockProducts);
        
        // Dữ liệu cho modal tạo đơn hàng
        model.addAttribute("allCustomers", customerRepository.findAll());
        model.addAttribute("allProducts", productRepository.findByDeletedFalse());

        // Khách hàng tiêu biểu theo tháng
        java.util.List<Object[]> topCustomersData = orderRepository.findTopCustomersByMonth(targetMonth, targetYear, org.springframework.data.domain.PageRequest.of(0, 10));
        model.addAttribute("topCustomers", topCustomersData);
        model.addAttribute("insightMonth", targetMonth);
        model.addAttribute("insightYear", targetYear);
        
        return "admin/QuanLyDonHang";
    }

    @GetMapping("/admin/orders/export-csv")
    public void exportCSV(
            @RequestParam(required = false) String status,
            @RequestParam(name = "filterMonth", required = false) Integer filterMonth,
            @RequestParam(name = "filterYear", required = false) Integer filterYear,
            jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        response.setContentType("text/csv; charset=UTF-16LE");
        response.setHeader("Content-Disposition", "attachment; filename=bao_cao_don_hang_" + java.time.LocalDate.now() + ".csv");
        
        // Use UTF-16LE BOM (0xFF, 0xFE) which Excel handles perfectly for Vietnamese characters
        response.getOutputStream().write(new byte[]{(byte)0xFF, (byte)0xFE});

        java.io.PrintWriter writer = new java.io.PrintWriter(new java.io.OutputStreamWriter(response.getOutputStream(), java.nio.charset.StandardCharsets.UTF_16LE));
        
        java.util.List<com.example.demo.model.Order> orders = orderRepository.findByStatusExport(status, filterMonth, filterYear);
        double totalRevenue = orders.stream().mapToDouble(com.example.demo.model.Order::getTotalAmount).sum();
        
        // Header Section
        writer.println("BÁO CÁO DANH SÁCH ĐƠN HÀNG");
        writer.println("Cửa hàng: Luxury Watch Store");
        writer.println("Ngày xuất: " + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        writer.println("Trạng thái lọc: " + (status == null || status.isEmpty() || status.equals("All") ? "Tất cả" : status));
        writer.println("Số lượng đơn: " + orders.size());
        writer.println("Tổng doanh thu báo cáo: " + String.format("%.0f", totalRevenue) + " VNĐ");
        writer.println();
        
        // Data Table Headers (Using Tab for perfect column separation in Excel)
        writer.println("STT\tMã Đơn\tNgày Đặt\tKhách Hàng\tEmail\tSố Điện Thoại\tĐịa Chỉ Giao Hàng\tTổng Tiền (VNĐ)\tTrạng Thái");
        
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        int stt = 1;
        for (com.example.demo.model.Order order : orders) {
            String address = order.getShippingAddress() != null ? order.getShippingAddress().getAddress() : "N/A";
            String phone = order.getShippingAddress() != null ? order.getShippingAddress().getPhoneNumber() : "N/A";
            
            // Clean up data
            String safeAddress = address.replace("\t", " ").replace("\n", " ").replace("\r", " ");
            String safeCustomerName = (order.getCustomer() != null ? order.getCustomer().getName() : "N/A").replace("\t", " ");

            writer.println(String.format("%d\t%d\t%s\t%s\t%s\t%s\t%s\t%.0f\t%s", 
                stt++,
                order.getOrderId(),
                order.getOrderDate().format(formatter),
                safeCustomerName,
                order.getCustomer() != null ? order.getCustomer().getEmail() : "N/A",
                phone,
        safeAddress,
                order.getTotalAmount(),
                order.getStatus()));
        }
        writer.flush();
        writer.close();
    }

    @PostMapping("/admin/orders/create")
    public String createAdminOrder(
            @RequestParam Long customerId,
            @RequestParam java.util.List<Long> productIds,
            @RequestParam java.util.List<Integer> quantities,
            @RequestParam String address,
            @RequestParam String phoneNumber,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        
        com.example.demo.model.Customer customer = customerRepository.findById(customerId).orElse(null);
        if (customer == null) {
            redirectAttributes.addFlashAttribute("error", "Không tìm thấy khách hàng.");
            return "redirect:/quanlydonhang";
        }

        com.example.demo.model.Order order = new com.example.demo.model.Order();
        order.setCustomer(customer);
        order.setOrderDate(java.time.LocalDateTime.now());
        order.setStatus("Chờ xác nhận");

        // Tạo ShippingAddress tạm thời cho đơn hàng này
        com.example.demo.model.ShippingAddress shippingAddress = new com.example.demo.model.ShippingAddress();
        shippingAddress.setCustomer(customer);
        shippingAddress.setAddress(address);
        shippingAddress.setPhoneNumber(phoneNumber);
        shippingAddressRepository.save(shippingAddress);
        order.setShippingAddress(shippingAddress);

        java.util.List<com.example.demo.model.OrderDetail> details = new java.util.ArrayList<>();
        double total = 0;

        for (int i = 0; i < productIds.size(); i++) {
            com.example.demo.model.Product product = productRepository.findById(productIds.get(i)).orElse(null);
            int qty = quantities.get(i);
            if (product != null && qty > 0) {
                if (product.getStockQuantity() < qty) {
                    redirectAttributes.addFlashAttribute("error", "Sản phẩm " + product.getName() + " không đủ tồn kho.");
                    return "redirect:/quanlydonhang";
                }
                
                com.example.demo.model.OrderDetail detail = new com.example.demo.model.OrderDetail();
                detail.setOrder(order);
                detail.setProduct(product);
                detail.setQuantity(qty);
                detail.setPrice(product.getPrice());
                details.add(detail);
                
                total += product.getPrice() * qty;
                
                // Trừ kho
                product.setStockQuantity(product.getStockQuantity() - qty);
                productRepository.save(product);
            }
        }

        if (details.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Đơn hàng phải có ít nhất một sản phẩm.");
            return "redirect:/quanlydonhang";
        }

        order.setTotalAmount(total);
        order.setOrderDetails(details);
        orderRepository.save(order);

        redirectAttributes.addFlashAttribute("success", "Tạo đơn hàng mới thành công.");
        return "redirect:/quanlydonhang";
    }

    @GetMapping("/admin/top-customers-fragment")
    public String getTopCustomersFragment(
            @RequestParam(name = "insightMonth") int insightMonth,
            @RequestParam(name = "insightYear") int insightYear,
            Model model) {
        java.util.List<Object[]> topCustomersData = orderRepository.findTopCustomersByMonth(insightMonth, insightYear, org.springframework.data.domain.PageRequest.of(0, 10));
        model.addAttribute("topCustomers", topCustomersData);
        model.addAttribute("insightMonth", insightMonth);
        model.addAttribute("insightYear", insightYear);
        return "admin/QuanLyDonHang :: topCustomersFragment";
    }

    @PostMapping("/admin/orders/update-status")
    public String updateOrderStatus(@RequestParam Long orderId, @RequestParam String status, 
                                  @RequestParam(name = "page", defaultValue = "0") int page,
                                  @RequestParam(name = "currentFilterStatus", required = false) String currentFilterStatus,
                                  @RequestParam(name = "filterMonth", required = false) Integer filterMonth,
                                  @RequestParam(name = "filterYear", required = false) Integer filterYear,
                                  org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        com.example.demo.model.Order order = orderRepository.findById(orderId).orElse(null);
        if (order != null) {
            order.setStatus(status);
            orderRepository.save(order);
        }
        redirectAttributes.addAttribute("page", page);
        redirectAttributes.addAttribute("status", currentFilterStatus != null ? currentFilterStatus : "All");
        if (filterMonth != null) redirectAttributes.addAttribute("filterMonth", filterMonth);
        if (filterYear != null) redirectAttributes.addAttribute("filterYear", filterYear);
        return "redirect:/quanlydonhang";
    }
    @PostMapping("/admin/products/restock")
    public String restockProduct(@RequestParam Long productId, @RequestParam int quantity, 
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(name = "currentFilterStatus", required = false) String currentFilterStatus,
                                org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        com.example.demo.model.Product product = productRepository.findById(productId).orElse(null);
        if (product != null) {
            product.setStockQuantity(product.getStockQuantity() + quantity);
            productRepository.save(product);
        }
        redirectAttributes.addAttribute("page", page);
        redirectAttributes.addAttribute("status", currentFilterStatus != null ? currentFilterStatus : "All");
        return "redirect:/quanlydonhang";
    }

    @GetMapping("/admin/orders/export-invoice/{id}")
    public void exportInvoice(@PathVariable Long id, jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        com.example.demo.model.Order order = orderRepository.findById(id).orElse(null);
        if (order == null) return;

        String fileName = "HoaDon_ORD_" + id + ".xlsx";

        try (org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook()) {
            org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("Hóa đơn");

            // Header Style
            org.apache.poi.ss.usermodel.CellStyle titleStyle = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 16);
            titleStyle.setFont(titleFont);

            // Title
            org.apache.poi.ss.usermodel.Row titleRow = sheet.createRow(0);
            titleRow.createCell(0).setCellValue("HÓA ĐƠN BÁN HÀNG");
            titleRow.getCell(0).setCellStyle(titleStyle);

            // Order Info
            int rowIdx = 2;
            sheet.createRow(rowIdx++).createCell(0).setCellValue("Mã đơn hàng: #ORD-" + order.getOrderId());
            sheet.createRow(rowIdx++).createCell(0).setCellValue("Ngày đặt: " + order.getOrderDate().toString());
            sheet.createRow(rowIdx++).createCell(0).setCellValue("Khách hàng: " + order.getCustomer().getName());
            sheet.createRow(rowIdx++).createCell(0).setCellValue("Số điện thoại: " + order.getCustomer().getPhone());
            sheet.createRow(rowIdx++).createCell(0).setCellValue("Địa chỉ: " + (order.getShippingAddress() != null ? order.getShippingAddress().getAddress() : "N/A"));

            rowIdx++;
            // Table Header
            org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(rowIdx++);
            String[] headers = {"Sản Phẩm", "Số Lượng", "Đơn Giá", "Thành Tiền"};
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
            }

            // Order Details
            for (com.example.demo.model.OrderDetail detail : order.getOrderDetails()) {
                org.apache.poi.ss.usermodel.Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(detail.getProduct().getName());
                row.createCell(1).setCellValue(detail.getQuantity());
                row.createCell(2).setCellValue(detail.getPrice());
                row.createCell(3).setCellValue(detail.getQuantity() * detail.getPrice());
            }

            rowIdx++;
            org.apache.poi.ss.usermodel.Row totalRow = sheet.createRow(rowIdx);
            totalRow.createCell(2).setCellValue("TỔNG CỘNG:");
            totalRow.createCell(3).setCellValue(order.getTotalAmount());

            for (int i = 0; i < 4; i++) sheet.autoSizeColumn(i);

            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=" + fileName);
            workbook.write(response.getOutputStream());
        }
    }

    @GetMapping("/quanlydanhmuc")
    public String viewQuanLyDanhMucPage(@RequestParam(value = "keyword", required = false) String keyword, Model model) {
        java.util.List<com.example.demo.model.Category> categories;
        if (keyword != null && !keyword.trim().isEmpty()) {
            categories = categoryRepository.findByNameContainingIgnoreCase(keyword.trim());
            model.addAttribute("keyword", keyword.trim());
        } else {
            categories = categoryRepository.findAll();
        }
        model.addAttribute("categories", categories);
        return "admin/QuanLyDanhMuc";
    }

    @PostMapping("/admin/categories/create")
    public String createCategory(@RequestParam String name, @RequestParam(required = false) String description, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        com.example.demo.model.Category category = new com.example.demo.model.Category();
        category.setName(name);
        category.setDescription(description);
        categoryRepository.save(category);
        redirectAttributes.addFlashAttribute("success", "Thêm danh mục thành công.");
        return "redirect:/quanlydanhmuc";
    }

    @PostMapping("/admin/categories/update")
    public String updateCategory(@RequestParam Long id, @RequestParam String name, @RequestParam(required = false) String description, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        com.example.demo.model.Category category = categoryRepository.findById(id).orElse(null);
        if (category != null) {
            category.setName(name);
            category.setDescription(description);
            categoryRepository.save(category);
            redirectAttributes.addFlashAttribute("success", "Cập nhật danh mục thành công.");
        }
        return "redirect:/quanlydanhmuc";
    }

    @PostMapping("/admin/categories/delete")
    public String deleteCategory(@RequestParam Long id, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        com.example.demo.model.Category category = categoryRepository.findById(id).orElse(null);
        if (category != null) {
            if (category.getProducts() != null && !category.getProducts().isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Không thể xóa danh mục đang chứa sản phẩm.");
            } else {
                categoryRepository.delete(category);
                redirectAttributes.addFlashAttribute("success", "Xóa danh mục thành công.");
            }
        }
        return "redirect:/quanlydanhmuc";
    }

    @PostMapping("/admin/products/create")
    public String createProduct(
            @RequestParam String name,
            @RequestParam double price,
            @RequestParam int stockQuantity,
            @RequestParam String material,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String specifications,
            @RequestParam(required = false) String imageUrls,
            @RequestParam(required = false) org.springframework.web.multipart.MultipartFile[] imageFiles,
            @RequestParam Long brandId,
            @RequestParam Long categoryId,
            @RequestParam(required = false) java.util.List<Long> promotionIds,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        
        com.example.demo.model.Product product = new com.example.demo.model.Product();
        product.setName(name);
        product.setPrice(price);
        product.setStockQuantity(stockQuantity);
        product.setMaterial(material);
        product.setDescription(description);
        product.setStatus("Đang bán");
        
        com.example.demo.model.Brand brand = brandRepository.findById(brandId).orElse(null);
        product.setBrand(brand);
        
        com.example.demo.model.Category category = categoryRepository.findById(categoryId).orElse(null);
        product.setCategory(category);
        
        if (promotionIds != null && !promotionIds.isEmpty()) {
            java.util.List<com.example.demo.model.Promotion> promotions = promotionRepository.findAllById(promotionIds);
            product.setPromotions(promotions);
        }
        
        // Parse specifications
        java.util.List<com.example.demo.model.ProductSpecification> specList = new java.util.ArrayList<>();
        if (specifications != null && !specifications.trim().isEmpty()) {
            String[] lines = specifications.split("\\r?\\n");
            for (String line : lines) {
                if (line != null && line.contains(":")) {
                    int colonIdx = line.indexOf(":");
                    String specKey = line.substring(0, colonIdx).trim();
                    String specValue = line.substring(colonIdx + 1).trim();
                    if (!specKey.isEmpty() && !specValue.isEmpty()) {
                        com.example.demo.model.ProductSpecification spec = new com.example.demo.model.ProductSpecification();
                        spec.setSpecKey(specKey);
                        spec.setSpecValue(specValue);
                        spec.setProduct(product);
                        specList.add(spec);
                    }
                }
            }
        }
        product.setSpecifications(specList);
        
        product = productRepository.save(product);
        
        int sortOrder = 0;
        
        // 1. Xử lý ảnh dán link (imageUrls)
        if (imageUrls != null && !imageUrls.trim().isEmpty()) {
            String[] urls = imageUrls.split("\\r?\\n");
            for (String url : urls) {
                if (url != null && !url.trim().isEmpty()) {
                    com.example.demo.model.ProductImage img = new com.example.demo.model.ProductImage();
                    img.setImageUrl(url.trim());
                    img.setProduct(product);
                    img.setSortOrder(sortOrder);
                    img.setImageType(sortOrder == 0 ? "default" : "detail");
                    img = productImageRepository.save(img); // Lưu để lấy ID
                    
                    try {
                        String localUrl = url.trim();
                        if (localUrl.startsWith("http")) {
                            localUrl = fileStorageService.downloadImageIfNotExists(
                                localUrl, String.valueOf(product.getId()), product.getName(), img.getImageId()
                            );
                        } else if (localUrl.startsWith("/uploads/") && !localUrl.contains("/" + product.getId() + "/")) {
                            java.nio.file.Path oldPath = java.nio.file.Paths.get("." + localUrl);
                            if (java.nio.file.Files.exists(oldPath)) {
                                localUrl = fileStorageService.moveLocalImageToProductFolder(
                                    oldPath, String.valueOf(product.getId()), product.getName(), img.getImageId()
                                );
                            }
                        }
                        if (!img.getImageUrl().equals(localUrl)) {
                            img.setImageUrl(localUrl);
                            productImageRepository.save(img);
                        }
                    } catch (Exception e) {
                        System.err.println("Lỗi xử lý ảnh link: " + e.getMessage());
                    }
                    sortOrder++;
                }
            }
        }
        
        // 2. Xử lý ảnh upload từ máy (imageFiles)
        if (imageFiles != null && imageFiles.length > 0) {
            for (org.springframework.web.multipart.MultipartFile file : imageFiles) {
                if (file != null && !file.isEmpty()) {
                    com.example.demo.model.ProductImage img = new com.example.demo.model.ProductImage();
                    img.setProduct(product);
                    img.setSortOrder(sortOrder);
                    img.setImageType(sortOrder == 0 ? "default" : "detail");
                    // Tạm đặt URL rỗng để lấy ID
                    img.setImageUrl("");
                    img = productImageRepository.save(img);
                    
                    try {
                        String localUrl = fileStorageService.storeMultipartFileToProductFolder(
                            file, String.valueOf(product.getId()), product.getName(), img.getImageId()
                        );
                        img.setImageUrl(localUrl);
                        productImageRepository.save(img);
                    } catch (Exception e) {
                        System.err.println("Lỗi xử lý upload ảnh: " + e.getMessage());
                        productImageRepository.delete(img);
                    }
                    sortOrder++;
                }
            }
        }
        
        redirectAttributes.addFlashAttribute("success", "Thêm sản phẩm mới thành công.");
        return "redirect:/quanlykho";
    }

    @GetMapping("/admin/products/detail/{id}")
    @ResponseBody
    public org.springframework.http.ResponseEntity<?> getProductDetail(@PathVariable Long id) {
        com.example.demo.model.Product product = productRepository.findById(id).orElse(null);
        if (product == null) {
            return org.springframework.http.ResponseEntity.notFound().build();
        }
        
        java.util.Map<String, Object> map = new java.util.HashMap<>();
        map.put("id", product.getId());
        map.put("name", product.getName());
        map.put("price", product.getPrice());
        map.put("stockQuantity", product.getStockQuantity());
        map.put("material", product.getMaterial());
        map.put("description", product.getDescription() != null ? product.getDescription() : "");
        map.put("brandId", product.getBrand() != null ? product.getBrand().getBrandId() : null);
        map.put("categoryId", product.getCategory() != null ? product.getCategory().getId() : null);
        
        StringBuilder specsBuilder = new StringBuilder();
        if (product.getSpecifications() != null) {
            for (com.example.demo.model.ProductSpecification spec : product.getSpecifications()) {
                specsBuilder.append(spec.getSpecKey()).append(": ").append(spec.getSpecValue()).append("\n");
            }
        }
        map.put("specifications", specsBuilder.toString().trim());
        
        java.util.List<String> imageUrls = new java.util.ArrayList<>();
        if (product.getImages() != null) {
            for (com.example.demo.model.ProductImage img : product.getImages()) {
                imageUrls.add(img.getImageUrl());
            }
        }
        map.put("imageUrls", imageUrls);
        
        java.util.List<Long> promotionIds = new java.util.ArrayList<>();
        if (product.getPromotions() != null) {
            for (com.example.demo.model.Promotion promo : product.getPromotions()) {
                promotionIds.add(promo.getPromotionId());
            }
        }
        map.put("promotionIds", promotionIds);
        
        return org.springframework.http.ResponseEntity.ok(map);
    }

    @PostMapping("/admin/products/update")
    public String updateProduct(
            @RequestParam Long id,
            @RequestParam String name,
            @RequestParam double price,
            @RequestParam int stockQuantity,
            @RequestParam String material,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String specifications,
            @RequestParam(required = false) String imageUrls,
            @RequestParam(required = false) org.springframework.web.multipart.MultipartFile[] imageFiles,
            @RequestParam Long brandId,
            @RequestParam Long categoryId,
            @RequestParam(required = false) java.util.List<Long> promotionIds,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) String currentFilterStatus,
            @RequestParam(required = false) String currentKeyword,
            @RequestParam(required = false) Long currentBrandId,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        
        com.example.demo.model.Product product = productRepository.findById(id).orElse(null);
        if (product != null) {
            product.setName(name);
            product.setPrice(price);
            product.setStockQuantity(stockQuantity);
            product.setMaterial(material);
            product.setDescription(description);
            
            // Nếu stockQuantity > 0 và trạng thái là Hết hàng thì tự động đổi về Đang bán
            if ("Hết hàng".equals(product.getStatus()) && stockQuantity > 0) {
                product.setStatus("Đang bán");
            } else if (stockQuantity == 0 && "Đang bán".equals(product.getStatus())) {
                product.setStatus("Hết hàng");
            }
            
            com.example.demo.model.Brand brand = brandRepository.findById(brandId).orElse(null);
            product.setBrand(brand);
            
            com.example.demo.model.Category category = categoryRepository.findById(categoryId).orElse(null);
            product.setCategory(category);
            
            if (promotionIds != null && !promotionIds.isEmpty()) {
                java.util.List<com.example.demo.model.Promotion> promotions = promotionRepository.findAllById(promotionIds);
                product.setPromotions(promotions);
            } else {
                product.setPromotions(new java.util.ArrayList<>());
            }
            
            // Update specifications
            if (product.getSpecifications() != null) {
                product.getSpecifications().clear();
            } else {
                product.setSpecifications(new java.util.ArrayList<>());
            }
            if (specifications != null && !specifications.trim().isEmpty()) {
                String[] lines = specifications.split("\\r?\\n");
                for (String line : lines) {
                    if (line != null && line.contains(":")) {
                        int colonIdx = line.indexOf(":");
                        String specKey = line.substring(0, colonIdx).trim();
                        String specValue = line.substring(colonIdx + 1).trim();
                        if (!specKey.isEmpty() && !specValue.isEmpty()) {
                            com.example.demo.model.ProductSpecification spec = new com.example.demo.model.ProductSpecification();
                            spec.setSpecKey(specKey);
                            spec.setSpecValue(specValue);
                            spec.setProduct(product);
                            product.getSpecifications().add(spec);
                        }
                    }
                }
            }
            
            productRepository.save(product);
            
            // Xóa tất cả ảnh cũ
            if (product.getImages() != null) {
                productImageRepository.deleteAll(product.getImages());
            }
            
            // Lưu danh sách ảnh mới
            int sortOrder = 0;
            
            // 1. Xử lý ảnh dán link (imageUrls)
            if (imageUrls != null && !imageUrls.trim().isEmpty()) {
                String[] urls = imageUrls.split("\\r?\\n");
                for (String url : urls) {
                    if (url != null && !url.trim().isEmpty()) {
                        com.example.demo.model.ProductImage img = new com.example.demo.model.ProductImage();
                        img.setImageUrl(url.trim());
                        img.setProduct(product);
                        img.setSortOrder(sortOrder);
                        img.setImageType(sortOrder == 0 ? "default" : "detail");
                        img = productImageRepository.save(img); // Lưu để lấy ID
                        
                        try {
                            String localUrl = url.trim();
                            if (localUrl.startsWith("http")) {
                                localUrl = fileStorageService.downloadImageIfNotExists(
                                    localUrl, String.valueOf(product.getId()), product.getName(), img.getImageId()
                                );
                            } else if (localUrl.startsWith("/uploads/") && !localUrl.contains("/" + product.getId() + "/")) {
                                java.nio.file.Path oldPath = java.nio.file.Paths.get("." + localUrl);
                                if (java.nio.file.Files.exists(oldPath)) {
                                    localUrl = fileStorageService.moveLocalImageToProductFolder(
                                        oldPath, String.valueOf(product.getId()), product.getName(), img.getImageId()
                                    );
                                }
                            }
                            if (!img.getImageUrl().equals(localUrl)) {
                                img.setImageUrl(localUrl);
                                productImageRepository.save(img);
                            }
                        } catch (Exception e) {
                            System.err.println("Lỗi xử lý ảnh link: " + e.getMessage());
                        }
                        sortOrder++;
                    }
                }
            }
            
            // 2. Xử lý ảnh upload từ máy (imageFiles)
            if (imageFiles != null && imageFiles.length > 0) {
                for (org.springframework.web.multipart.MultipartFile file : imageFiles) {
                    if (file != null && !file.isEmpty()) {
                        com.example.demo.model.ProductImage img = new com.example.demo.model.ProductImage();
                        img.setProduct(product);
                        img.setSortOrder(sortOrder);
                        img.setImageType(sortOrder == 0 ? "default" : "detail");
                        // Tạm đặt URL rỗng để lấy ID
                        img.setImageUrl("");
                        img = productImageRepository.save(img);
                        
                        try {
                            String localUrl = fileStorageService.storeMultipartFileToProductFolder(
                                file, String.valueOf(product.getId()), product.getName(), img.getImageId()
                            );
                            img.setImageUrl(localUrl);
                            productImageRepository.save(img);
                        } catch (Exception e) {
                            System.err.println("Lỗi xử lý upload ảnh: " + e.getMessage());
                            productImageRepository.delete(img);
                        }
                        sortOrder++;
                    }
                }
            }
            
            redirectAttributes.addFlashAttribute("success", "Cập nhật sản phẩm thành công.");
        } else {
            redirectAttributes.addFlashAttribute("error", "Không tìm thấy sản phẩm cần cập nhật.");
        }
        
        StringBuilder redirectUrl = new StringBuilder("redirect:/quanlykho?page=" + page);
        if (currentFilterStatus != null && !currentFilterStatus.isEmpty()) {
            redirectUrl.append("&status=").append(java.net.URLEncoder.encode(currentFilterStatus, java.nio.charset.StandardCharsets.UTF_8));
        }
        if (currentKeyword != null && !currentKeyword.isEmpty()) {
            redirectUrl.append("&keyword=").append(java.net.URLEncoder.encode(currentKeyword, java.nio.charset.StandardCharsets.UTF_8));
        }
        if (currentBrandId != null) {
            redirectUrl.append("&brandId=").append(currentBrandId);
        }
        return redirectUrl.toString();
    }

    @PostMapping("/admin/products/delete")
    public String deleteProduct(
            @RequestParam Long productId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) String currentFilterStatus,
            @RequestParam(required = false) String currentKeyword,
            @RequestParam(required = false) Long currentBrandId,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        
        com.example.demo.model.Product product = productRepository.findById(productId).orElse(null);
        if (product != null) {
            product.setDeleted(true);
            productRepository.save(product);
            redirectAttributes.addFlashAttribute("success", "Xóa sản phẩm thành công.");
        } else {
            redirectAttributes.addFlashAttribute("error", "Không tìm thấy sản phẩm cần xóa.");
        }
        
        StringBuilder redirectUrl = new StringBuilder("redirect:/quanlykho?page=" + page);
        if (currentFilterStatus != null && !currentFilterStatus.isEmpty()) {
            redirectUrl.append("&status=").append(java.net.URLEncoder.encode(currentFilterStatus, java.nio.charset.StandardCharsets.UTF_8));
        }
        if (currentKeyword != null && !currentKeyword.isEmpty()) {
            redirectUrl.append("&keyword=").append(java.net.URLEncoder.encode(currentKeyword, java.nio.charset.StandardCharsets.UTF_8));
        }
        if (currentBrandId != null) {
            redirectUrl.append("&brandId=").append(currentBrandId);
        }
        return redirectUrl.toString();
    }

    @PostMapping("/admin/promotions/create")
    public String createPromotion(
            @RequestParam String name,
            @RequestParam int discountPercent,
            @RequestParam String startDate,
            @RequestParam String endDate,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        try {
            com.example.demo.model.Promotion promotion = new com.example.demo.model.Promotion();
            promotion.setName(name);
            promotion.setDiscountPercent(discountPercent);
            if (startDate != null && !startDate.isEmpty()) {
                promotion.setStartDate(java.time.LocalDate.parse(startDate));
            }
            if (endDate != null && !endDate.isEmpty()) {
                promotion.setEndDate(java.time.LocalDate.parse(endDate));
            }
            promotionRepository.save(promotion);
            redirectAttributes.addFlashAttribute("success", "Thêm chương trình khuyến mãi thành công.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Lỗi khi thêm khuyến mãi: " + e.getMessage());
        }
        return "redirect:/quanlykho";
    }

    @PostMapping("/admin/promotions/update")
    public String updatePromotion(
            @RequestParam Long id,
            @RequestParam String name,
            @RequestParam int discountPercent,
            @RequestParam String startDate,
            @RequestParam String endDate,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        try {
            com.example.demo.model.Promotion promotion = promotionRepository.findById(id).orElse(null);
            if (promotion != null) {
                promotion.setName(name);
                promotion.setDiscountPercent(discountPercent);
                if (startDate != null && !startDate.isEmpty()) {
                    promotion.setStartDate(java.time.LocalDate.parse(startDate));
                }
                if (endDate != null && !endDate.isEmpty()) {
                    promotion.setEndDate(java.time.LocalDate.parse(endDate));
                }
                promotionRepository.save(promotion);
                redirectAttributes.addFlashAttribute("success", "Cập nhật khuyến mãi thành công.");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Lỗi khi cập nhật khuyến mãi: " + e.getMessage());
        }
        return "redirect:/quanlykho";
    }

    @PostMapping("/admin/promotions/delete")
    public String deletePromotion(@RequestParam Long id, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        try {
            com.example.demo.model.Promotion promotion = promotionRepository.findById(id).orElse(null);
            if (promotion != null) {
                java.util.List<com.example.demo.model.Product> products = productRepository.findAll();
                for (com.example.demo.model.Product p : products) {
                    if (p.getPromotions() != null && p.getPromotions().contains(promotion)) {
                        p.getPromotions().remove(promotion);
                        productRepository.save(p);
                    }
                }
                promotionRepository.delete(promotion);
                redirectAttributes.addFlashAttribute("success", "Xóa khuyến mãi thành công.");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Không thể xóa khuyến mãi do lỗi hệ thống.");
        }
        return "redirect:/quanlykho";
    }

    @GetMapping("/quanlynguoidung")
    public String viewQuanLyNguoiDungPage(@RequestParam(required = false) String keyword, Model model) {
        List<Customer> customers;
        if (keyword != null && !keyword.trim().isEmpty()) {
            customers = customerRepository.findByKeyword(keyword.trim());
        } else {
            customers = customerRepository.findAll();
        }
        model.addAttribute("customers", customers);
        model.addAttribute("keyword", keyword);
        return "admin/QuanLyNguoiDung";
    }

    @PostMapping("/admin/users/toggle-lock")
    public String toggleLockUser(@RequestParam Long id, 
                                 @RequestParam(required = false) String keyword, 
                                 org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        Customer customer = customerRepository.findById(id).orElse(null);
        if (customer != null) {
            boolean isLocked = customer.isLocked();
            customer.setLocked(!isLocked);
            customerRepository.save(customer);
            if (!isLocked) {
                redirectAttributes.addFlashAttribute("success", "Đã khóa tài khoản của " + customer.getName() + ".");
            } else {
                redirectAttributes.addFlashAttribute("success", "Đã mở khóa tài khoản của " + customer.getName() + ".");
            }
        } else {
            redirectAttributes.addFlashAttribute("error", "Không tìm thấy người dùng.");
        }
        return "redirect:/quanlynguoidung" + (keyword != null && !keyword.trim().isEmpty() ? "?keyword=" + keyword.trim() : "");
    }

    @GetMapping("/admin/users/{id}/orders")
    @ResponseBody
    public ResponseEntity<?> getCustomerOrders(@PathVariable Long id) {
        Customer customer = customerRepository.findById(id).orElse(null);
        if (customer == null) {
            return ResponseEntity.notFound().build();
        }
        List<com.example.demo.model.Order> orders = orderRepository.findByCustomerOrderByOrderDateDesc(customer);
        List<Map<String, Object>> response = new java.util.ArrayList<>();
        
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        
        for (com.example.demo.model.Order order : orders) {
            Map<String, Object> orderMap = new HashMap<>();
            orderMap.put("orderId", order.getOrderId());
            orderMap.put("orderDate", order.getOrderDate() != null ? order.getOrderDate().format(formatter) : "N/A");
            orderMap.put("totalAmount", order.getTotalAmount());
            orderMap.put("status", order.getStatus());
            
            if (order.getShippingAddress() != null) {
                orderMap.put("address", order.getShippingAddress().getAddress());
                orderMap.put("phone", order.getShippingAddress().getPhoneNumber());
            } else {
                orderMap.put("address", "N/A");
                orderMap.put("phone", "N/A");
            }
            
            List<Map<String, Object>> items = new java.util.ArrayList<>();
            double calculatedOriginalTotal = 0.0;
            if (order.getOrderDetails() != null) {
                for (com.example.demo.model.OrderDetail od : order.getOrderDetails()) {
                    Map<String, Object> itemMap = new HashMap<>();
                    itemMap.put("productName", od.getProduct() != null ? od.getProduct().getName() : "Sản phẩm đã xóa");
                    itemMap.put("quantity", od.getQuantity());
                    
                    double originalPrice = od.getProduct() != null ? od.getProduct().getPrice() : od.getPrice();
                    itemMap.put("originalPrice", originalPrice);
                    itemMap.put("price", od.getPrice()); // Keep actual price for reference
                    
                    calculatedOriginalTotal += originalPrice * od.getQuantity();
                    items.add(itemMap);
                }
            }
            orderMap.put("items", items);
            
            double discountAmount = calculatedOriginalTotal - order.getTotalAmount();
            if (discountAmount < 0) discountAmount = 0;
            
            orderMap.put("originalTotal", calculatedOriginalTotal);
            orderMap.put("discountAmount", discountAmount);
            response.add(orderMap);
        }
        return ResponseEntity.ok(response);
    }


    @GetMapping("/quanlydanhgia")
    public String viewQuanLyDanhGiaPage(@RequestParam(required = false) Long productId,
                                        @RequestParam(required = false) Integer rating,
                                        Model model) {
        java.util.List<com.example.demo.model.Review> reviews = reviewRepository.findByFilters(productId, rating);
        model.addAttribute("reviews", reviews);
        model.addAttribute("products", productRepository.findByDeletedFalse());
        model.addAttribute("selectedProductId", productId);
        model.addAttribute("selectedRating", rating);
        return "admin/QuanLyDanhGia";
    }

    @PostMapping("/admin/danhgia/xoa")
    public String deleteReview(@RequestParam Long id,
                               @RequestParam(required = false) Long productId,
                               @RequestParam(required = false) Integer rating,
                               org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        try {
            com.example.demo.model.Review review = reviewRepository.findById(id).orElse(null);
            if (review != null) {
                reviewRepository.delete(review);
                redirectAttributes.addFlashAttribute("success", "Xóa đánh giá thành công.");
            } else {
                redirectAttributes.addFlashAttribute("error", "Không tìm thấy đánh giá.");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Lỗi khi xóa đánh giá: " + e.getMessage());
        }
        
        StringBuilder redirectUrl = new StringBuilder("redirect:/quanlydanhgia?");
        if (productId != null) redirectUrl.append("productId=").append(productId).append("&");
        if (rating != null) redirectUrl.append("rating=").append(rating).append("&");
        
        String url = redirectUrl.toString();
        if (url.endsWith("&") || url.endsWith("?")) {
            url = url.substring(0, url.length() - 1);
        }
        return url;
    }

    private String getPeriodLabel(java.time.LocalDateTime orderDate, String periodType) {
        if ("day".equalsIgnoreCase(periodType)) {
            return orderDate.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        } else if ("week".equalsIgnoreCase(periodType)) {
            java.time.temporal.WeekFields weekFields = java.time.temporal.WeekFields.of(java.util.Locale.getDefault());
            int weekNumber = orderDate.get(weekFields.weekOfWeekBasedYear());
            int year = orderDate.get(weekFields.weekBasedYear());
            return "Tuần " + weekNumber + " (" + year + ")";
        } else if ("month".equalsIgnoreCase(periodType)) {
            return orderDate.format(java.time.format.DateTimeFormatter.ofPattern("MM/yyyy"));
        } else if ("year".equalsIgnoreCase(periodType)) {
            return orderDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyy"));
        }
        return orderDate.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    @GetMapping("/quanlybaocao")
    public String viewQuanLyBaoCaoPage(
            @RequestParam(name = "periodType", defaultValue = "day") String periodType,
            @RequestParam(name = "startDate", required = false) String startDateParam,
            @RequestParam(name = "endDate", required = false) String endDateParam,
            Model model) {
        
        java.time.LocalDateTime start;
        java.time.LocalDateTime end;

        if (startDateParam != null && !startDateParam.isEmpty() && endDateParam != null && !endDateParam.isEmpty()) {
            start = java.time.LocalDate.parse(startDateParam).atStartOfDay();
            end = java.time.LocalDate.parse(endDateParam).atTime(23, 59, 59, 999999999);
        } else {
            java.time.LocalDate today = java.time.LocalDate.now();
            if ("day".equalsIgnoreCase(periodType)) {
                start = today.minusDays(30).atStartOfDay();
            } else if ("week".equalsIgnoreCase(periodType)) {
                start = today.minusWeeks(12).atStartOfDay();
            } else if ("month".equalsIgnoreCase(periodType)) {
                start = today.minusMonths(12).atStartOfDay();
            } else {
                start = today.minusYears(5).atStartOfDay();
            }
            end = today.atTime(23, 59, 59, 999999999);
        }

        java.util.List<com.example.demo.model.Order> orders = orderRepository.findAllByOrderDateBetweenOrderByOrderDateDesc(start, end);
        java.util.Collections.reverse(orders);

        java.util.Map<String, Double> revenueMap = new java.util.LinkedHashMap<>();
        java.util.Map<String, Long> orderCountMap = new java.util.LinkedHashMap<>();

        // Grouping in Java
        for (com.example.demo.model.Order order : orders) {
            String label = getPeriodLabel(order.getOrderDate(), periodType);
            revenueMap.put(label, revenueMap.getOrDefault(label, 0.0) + order.getTotalAmount());
            orderCountMap.put(label, orderCountMap.getOrDefault(label, 0L) + 1L);
        }

        model.addAttribute("revenueLabels", revenueMap.keySet().stream().toList());
        model.addAttribute("revenueValues", revenueMap.values().stream().toList());
        model.addAttribute("orderCounts", orderCountMap.values().stream().toList());
        model.addAttribute("revenueMap", revenueMap);
        model.addAttribute("orderCountMap", orderCountMap);

        model.addAttribute("selectedPeriodType", periodType);
        model.addAttribute("startDate", startDateParam != null ? startDateParam : start.toLocalDate().toString());
        model.addAttribute("endDate", endDateParam != null ? endDateParam : end.toLocalDate().toString());

        // Báo cáo sản phẩm
        // Top 10 bán chạy
        java.util.List<Object[]> topSellingData = productRepository.findTopSellingProductsWithStats(org.springframework.data.domain.PageRequest.of(0, 10));
        model.addAttribute("topSellingProducts", topSellingData);

        // Tồn kho nhiều nhất
        java.util.List<com.example.demo.model.Product> mostStocked = productRepository.findMostStockedProducts(org.springframework.data.domain.PageRequest.of(0, 10));
        model.addAttribute("mostStockedProducts", mostStocked);

        // Chưa có đơn nào
        java.util.List<com.example.demo.model.Product> unsold = productRepository.findUnsoldProducts();
        model.addAttribute("unsoldProducts", unsold);

        // Báo cáo khách hàng
        // Top 10 khách hàng mua nhiều nhất
        java.util.List<Object[]> topCustomersGlobal = orderRepository.findTopCustomersGlobal(org.springframework.data.domain.PageRequest.of(0, 10));
        model.addAttribute("topCustomersGlobal", topCustomersGlobal);

        // Khách hàng mới trong tháng
        java.time.LocalDateTime startOfMonth = java.time.LocalDate.now().withDayOfMonth(1).atStartOfDay();
        java.time.LocalDateTime endOfMonth = java.time.LocalDate.now().with(java.time.temporal.TemporalAdjusters.lastDayOfMonth()).atTime(23, 59, 59, 999999999);
        java.util.List<com.example.demo.model.Customer> newCustomers = customerRepository.findNewCustomersBetween(startOfMonth, endOfMonth);
        model.addAttribute("newCustomersThisMonth", newCustomers);

        return "admin/QuanLyBaoCao";
    }

    @GetMapping("/admin/baocao/export-excel")
    public void exportBaoCaoExcel(
            @RequestParam(name = "periodType", defaultValue = "day") String periodType,
            @RequestParam(name = "startDate", required = false) String startDateParam,
            @RequestParam(name = "endDate", required = false) String endDateParam,
            jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        
        java.time.LocalDateTime start;
        java.time.LocalDateTime end;

        if (startDateParam != null && !startDateParam.isEmpty() && endDateParam != null && !endDateParam.isEmpty()) {
            start = java.time.LocalDate.parse(startDateParam).atStartOfDay();
            end = java.time.LocalDate.parse(endDateParam).atTime(23, 59, 59, 999999999);
        } else {
            java.time.LocalDate today = java.time.LocalDate.now();
            if ("day".equalsIgnoreCase(periodType)) {
                start = today.minusDays(30).atStartOfDay();
            } else if ("week".equalsIgnoreCase(periodType)) {
                start = today.minusWeeks(12).atStartOfDay();
            } else if ("month".equalsIgnoreCase(periodType)) {
                start = today.minusMonths(12).atStartOfDay();
            } else {
                start = today.minusYears(5).atStartOfDay();
            }
            end = today.atTime(23, 59, 59, 999999999);
        }

        java.util.List<com.example.demo.model.Order> orders = orderRepository.findAllByOrderDateBetweenOrderByOrderDateDesc(start, end);
        java.util.Collections.reverse(orders);

        java.util.Map<String, Double> revenueMap = new java.util.LinkedHashMap<>();
        java.util.Map<String, Long> orderCountMap = new java.util.LinkedHashMap<>();

        // Grouping
        for (com.example.demo.model.Order order : orders) {
            String label = getPeriodLabel(order.getOrderDate(), periodType);
            revenueMap.put(label, revenueMap.getOrDefault(label, 0.0) + order.getTotalAmount());
            orderCountMap.put(label, orderCountMap.getOrDefault(label, 0L) + 1L);
        }

        String periodText = "Ngày";
        if ("week".equalsIgnoreCase(periodType)) periodText = "Tuần";
        else if ("month".equalsIgnoreCase(periodType)) periodText = "Tháng";
        else if ("year".equalsIgnoreCase(periodType)) periodText = "Năm";

        String fileName = "BaoCaoDoanhThu_Theo_" + periodType + "_" + java.time.LocalDate.now() + ".xlsx";

        try (org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook()) {
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.createSheet("Doanh thu");

            // Cell Styles
            org.apache.poi.xssf.usermodel.XSSFCellStyle titleStyle = workbook.createCellStyle();
            org.apache.poi.xssf.usermodel.XSSFFont titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 16);
            titleFont.setFontName("Arial");
            titleStyle.setFont(titleFont);

            org.apache.poi.xssf.usermodel.XSSFCellStyle headerStyle = workbook.createCellStyle();
            org.apache.poi.xssf.usermodel.XSSFFont headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
            headerFont.setFontName("Arial");
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(new org.apache.poi.xssf.usermodel.XSSFColor(new java.awt.Color(233, 195, 73), null));
            headerStyle.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.CENTER);
            headerStyle.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.MEDIUM);

            org.apache.poi.xssf.usermodel.XSSFCellStyle dataStyle = workbook.createCellStyle();
            dataStyle.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            dataStyle.setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            dataStyle.setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            dataStyle.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN);

            org.apache.poi.xssf.usermodel.XSSFCellStyle numberStyle = workbook.createCellStyle();
            numberStyle.cloneStyleFrom(dataStyle);
            numberStyle.setDataFormat(workbook.createDataFormat().getFormat("#,##0"));
            numberStyle.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.RIGHT);

            org.apache.poi.xssf.usermodel.XSSFCellStyle totalStyle = workbook.createCellStyle();
            org.apache.poi.xssf.usermodel.XSSFFont totalFont = workbook.createFont();
            totalFont.setBold(true);
            totalFont.setFontName("Arial");
            totalStyle.setFont(totalFont);
            totalStyle.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.DOUBLE);
            totalStyle.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.MEDIUM);
            totalStyle.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.RIGHT);

            // Title Row
            org.apache.poi.ss.usermodel.Row r0 = sheet.createRow(0);
            org.apache.poi.ss.usermodel.Cell c0 = r0.createCell(0);
            c0.setCellValue("BÁO CÁO DOANH THU THEO " + periodText.toUpperCase());
            c0.setCellStyle(titleStyle);

            org.apache.poi.ss.usermodel.Row r1 = sheet.createRow(1);
            r1.createCell(0).setCellValue("Khoảng thời gian: " + start.toLocalDate() + " đến " + end.toLocalDate());

            // Header Table Row
            org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(3);
            String[] headers = { "Thời gian (" + periodText + ")", "Số lượng đơn hàng", "Doanh thu (VNĐ)" };
            for (int i = 0; i < headers.length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // Fill Data
            int rowIdx = 4;
            double grandTotal = 0.0;
            long totalOrdersCount = 0;
            for (java.util.Map.Entry<String, Double> entry : revenueMap.entrySet()) {
                org.apache.poi.ss.usermodel.Row row = sheet.createRow(rowIdx++);
                
                org.apache.poi.ss.usermodel.Cell cellTime = row.createCell(0);
                cellTime.setCellValue(entry.getKey());
                cellTime.setCellStyle(dataStyle);

                long count = orderCountMap.getOrDefault(entry.getKey(), 0L);
                org.apache.poi.ss.usermodel.Cell cellCount = row.createCell(1);
                cellCount.setCellValue(count);
                cellCount.setCellStyle(numberStyle);
                totalOrdersCount += count;

                org.apache.poi.ss.usermodel.Cell cellRevenue = row.createCell(2);
                cellRevenue.setCellValue(entry.getValue());
                cellRevenue.setCellStyle(numberStyle);
                grandTotal += entry.getValue();
            }

            // Total Row
            org.apache.poi.ss.usermodel.Row totalRow = sheet.createRow(rowIdx);
            org.apache.poi.ss.usermodel.Cell cellTotalText = totalRow.createCell(0);
            cellTotalText.setCellValue("TỔNG CỘNG:");
            cellTotalText.setCellStyle(totalStyle);

            org.apache.poi.ss.usermodel.Cell cellTotalCount = totalRow.createCell(1);
            cellTotalCount.setCellValue(totalOrdersCount);
            cellTotalCount.setCellStyle(totalStyle);

            org.apache.poi.ss.usermodel.Cell cellTotalRevenue = totalRow.createCell(2);
            cellTotalRevenue.setCellValue(grandTotal);
            cellTotalRevenue.setCellStyle(totalStyle);

            // Auto-size columns
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=" + fileName);
            workbook.write(response.getOutputStream());
        }
    }
}