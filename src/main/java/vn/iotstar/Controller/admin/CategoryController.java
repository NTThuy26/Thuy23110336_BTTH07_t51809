package vn.iotstar.Controller.admin;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import jakarta.validation.Valid;

import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import vn.iotstar.Entity.CategoryEntity;
import vn.iotstar.Model.CategoryModel;
import vn.iotstar.Service.ICategoryService;

@Controller
@RequestMapping("admin/categories")
public class CategoryController {
    
    @Autowired
    ICategoryService categoryService;

    // Default redirect to search paginated
    @GetMapping("")
    public String index() {
        return "redirect:/admin/categories/searchpaginated";
    }

    @GetMapping("add")
    public String add(ModelMap model) {
        CategoryModel cateModel = new CategoryModel();
        cateModel.setIsEdit(false);
        model.addAttribute("category", cateModel);
        return "admin/categories/addOrEdit";
    }
    
    @PostMapping("saveOrUpdate")
    public String saveOrUpdate(ModelMap model,
        @Valid @ModelAttribute("category") CategoryModel cateModel, 
        BindingResult result, RedirectAttributes redirectAttributes) {
        
        if(result.hasErrors()) {
            return "admin/categories/addOrEdit";
        }

        try {
            CategoryEntity entity = new CategoryEntity();
            BeanUtils.copyProperties(cateModel, entity);
            categoryService.save(entity);
            
            String message = cateModel.getIsEdit() ? 
                "Category updated successfully!" : 
                "Category added successfully!";
            redirectAttributes.addFlashAttribute("message", message);
            redirectAttributes.addFlashAttribute("messageType", "success");
            
        } catch (Exception e) {
            String errorMessage = "Error saving category: " + e.getMessage();
            redirectAttributes.addFlashAttribute("message", errorMessage);
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        
        return "redirect:/admin/categories/searchpaginated";
    }

    @RequestMapping("list")
    public String list(ModelMap model) {
        List<CategoryEntity> list = categoryService.findAll();
        model.addAttribute("categories", list);
        return "admin/categories/list";
    }

    @GetMapping("view/{categoryId}")
    public ModelAndView view(ModelMap model, @PathVariable("categoryId") Long categoryId) {
        Optional<CategoryEntity> optCategory = categoryService.findById(categoryId);
        if(optCategory.isPresent()) {
            CategoryEntity entity = optCategory.get();
            model.addAttribute("category", entity);
            return new ModelAndView("admin/categories/view");
        }
        model.addAttribute("message", "Category not found!");
        return new ModelAndView("redirect:/admin/categories/searchpaginated");
    }

    @GetMapping("edit/{categoryId}")
    public ModelAndView edit(ModelMap model, @PathVariable("categoryId") Long categoryId) {
        Optional<CategoryEntity> optCategory = categoryService.findById(categoryId);
        CategoryModel cateModel = new CategoryModel();
        
        if(optCategory.isPresent()) {
            CategoryEntity entity = optCategory.get();
            BeanUtils.copyProperties(entity, cateModel);
            cateModel.setIsEdit(true);
            model.addAttribute("category", cateModel);
            return new ModelAndView("admin/categories/addOrEdit");
        }
        model.addAttribute("message", "Category not found!");
        return new ModelAndView("redirect:/admin/categories/searchpaginated");
    }
    
    @GetMapping("delete/{categoryId}")
    public String delete(@PathVariable("categoryId") Long categoryId, 
                        RedirectAttributes redirectAttributes) {
        try {
            Optional<CategoryEntity> optCategory = categoryService.findById(categoryId);
            if(optCategory.isPresent()) {
                CategoryEntity category = optCategory.get();
                
                // Check if category has products
                if(category.getProducts() != null && !category.getProducts().isEmpty()) {
                    redirectAttributes.addFlashAttribute("message", 
                        "Cannot delete category because it contains products!");
                    redirectAttributes.addFlashAttribute("messageType", "warning");
                } else {
                    categoryService.deleteById(categoryId);
                    redirectAttributes.addFlashAttribute("message", 
                        "Category deleted successfully!");
                    redirectAttributes.addFlashAttribute("messageType", "success");
                }
            } else {
                redirectAttributes.addFlashAttribute("message", "Category not found!");
                redirectAttributes.addFlashAttribute("messageType", "error");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", 
                "Error deleting category: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        
        return "redirect:/admin/categories/searchpaginated";
    }

    @GetMapping("search")
    public String search(ModelMap model, @RequestParam(name="name", required = false) String name) {
        List<CategoryEntity> list = null;
        if(StringUtils.hasText(name)) {
            list = categoryService.findByNameContaining(name);
            model.addAttribute("searchKeyword", name);
        } else {
            list = categoryService.findAll();
        }
        model.addAttribute("categories", list);
        return "admin/categories/search";
    }

    @RequestMapping("searchpaginated")
    public String searchPaginated(ModelMap model, 
        @RequestParam(name="name", required = false) String name,
        @RequestParam("page") Optional<Integer> page, 
        @RequestParam("size") Optional<Integer> size) {

        int currentPage = page.orElse(1);
        int pageSize = size.orElse(5);

        Pageable pageable = PageRequest.of(currentPage - 1, pageSize, 
            Sort.by(Sort.Direction.ASC, "name"));
        
        Page<CategoryEntity> resultPage;
        
        if(StringUtils.hasText(name)) {
            resultPage = categoryService.findByNameContaining(name, pageable);
            model.addAttribute("name", name);
        } else {
            resultPage = categoryService.findAll(pageable);
        }

        model.addAttribute("categoryPage", resultPage);

        // Create page numbers for pagination
        int totalPages = resultPage.getTotalPages();
        if(totalPages > 0) {
            int start = Math.max(1, currentPage - 2);
            int end = Math.min(currentPage + 2, totalPages);
            
            if(totalPages > 5) {
                if(end == totalPages) start = end - 4;
                if(start == 1) end = start + 4;
            }
            
            List<Integer> pageNumbers = IntStream.rangeClosed(start, end)
                .boxed().collect(Collectors.toList());
            model.addAttribute("pageNumbers", pageNumbers);
        }

        // Add pagination info
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("totalElements", resultPage.getTotalElements());
        model.addAttribute("pageSize", pageSize);

        return "admin/categories/searchpaginated";
    }
}