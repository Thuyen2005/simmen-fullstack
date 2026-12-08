package vn.simmen.controller;

import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import vn.simmen.entity.Category;
import vn.simmen.entity.Product;
import vn.simmen.repository.ProductRepository;
import vn.simmen.service.AppBaseUrlResolver;
import vn.simmen.service.CategoryService;

@RestController
public class SitemapController {

    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;

    private final CategoryService categoryService;
    private final ProductRepository productRepository;
    private final AppBaseUrlResolver appBaseUrlResolver;

    public SitemapController(CategoryService categoryService,
                             ProductRepository productRepository,
                             AppBaseUrlResolver appBaseUrlResolver) {
        this.categoryService = categoryService;
        this.productRepository = productRepository;
        this.appBaseUrlResolver = appBaseUrlResolver;
    }

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> robots(HttpServletRequest request) {
        String baseUrl = appBaseUrlResolver.resolve(request);
        String body = """
                User-agent: *
                Allow: /
                Disallow: /admin/
                Disallow: /checkout
                Disallow: /orders
                Disallow: /profile
                Disallow: /wishlist
                Disallow: /notifications
                Disallow: /payment/
                Disallow: /api/

                Sitemap: %s/sitemap.xml
                """.formatted(baseUrl);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic())
                .body(body);
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<String> sitemap(HttpServletRequest request) {
        String baseUrl = appBaseUrlResolver.resolve(request);
        StringBuilder xml = new StringBuilder(2048);
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");

        appendUrl(xml, baseUrl + "/home", null, "daily", "1.0");
        appendUrl(xml, baseUrl + "/products", null, "daily", "0.9");
        appendUrl(xml, baseUrl + "/vouchers", null, "weekly", "0.7");

        List<Category> categories = categoryService.getAllCategories();
        for (Category cat : categories) {
            appendUrl(xml, baseUrl + "/products?cid=" + cat.getCategoryId(), null, "weekly", "0.8");
        }

        List<Product> products = productRepository
                .findByActiveTrue(PageRequest.of(0, 500, Sort.by(Sort.Order.desc("productId"))))
                .getContent();
        for (Product product : products) {
            String lastMod = product.getCreatedAt() != null
                    ? product.getCreatedAt().toLocalDate().format(ISO_DATE)
                    : null;
            appendUrl(xml, baseUrl + "/product-detail/" + product.getProductId(), lastMod, "weekly", "0.8");
        }

        xml.append("</urlset>\n");
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic())
                .body(xml.toString());
    }

    private void appendUrl(StringBuilder xml, String loc, String lastMod, String changeFreq, String priority) {
        xml.append("  <url>\n");
        xml.append("    <loc>").append(escapeXml(loc)).append("</loc>\n");
        if (lastMod != null) {
            xml.append("    <lastmod>").append(escapeXml(lastMod)).append("</lastmod>\n");
        }
        xml.append("    <changefreq>").append(changeFreq).append("</changefreq>\n");
        xml.append("    <priority>").append(priority).append("</priority>\n");
        xml.append("  </url>\n");
    }

    private String escapeXml(String raw) {
        return raw.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
