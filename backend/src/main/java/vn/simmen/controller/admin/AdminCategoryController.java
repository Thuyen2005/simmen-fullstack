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

import jakarta.validation.Valid;
import vn.simmen.dto.CategoryForm;
import vn.simmen.entity.Category;
import vn.simmen.service.CategoryService;
import vn.simmen.util.PaginationUtils;

@Controller
@RequestMapping("/admin/categories")
public class AdminCategoryController {

    private static final int ADMIN_CATEGORY_PAGE_SIZE = 10;

    private final CategoryService categoryService;

    public AdminCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public String listCategories(@RequestParam(name = "editId", required = false) String editId,
                                 @RequestParam(name = "keyword", required = false) String keyword,
                                 @RequestParam(name = "page", required = false) String page,
                                 Model model) {
        CategoryForm form = new CategoryForm();
        Integer parsedEditId = PaginationUtils.parsePositiveInt(editId);
        if (parsedEditId != null) {
            Category cat = categoryService.getCategoryById(parsedEditId).orElse(null);
            if (cat != null) {
                form.setCategoryId(cat.getCategoryId());
                form.setCategoryName(cat.getCategoryName());
                form.setDescription(cat.getDescription());
            }
        }
        populateModel(model, form, keyword, PaginationUtils.parsePage(page));
        return "admin/categories";
    }

    @PostMapping("/save")
    public String saveCategory(@Valid @ModelAttribute("categoryForm") CategoryForm categoryForm,
                               BindingResult bindingResult,
                               Model model) {
        if (bindingResult.hasErrors()) {
            populateModel(model, categoryForm, null, 1);
            return "admin/categories";
        }
        try {
            categoryService.saveCategory(categoryForm);
            return "redirect:/admin/categories?msg=saved";
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorMessage", e.getMessage());
            populateModel(model, categoryForm, null, 1);
            return "admin/categories";
        }
    }

    @PostMapping("/{id}/delete")
    public String deleteCategory(@PathVariable("id") Integer id) {
        try {
            categoryService.deleteCategory(id);
            return "redirect:/admin/categories?msg=deleted";
        } catch (IllegalStateException e) {
            return "redirect:/admin/categories?error=has_products";
        } catch (IllegalArgumentException e) {
            return "redirect:/admin/categories?error=not_found";
        }
    }

    private void populateModel(Model model, CategoryForm form, String keyword, int page) {
        String cleanKeyword = PaginationUtils.clampKeyword(keyword, 100);
        Page<Category> categoryPage = categoryService.searchCategoriesForAdmin(cleanKeyword, page, ADMIN_CATEGORY_PAGE_SIZE);
        model.addAttribute("categoryForm", form);
        model.addAttribute("categoryList", categoryPage.getContent());
        model.addAttribute("categoryPage", categoryPage);
        model.addAttribute("keyword", cleanKeyword);
        model.addAttribute("currentPage", categoryPage.getNumber() + 1);
        model.addAttribute("totalPages", Math.max(1, categoryPage.getTotalPages()));
        model.addAttribute("productCounts", categoryService.getProductCountsByCategory());
        model.addAttribute("activeNav", "categories");
        model.addAttribute("pageTitle", "Quản lý danh mục - SIMMEN Admin");
    }
}
