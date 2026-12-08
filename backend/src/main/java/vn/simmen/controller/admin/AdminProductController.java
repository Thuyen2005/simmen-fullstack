package vn.simmen.controller.admin;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;
import vn.simmen.dto.ProductForm;
import vn.simmen.dto.VariantForm;
import vn.simmen.dto.VariantStockUpdateRequest;
import vn.simmen.entity.Product;
import vn.simmen.service.CategoryService;
import vn.simmen.service.FileStorageService.InvalidUploadException;
import vn.simmen.service.ProductService;
import vn.simmen.util.PaginationUtils;

@Controller
@RequestMapping("/admin/products")
public class AdminProductController {

    private static final int ADMIN_PAGE_SIZE = 10;

    private final ProductService productService;
    private final CategoryService categoryService;

    public AdminProductController(ProductService productService, CategoryService categoryService) {
        this.productService = productService;
        this.categoryService = categoryService;
    }

    @GetMapping
    public String listProducts(
            @RequestParam(name = "cid", required = false) String cid,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "lowStock", required = false, defaultValue = "false") boolean lowStock,
            @RequestParam(name = "page", required = false) String page,
            Model model) {
        Integer categoryId = PaginationUtils.parsePositiveInt(cid);
        String cleanKeyword = PaginationUtils.clampKeyword(keyword, 100);
        int parsedPage = PaginationUtils.parsePage(page);
        Page<Product> productPage = productService.searchProductsForAdmin(
                categoryId, cleanKeyword, lowStock, parsedPage, ADMIN_PAGE_SIZE);
        model.addAttribute("productPage", productPage);
        model.addAttribute("selectedCid", categoryId);
        model.addAttribute("keyword", cleanKeyword);
        model.addAttribute("lowStock", lowStock);
        model.addAttribute("categoryList", categoryService.getAllCategories());
        model.addAttribute("activeNav", "products");
        model.addAttribute("pageTitle", "Quản lý sản phẩm - SIMMEN Admin");
        return "admin/products";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("productForm", new ProductForm());
        populateProductFormModel(null, model, "Thêm sản phẩm mới - SIMMEN Admin");
        return "admin/product-form";
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable("id") Integer id, Model model) {
        Product product = productService.findByIdForAdmin(id).orElse(null);
        if (product == null) {
            return "redirect:/admin/products?error=not_found";
        }
        ProductForm form = new ProductForm();
        form.setProductId(product.getProductId());
        form.setProductName(product.getProductName());
        form.setCategoryId(product.getCategory() != null ? product.getCategory().getCategoryId() : null);
        form.setPrice(product.getPrice());
        form.setStock(product.getStock());
        form.setSizeList(product.getSizeList());
        form.setDescription(product.getDescription());
        form.setActive(product.getActive());
        form.setExistingImage(product.getImage());

        model.addAttribute("productForm", form);
        populateProductFormModel(id, model, "Chỉnh sửa sản phẩm #" + id + " - SIMMEN Admin");
        return "admin/product-form";
    }

    @PostMapping("/save")
    public String saveProduct(
            @Valid @ModelAttribute("productForm") ProductForm productForm,
            BindingResult bindingResult,
            @RequestParam(name = "imageFile", required = false) MultipartFile imageFile,
            Model model) {
        Integer productId = productForm.getProductId();
        if (bindingResult.hasErrors()) {
            populateProductFormModel(productId, model, productId != null
                    ? "Chỉnh sửa sản phẩm - SIMMEN Admin"
                    : "Thêm sản phẩm mới - SIMMEN Admin");
            return "admin/product-form";
        }

        try {
            productService.saveProductFromAdmin(productForm, imageFile);
            return "redirect:/admin/products?msg=saved";
        } catch (InvalidUploadException | IllegalArgumentException e) {
            model.addAttribute("errorMessage", e.getMessage());
            populateProductFormModel(productId, model, "Lưu sản phẩm - SIMMEN Admin");
            return "admin/product-form";
        }
    }

    @PostMapping("/{id}/toggle-active")
    public String toggleActive(@PathVariable("id") Integer id) {
        try {
            productService.toggleProductActive(id);
            return "redirect:/admin/products?msg=toggled";
        } catch (IllegalArgumentException e) {
            return "redirect:/admin/products?error=not_found";
        }
    }

    @PostMapping("/{id}/variants/save")
    public String saveVariant(
            @PathVariable("id") Integer id,
            @Valid @ModelAttribute VariantForm variantForm,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return redirectVariantBindingError(id, bindingResult, redirectAttributes);
        }
        try {
            productService.saveVariantFromAdmin(
                    id,
                    variantForm.getVariantId(),
                    variantForm.getSku(),
                    variantForm.getSize(),
                    variantForm.getColorName(),
                    variantForm.getColorHex(),
                    variantForm.getStock(),
                    variantForm.getPriceOverride());
            return "redirect:/admin/products/" + id + "/edit?msg=variant_saved#variants-section";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("variantErrorMessage", e.getMessage());
            return "redirect:/admin/products/" + id + "/edit?error=variant_error#variants-section";
        }
    }

    @PostMapping("/{id}/variants/{variantId}/update")
    public String updateVariantStock(
            @PathVariable("id") Integer id,
            @PathVariable("variantId") Integer variantId,
            @Valid @ModelAttribute VariantStockUpdateRequest form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return redirectVariantBindingError(id, bindingResult, redirectAttributes);
        }
        try {
            productService.updateVariantStock(id, variantId, form.getStock(), form.getPriceOverride(), form.isActive());
            return "redirect:/admin/products/" + id + "/edit?msg=variant_saved#variants-section";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("variantErrorMessage", e.getMessage());
            return "redirect:/admin/products/" + id + "/edit?error=variant_error#variants-section";
        }
    }

    private String redirectVariantBindingError(Integer id, BindingResult bindingResult, RedirectAttributes redirectAttributes) {
        String msg = bindingResult.getFieldErrors().stream()
                .findFirst()
                .map(err -> err.getDefaultMessage() != null && !err.getDefaultMessage().isBlank()
                        ? err.getDefaultMessage()
                        : "Thông tin biến thể không hợp lệ.")
                .orElse("Thông tin biến thể không hợp lệ.");
        redirectAttributes.addFlashAttribute("variantErrorMessage", msg);
        return "redirect:/admin/products/" + id + "/edit?error=variant_error#variants-section";
    }

    @PostMapping("/{id}/variants/{variantId}/delete")
    public String deleteVariant(@PathVariable("id") Integer id,
                                @PathVariable("variantId") Integer variantId,
                                RedirectAttributes redirectAttributes) {
        try {
            productService.deleteOrDeactivateVariant(id, variantId);
            return "redirect:/admin/products/" + id + "/edit?msg=variant_deleted#variants-section";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("variantErrorMessage", e.getMessage());
            return "redirect:/admin/products/" + id + "/edit?error=variant_error#variants-section";
        }
    }

    @PostMapping("/{id}/images/add")
    public String addGalleryImage(
            @PathVariable("id") Integer id,
            @RequestParam(name = "imageFile") MultipartFile imageFile,
            @RequestParam(name = "altText", required = false) String altText,
            @RequestParam(name = "setPrimary", defaultValue = "false") boolean setPrimary,
            RedirectAttributes redirectAttributes) {
        try {
            productService.addGalleryImage(id, imageFile, altText, setPrimary);
            return "redirect:/admin/products/" + id + "/edit?msg=image_added#gallery-section";
        } catch (InvalidUploadException | IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("galleryErrorMessage", e.getMessage());
            return "redirect:/admin/products/" + id + "/edit?error=image_error#gallery-section";
        }
    }

    @PostMapping("/{id}/images/{imageId}/primary")
    public String setPrimaryImage(@PathVariable("id") Integer id,
                                  @PathVariable("imageId") Integer imageId,
                                  RedirectAttributes redirectAttributes) {
        try {
            productService.setPrimaryGalleryImage(id, imageId);
            return "redirect:/admin/products/" + id + "/edit?msg=image_primary#gallery-section";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("galleryErrorMessage", e.getMessage());
            return "redirect:/admin/products/" + id + "/edit?error=image_error#gallery-section";
        }
    }

    @PostMapping("/{id}/images/{imageId}/delete")
    public String deleteGalleryImage(@PathVariable("id") Integer id,
                                     @PathVariable("imageId") Integer imageId,
                                     RedirectAttributes redirectAttributes) {
        try {
            productService.deleteGalleryImage(id, imageId);
            return "redirect:/admin/products/" + id + "/edit?msg=image_deleted#gallery-section";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("galleryErrorMessage", e.getMessage());
            return "redirect:/admin/products/" + id + "/edit?error=image_error#gallery-section";
        }
    }

    private void populateProductFormModel(Integer productId, Model model, String pageTitle) {
        if (productId != null) {
            model.addAttribute("variants", productService.getAllVariantsForAdmin(productId));
            model.addAttribute("galleryImages", productService.getGalleryImages(productId));
        }
        model.addAttribute("categoryList", categoryService.getAllCategories());
        model.addAttribute("activeNav", "products");
        model.addAttribute("pageTitle", pageTitle);
    }
}
