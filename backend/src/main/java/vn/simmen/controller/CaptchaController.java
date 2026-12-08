package vn.simmen.controller;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.security.SecureRandom;

import javax.imageio.ImageIO;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Controller
public class CaptchaController {

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    @GetMapping("/captcha/image")
    public void generateCaptcha(HttpSession session, HttpServletResponse response) throws IOException {
        int width = 160;
        int height = 48;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setColor(new Color(243, 244, 246));
        g.fillRect(0, 0, width, height);

        // Đường nhiễu nhẹ
        for (int i = 0; i < 6; i++) {
            g.setColor(new Color(190 + RANDOM.nextInt(50), 190 + RANDOM.nextInt(50), 200 + RANDOM.nextInt(40)));
            g.drawLine(RANDOM.nextInt(width), RANDOM.nextInt(height), RANDOM.nextInt(width), RANDOM.nextInt(height));
        }

        StringBuilder code = new StringBuilder();
        g.setFont(new Font("SansSerif", Font.BOLD, 28));
        for (int i = 0; i < 5; i++) {
            char ch = CHARS.charAt(RANDOM.nextInt(CHARS.length()));
            code.append(ch);
            g.setColor(i % 2 == 0 ? new Color(17, 24, 39) : new Color(165, 120, 40));
            int y = 32 + RANDOM.nextInt(8);
            g.drawString(String.valueOf(ch), 16 + i * 27, y);
        }
        g.dispose();

        session.setAttribute("CAPTCHA_CODE", code.toString());

        response.setContentType("image/png");
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        ImageIO.write(image, "png", response.getOutputStream());
    }
}
